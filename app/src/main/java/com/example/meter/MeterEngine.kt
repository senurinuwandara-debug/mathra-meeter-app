package com.example.meter

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.data.local.TripEntity
import com.example.data.model.FareCalculator
import com.example.data.model.MeterState
import com.example.data.model.MeterStatus
import com.example.data.preferences.ActiveTripCheckpoint
import com.example.data.preferences.ActiveTripRepository
import com.example.data.preferences.AppSettings
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.TripRepository
import com.example.service.MeterForegroundService
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.max

class MeterEngine(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val tripRepository: TripRepository,
    private val activeTripRepository: ActiveTripRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    private val distanceFilter = GpsDistanceFilter()

    private val _state = MutableStateFlow(MeterState())
    val state: StateFlow<MeterState> = _state.asStateFlow()

    private val _currentSettings = MutableStateFlow(AppSettings())
    val currentSettings: StateFlow<AppSettings> = _currentSettings.asStateFlow()

    private val _isRestorationComplete = MutableStateFlow(false)
    val isRestorationComplete: StateFlow<Boolean> = _isRestorationComplete.asStateFlow()

    private var timerJob: Job? = null
    private var signalWatchdogJob: Job? = null
    @Volatile
    private var isLocationUpdatesActive = false
    @Volatile
    private var isAppInForeground = false
    private var hasEverReceivedFix = false
    private var lastLocationFixTimeMillis: Long = 0L
    private var lastValidMovementMillis: Long = 0L
    private var lastCheckpointSaveMillis: Long = 0L

    private val locationRequest: LocationRequest = LocationRequest.Builder(
        Priority.PRIORITY_HIGH_ACCURACY,
        1000L
    )
        .setMinUpdateIntervalMillis(500L)
        .setMaxUpdateDelayMillis(1500L)
        .setWaitForAccurateLocation(false)
        .build()

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            for (location in result.locations) {
                handleLocationUpdate(location)
            }
        }
    }

    init {
        scope.launch {
            val initialSettings = settingsRepository.settingsFlow.first()
            _currentSettings.value = initialSettings
            restoreActiveTripIfPresent(initialSettings)
            settingsRepository.settingsFlow.collect { settings ->
                _currentSettings.value = settings
                recalculateFare()
            }
        }
        startSignalWatchdog()
    }

    fun hasPreciseLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasCoarseLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isLocationServiceEnabled(): Boolean {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            manager.isLocationEnabled
        } else {
            @Suppress("DEPRECATION")
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }

    fun onAppForegroundChanged(inForeground: Boolean) {
        isAppInForeground = inForeground
        if (inForeground) {
            refreshLocationTracking()
        } else {
            val status = _state.value.status
            if (status != MeterStatus.RUNNING && status != MeterStatus.PAUSED) {
                stopLocationUpdates()
            }
        }
    }

    fun ensureBackgroundTrackingIfActive() {
        val status = _state.value.status
        if (status == MeterStatus.RUNNING || status == MeterStatus.PAUSED) {
            refreshLocationTracking()
        }
    }

    fun refreshLocationTracking() {
        val hasPrecise = hasPreciseLocationPermission()
        val hasCoarse = hasCoarseLocationPermission()
        val enabled = isLocationServiceEnabled()
        if (!hasPrecise || !enabled) {
            stopLocationUpdates()
            _state.update { current ->
                current.copy(
                    gpsAccuracyMeters = null,
                    gpsSignalStatus = FareCalculator.classifyGpsSignal(
                        hasPrecisePermission = hasPrecise,
                        hasCoarsePermission = hasCoarse,
                        isLocationEnabled = enabled,
                        accuracyMeters = null,
                        lastFixAgeMillis = Long.MAX_VALUE,
                        hadPriorFix = hasEverReceivedFix
                    )
                )
            }
            return
        }
        startLocationUpdatesIfNeeded()
    }

    @Synchronized
    @SuppressLint("MissingPermission")
    private fun startLocationUpdatesIfNeeded() {
        if (isLocationUpdatesActive || !hasPreciseLocationPermission()) return
        try {
            fusedClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
            isLocationUpdatesActive = true

            fusedClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null && _state.value.gpsAccuracyMeters == null) {
                    val age = System.currentTimeMillis() - loc.time
                    if (age in 0..30_000L && loc.hasAccuracy()) {
                        val signal = FareCalculator.classifyGpsSignal(
                            hasPrecisePermission = true,
                            hasCoarsePermission = hasCoarseLocationPermission(),
                            isLocationEnabled = isLocationServiceEnabled(),
                            accuracyMeters = loc.accuracy,
                            lastFixAgeMillis = age,
                            hadPriorFix = hasEverReceivedFix
                        )
                        _state.update {
                            it.copy(
                                gpsAccuracyMeters = loc.accuracy,
                                gpsSignalStatus = signal
                            )
                        }
                    }
                }
            }
        } catch (_: SecurityException) {
            isLocationUpdatesActive = false
        }
    }

    @Synchronized
    private fun stopLocationUpdates() {
        if (!isLocationUpdatesActive) return
        try {
            fusedClient.removeLocationUpdates(locationCallback)
        } catch (_: Exception) {
            // Ignore cleanup errors
        } finally {
            isLocationUpdatesActive = false
        }
    }

    fun startTrip() {
        val now = System.currentTimeMillis()
        lastValidMovementMillis = now
        distanceFilter.reset()
        val tariff = _currentSettings.value.tariff
        val initialExtras = tariff.defaultAdditionalChargesLkr
        val initialBreakdown = FareCalculator.calculate(
            distanceMeters = 0.0,
            waitingSeconds = 0L,
            tariff = tariff,
            isStarted = true,
            additionalChargesOverrideLkr = initialExtras
        )
        _state.update { current ->
            current.copy(
                status = MeterStatus.RUNNING,
                distanceMeters = 0.0,
                elapsedSeconds = 0L,
                waitingSeconds = 0L,
                currentSpeedKmh = 0.0,
                maxSpeedKmh = 0.0,
                isMoving = false,
                waitingControlMode = WaitingControlMode.AUTO_GPS,
                isWaitingTimerRunning = true,
                tripAdditionalChargesLkr = initialExtras,
                fareBreakdown = initialBreakdown,
                tripStartTimeMillis = now,
                tripEndTimeMillis = 0L,
                lastCompletedTripId = null,
                wasRestoredFromRestart = false,
                rejectedReadingsCount = 0
            )
        }
        persistCheckpointAsync(force = true)
        refreshLocationTracking()
        startTimerLoop()
        startForegroundService()
        playMeterTone(ToneGenerator.TONE_PROP_BEEP)
    }

    fun startWaitingTimer() {
        val status = _state.value.status
        if (status != MeterStatus.RUNNING && status != MeterStatus.PAUSED) return
        _state.update {
            it.copy(
                waitingControlMode = WaitingControlMode.MANUAL_WAITING,
                isWaitingTimerRunning = status == MeterStatus.RUNNING,
                isMoving = false,
                currentSpeedKmh = 0.0
            )
        }
        persistCheckpointAsync(force = true)
        playMeterTone(ToneGenerator.TONE_PROP_ACK)
    }

    fun stopWaitingTimer() {
        val status = _state.value.status
        if (status != MeterStatus.RUNNING && status != MeterStatus.PAUSED) return
        // Re-anchor cleanly when exiting manual waiting so stationary drift doesn't accumulate
        if (_state.value.waitingControlMode == WaitingControlMode.MANUAL_WAITING) {
            distanceFilter.clearTransientBuffersOnPause()
        }
        _state.update {
            it.copy(
                waitingControlMode = WaitingControlMode.MANUAL_STOPPED,
                isWaitingTimerRunning = false
            )
        }
        persistCheckpointAsync(force = true)
        playMeterTone(ToneGenerator.TONE_PROP_ACK)
    }

    fun setAutoWaitingMode() {
        val status = _state.value.status
        if (status != MeterStatus.RUNNING && status != MeterStatus.PAUSED) return
        if (_state.value.waitingControlMode == WaitingControlMode.MANUAL_WAITING) {
            distanceFilter.clearTransientBuffersOnPause()
        }
        val current = _state.value
        val tariff = _currentSettings.value.tariff
        val now = System.currentTimeMillis()
        val fixStale = lastLocationFixTimeMillis == 0L || (now - lastLocationFixTimeMillis) > 4_000L
        val eval = WaitingTimeEvaluator.evaluateTick(
            mode = WaitingControlMode.AUTO_GPS,
            currentSpeedKmh = current.currentSpeedKmh,
            waitingSpeedThresholdKmh = tariff.waitingSpeedThresholdKmh,
            millisSinceLastMovement = now - lastValidMovementMillis,
            fixIsStale = fixStale
        )
        _state.update {
            it.copy(
                waitingControlMode = WaitingControlMode.AUTO_GPS,
                isWaitingTimerRunning = status == MeterStatus.RUNNING && eval.shouldIncrementWaiting
            )
        }
        persistCheckpointAsync(force = true)
    }

    fun setTripAdditionalCharges(amountLkr: Double) {
        val safeAmount = amountLkr.coerceAtLeast(0.0)
        val current = _state.value
        val isStarted = current.status == MeterStatus.RUNNING || current.status == MeterStatus.PAUSED
        val tariff = _currentSettings.value.tariff
        val breakdown = FareCalculator.calculate(
            distanceMeters = current.distanceMeters,
            waitingSeconds = current.waitingSeconds,
            tariff = tariff,
            isStarted = isStarted,
            additionalChargesOverrideLkr = safeAmount
        )
        _state.update {
            it.copy(
                tripAdditionalChargesLkr = safeAmount,
                fareBreakdown = breakdown
            )
        }
        persistCheckpointAsync(force = true)
        updateForegroundServiceNotification()
    }

    fun pauseTrip() {
        if (_state.value.status != MeterStatus.RUNNING) return
        timerJob?.cancel()
        timerJob = null
        distanceFilter.clearTransientBuffersOnPause()
        _state.update {
            it.copy(
                status = MeterStatus.PAUSED,
                currentSpeedKmh = 0.0,
                isMoving = false,
                isWaitingTimerRunning = false
            )
        }
        persistCheckpointAsync(force = true)
        updateForegroundServiceNotification()
        playMeterTone(ToneGenerator.TONE_PROP_ACK)
    }

    fun resumeTrip() {
        if (_state.value.status != MeterStatus.PAUSED) return
        distanceFilter.clearTransientBuffersOnPause()
        lastValidMovementMillis = System.currentTimeMillis()
        val waitingActive = _state.value.waitingControlMode == WaitingControlMode.MANUAL_WAITING ||
            _state.value.waitingControlMode == WaitingControlMode.AUTO_GPS
        _state.update {
            it.copy(
                status = MeterStatus.RUNNING,
                isWaitingTimerRunning = waitingActive
            )
        }
        persistCheckpointAsync(force = true)
        refreshLocationTracking()
        startTimerLoop()
        startForegroundService()
        playMeterTone(ToneGenerator.TONE_PROP_BEEP)
    }

    fun finishTrip() {
        val snapshot = _state.value
        if (snapshot.status != MeterStatus.RUNNING && snapshot.status != MeterStatus.PAUSED) return
        timerJob?.cancel()
        timerJob = null
        distanceFilter.reset()

        val endTime = System.currentTimeMillis()
        val finalBreakdown = FareCalculator.calculate(
            distanceMeters = snapshot.distanceMeters,
            waitingSeconds = snapshot.waitingSeconds,
            tariff = _currentSettings.value.tariff,
            isStarted = true,
            additionalChargesOverrideLkr = snapshot.tripAdditionalChargesLkr
        )
        _state.update {
            it.copy(
                status = MeterStatus.FINISHED,
                currentSpeedKmh = 0.0,
                isMoving = false,
                isWaitingTimerRunning = false,
                tripEndTimeMillis = endTime,
                fareBreakdown = finalBreakdown,
                wasRestoredFromRestart = false
            )
        }
        stopForegroundService()
        if (!isAppInForeground) {
            stopLocationUpdates()
        }
        playMeterTone(ToneGenerator.TONE_PROP_BEEP2)

        val avgSpeed = if (snapshot.elapsedSeconds > 0L) {
            (snapshot.distanceMeters / 1000.0) / (snapshot.elapsedSeconds / 3600.0)
        } else {
            0.0
        }
        val startMillis = if (snapshot.tripStartTimeMillis > 0L) snapshot.tripStartTimeMillis else endTime
        val entity = TripEntity(
            tripDate = TripEntity.formatDateKey(startMillis),
            startTimeMillis = startMillis,
            endTimeMillis = endTime,
            distanceMeters = snapshot.distanceMeters,
            durationSeconds = snapshot.elapsedSeconds,
            waitingSeconds = snapshot.waitingSeconds,
            baseFareLkr = finalBreakdown.initialFareLkr,
            distanceFareLkr = finalBreakdown.distanceFareLkr,
            waitingFareLkr = finalBreakdown.waitingFareLkr,
            additionalChargesLkr = finalBreakdown.additionalChargesLkr,
            minimumFareApplied = finalBreakdown.minimumFareApplied,
            nightSurchargeLkr = 0.0,
            totalFareLkr = finalBreakdown.totalFareLkr,
            isNightTariff = finalBreakdown.isNightTariffActive,
            avgSpeedKmh = avgSpeed,
            maxSpeedKmh = snapshot.maxSpeedKmh
        )
        scope.launch(Dispatchers.IO) {
            activeTripRepository.clearCheckpoint()
            val savedId = tripRepository.saveTrip(entity)
            _state.update { it.copy(lastCompletedTripId = savedId) }
        }
    }

    fun resetMeter() {
        timerJob?.cancel()
        timerJob = null
        distanceFilter.reset()
        stopForegroundService()
        val tariff = _currentSettings.value.tariff
        val idleBreakdown = FareCalculator.calculate(
            distanceMeters = 0.0,
            waitingSeconds = 0L,
            tariff = tariff,
            isStarted = false
        )
        _state.update { current ->
            current.copy(
                status = MeterStatus.IDLE,
                distanceMeters = 0.0,
                elapsedSeconds = 0L,
                waitingSeconds = 0L,
                currentSpeedKmh = 0.0,
                maxSpeedKmh = 0.0,
                isMoving = false,
                waitingControlMode = WaitingControlMode.AUTO_GPS,
                isWaitingTimerRunning = false,
                tripAdditionalChargesLkr = tariff.defaultAdditionalChargesLkr,
                fareBreakdown = idleBreakdown,
                tripStartTimeMillis = 0L,
                tripEndTimeMillis = 0L,
                lastCompletedTripId = null,
                wasRestoredFromRestart = false,
                rejectedReadingsCount = 0
            )
        }
        scope.launch(Dispatchers.IO) {
            activeTripRepository.clearCheckpoint()
        }
        if (isAppInForeground) {
            refreshLocationTracking()
        } else {
            stopLocationUpdates()
        }
    }

    fun dismissRestoredBanner() {
        _state.update { it.copy(wasRestoredFromRestart = false) }
    }

    private suspend fun restoreActiveTripIfPresent(settings: AppSettings) {
        try {
            val checkpoint = activeTripRepository.loadCheckpoint() ?: return
            if (_state.value.status != MeterStatus.IDLE) return

            val now = System.currentTimeMillis()
            lastValidMovementMillis = now
            val offlineGapSeconds = if (checkpoint.status == MeterStatus.RUNNING) {
                ((now - checkpoint.lastSavedWallClockMillis).coerceAtLeast(0L)) / 1000L
            } else {
                0L
            }
            val restoredElapsed = checkpoint.elapsedSeconds + offlineGapSeconds

            val lastSample = checkpoint.lastSample
            if (lastSample != null && (now - lastSample.timestampMillis) <= 30_000L) {
                distanceFilter.restoreAnchor(lastSample)
            } else {
                distanceFilter.reset()
            }

            val breakdown = FareCalculator.calculate(
                distanceMeters = checkpoint.distanceMeters,
                waitingSeconds = checkpoint.waitingSeconds,
                tariff = settings.tariff,
                isStarted = true,
                additionalChargesOverrideLkr = checkpoint.additionalChargesLkr
            )

            _state.update { current ->
                current.copy(
                    status = checkpoint.status,
                    distanceMeters = checkpoint.distanceMeters,
                    elapsedSeconds = restoredElapsed,
                    waitingSeconds = checkpoint.waitingSeconds,
                    currentSpeedKmh = 0.0,
                    maxSpeedKmh = checkpoint.maxSpeedKmh,
                    isMoving = false,
                    waitingControlMode = checkpoint.waitingControlMode,
                    isWaitingTimerRunning = checkpoint.status == MeterStatus.RUNNING &&
                        checkpoint.waitingControlMode != WaitingControlMode.MANUAL_STOPPED,
                    tripAdditionalChargesLkr = checkpoint.additionalChargesLkr,
                    fareBreakdown = breakdown,
                    tripStartTimeMillis = checkpoint.tripStartTimeMillis,
                    tripEndTimeMillis = 0L,
                    lastCompletedTripId = null,
                    wasRestoredFromRestart = true
                )
            }

            if (checkpoint.status == MeterStatus.RUNNING) {
                refreshLocationTracking()
                startTimerLoop()
                startForegroundService()
            } else if (checkpoint.status == MeterStatus.PAUSED) {
                startForegroundService()
            }
        } finally {
            _isRestorationComplete.value = true
        }
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (isActive) {
                delay(1000L)
                val current = _state.value
                if (current.status != MeterStatus.RUNNING) break

                val now = System.currentTimeMillis()
                val tariff = _currentSettings.value.tariff
                val fixIsStale = lastLocationFixTimeMillis == 0L || (now - lastLocationFixTimeMillis) > 4_000L
                val effectiveSpeed = if (fixIsStale) 0.0 else current.currentSpeedKmh

                val eval = WaitingTimeEvaluator.evaluateTick(
                    mode = current.waitingControlMode,
                    currentSpeedKmh = effectiveSpeed,
                    waitingSpeedThresholdKmh = tariff.waitingSpeedThresholdKmh,
                    millisSinceLastMovement = now - lastValidMovementMillis,
                    fixIsStale = fixIsStale
                )

                val newElapsed = current.elapsedSeconds + 1L
                val newWaiting = if (eval.shouldIncrementWaiting) {
                    current.waitingSeconds + 1L
                } else {
                    current.waitingSeconds
                }
                val breakdown = FareCalculator.calculate(
                    distanceMeters = current.distanceMeters,
                    waitingSeconds = newWaiting,
                    tariff = tariff,
                    isStarted = true,
                    additionalChargesOverrideLkr = current.tripAdditionalChargesLkr
                )

                _state.update {
                    it.copy(
                        elapsedSeconds = newElapsed,
                        waitingSeconds = newWaiting,
                        currentSpeedKmh = if (current.waitingControlMode == WaitingControlMode.MANUAL_WAITING) 0.0 else effectiveSpeed,
                        isMoving = !eval.isVehicleStationary,
                        isWaitingTimerRunning = eval.shouldIncrementWaiting,
                        fareBreakdown = breakdown
                    )
                }

                persistCheckpointAsync(force = false)
            }
        }
    }

    private fun startSignalWatchdog() {
        signalWatchdogJob?.cancel()
        signalWatchdogJob = scope.launch {
            while (isActive) {
                delay(2500L)
                val hasPrecise = hasPreciseLocationPermission()
                val hasCoarse = hasCoarseLocationPermission()
                val enabled = isLocationServiceEnabled()
                val status = _state.value.status

                if (!isLocationUpdatesActive &&
                    hasPrecise &&
                    enabled &&
                    (isAppInForeground || status == MeterStatus.RUNNING || status == MeterStatus.PAUSED)
                ) {
                    startLocationUpdatesIfNeeded()
                } else if (isLocationUpdatesActive && (!hasPrecise || !enabled)) {
                    stopLocationUpdates()
                }

                val age = if (lastLocationFixTimeMillis == 0L) {
                    Long.MAX_VALUE
                } else {
                    System.currentTimeMillis() - lastLocationFixTimeMillis
                }
                _state.update { current ->
                    val newSignal = FareCalculator.classifyGpsSignal(
                        hasPrecisePermission = hasPrecise,
                        hasCoarsePermission = hasCoarse,
                        isLocationEnabled = enabled,
                        accuracyMeters = current.gpsAccuracyMeters,
                        lastFixAgeMillis = age,
                        hadPriorFix = hasEverReceivedFix
                    )
                    if (newSignal != current.gpsSignalStatus) {
                        current.copy(gpsSignalStatus = newSignal)
                    } else {
                        current
                    }
                }
            }
        }
    }

    private fun handleLocationUpdate(location: Location) {
        val now = System.currentTimeMillis()
        lastLocationFixTimeMillis = now
        hasEverReceivedFix = true

        val accuracy = if (location.hasAccuracy()) location.accuracy else 999f
        val signal = FareCalculator.classifyGpsSignal(
            hasPrecisePermission = hasPreciseLocationPermission(),
            hasCoarsePermission = hasCoarseLocationPermission(),
            isLocationEnabled = isLocationServiceEnabled(),
            accuracyMeters = accuracy,
            lastFixAgeMillis = 0L,
            hadPriorFix = true
        )

        val current = _state.value
        if (current.status != MeterStatus.RUNNING) {
            _state.update {
                it.copy(
                    gpsAccuracyMeters = accuracy,
                    gpsSignalStatus = signal
                )
            }
            return
        }

        // In MANUAL_WAITING mode, driver explicitly marked vehicle as waiting -> ignore GPS drift completely
        if (current.waitingControlMode == WaitingControlMode.MANUAL_WAITING) {
            _state.update {
                it.copy(
                    gpsAccuracyMeters = accuracy,
                    gpsSignalStatus = signal,
                    currentSpeedKmh = 0.0,
                    isMoving = false
                )
            }
            return
        }

        val sample = GpsSample(
            latitude = location.latitude,
            longitude = location.longitude,
            accuracyMeters = accuracy,
            speedMps = if (location.hasSpeed()) location.speed else null,
            timestampMillis = if (location.time > 0L) location.time else now
        )

        val decision = distanceFilter.process(sample)
        val tariff = _currentSettings.value.tariff

        when (decision) {
            is FilterDecision.AnchorEstablished -> {
                val initialSpeed = sample.speedMps?.let { (it * 3.6).coerceIn(0.0, 130.0) } ?: 0.0
                if (initialSpeed >= tariff.waitingSpeedThresholdKmh) {
                    lastValidMovementMillis = now
                }
                _state.update {
                    it.copy(
                        gpsAccuracyMeters = accuracy,
                        gpsSignalStatus = signal,
                        currentSpeedKmh = initialSpeed,
                        isMoving = initialSpeed >= tariff.waitingSpeedThresholdKmh
                    )
                }
                persistCheckpointAsync(force = true)
            }

            is FilterDecision.AcceptedMovement -> {
                if (decision.speedKmh >= tariff.waitingSpeedThresholdKmh) {
                    lastValidMovementMillis = now
                }
                val newDistanceMeters = current.distanceMeters + decision.addedMeters
                val newMaxSpeed = max(current.maxSpeedKmh, decision.speedKmh)
                val newBreakdown = FareCalculator.calculate(
                    distanceMeters = newDistanceMeters,
                    waitingSeconds = current.waitingSeconds,
                    tariff = tariff,
                    isStarted = true,
                    additionalChargesOverrideLkr = current.tripAdditionalChargesLkr
                )
                _state.update {
                    it.copy(
                        distanceMeters = newDistanceMeters,
                        currentSpeedKmh = decision.speedKmh,
                        maxSpeedKmh = newMaxSpeed,
                        gpsAccuracyMeters = accuracy,
                        gpsSignalStatus = signal,
                        isMoving = decision.speedKmh >= tariff.waitingSpeedThresholdKmh,
                        fareBreakdown = newBreakdown
                    )
                }
                persistCheckpointAsync(force = true)
            }

            is FilterDecision.StationaryDriftIgnored -> {
                _state.update {
                    it.copy(
                        currentSpeedKmh = 0.0,
                        gpsAccuracyMeters = accuracy,
                        gpsSignalStatus = signal,
                        isMoving = false
                    )
                }
            }

            is FilterDecision.SignalRecovering -> {
                _state.update {
                    it.copy(
                        gpsAccuracyMeters = accuracy,
                        gpsSignalStatus = signal,
                        currentSpeedKmh = 0.0,
                        isMoving = false
                    )
                }
                persistCheckpointAsync(force = true)
            }

            is FilterDecision.RejectedInaccurate,
            is FilterDecision.RejectedImpossibleJump,
            is FilterDecision.RejectedOutOfOrder -> {
                _state.update {
                    it.copy(
                        gpsAccuracyMeters = accuracy,
                        gpsSignalStatus = signal,
                        rejectedReadingsCount = it.rejectedReadingsCount + 1
                    )
                }
            }
        }
    }

    private fun persistCheckpointAsync(force: Boolean) {
        val snapshot = _state.value
        if (snapshot.status != MeterStatus.RUNNING && snapshot.status != MeterStatus.PAUSED) return
        val now = System.currentTimeMillis()
        if (!force && (now - lastCheckpointSaveMillis) < 5_000L) return
        lastCheckpointSaveMillis = now

        val checkpoint = ActiveTripCheckpoint(
            status = snapshot.status,
            tripStartTimeMillis = snapshot.tripStartTimeMillis,
            distanceMeters = snapshot.distanceMeters,
            elapsedSeconds = snapshot.elapsedSeconds,
            waitingSeconds = snapshot.waitingSeconds,
            waitingControlMode = snapshot.waitingControlMode,
            additionalChargesLkr = snapshot.tripAdditionalChargesLkr,
            maxSpeedKmh = snapshot.maxSpeedKmh,
            lastSavedWallClockMillis = now,
            lastSample = distanceFilter.lastAcceptedSample
        )
        scope.launch(Dispatchers.IO) {
            activeTripRepository.saveCheckpoint(checkpoint)
        }
    }

    private fun recalculateFare() {
        val current = _state.value
        val tariff = _currentSettings.value.tariff
        val isStarted = current.status == MeterStatus.RUNNING ||
            current.status == MeterStatus.PAUSED ||
            current.status == MeterStatus.FINISHED
        val extras = if (isStarted) current.tripAdditionalChargesLkr else tariff.defaultAdditionalChargesLkr
        val breakdown = FareCalculator.calculate(
            distanceMeters = current.distanceMeters,
            waitingSeconds = current.waitingSeconds,
            tariff = tariff,
            isStarted = isStarted,
            additionalChargesOverrideLkr = extras
        )
        _state.update {
            it.copy(
                tripAdditionalChargesLkr = extras,
                fareBreakdown = breakdown
            )
        }
    }

    private fun startForegroundService() {
        if (!hasPreciseLocationPermission()) return
        try {
            val intent = Intent(context, MeterForegroundService::class.java)
            ContextCompat.startForegroundService(context, intent)
        } catch (_: Exception) {
            // Safe fallback
        }
    }

    private fun updateForegroundServiceNotification() {
        if (!hasPreciseLocationPermission()) return
        try {
            val intent = Intent(context, MeterForegroundService::class.java).apply {
                action = MeterForegroundService.ACTION_UPDATE
            }
            context.startService(intent)
        } catch (_: Exception) {
            // Ignore
        }
    }

    private fun stopForegroundService() {
        try {
            val intent = Intent(context, MeterForegroundService::class.java)
            context.stopService(intent)
        } catch (_: Exception) {
            // Ignore
        }
    }

    private fun playMeterTone(toneType: Int) {
        if (!_currentSettings.value.soundAlertsEnabled) return
        scope.launch(Dispatchers.IO) {
            try {
                val generator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70)
                generator.startTone(toneType, 140)
                delay(180L)
                generator.release()
            } catch (_: Exception) {
                // Ignore
            }
        }
    }
}
