package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.MathraApplication
import com.example.R
import com.example.data.model.GpsSignalStatus
import com.example.data.model.MeterState
import com.example.data.model.MeterStatus
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.localization.stringsFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.Locale

class MeterForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observerJob: Job? = null
    private var lastChannelLanguage: AppLanguage? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val app = application as? MathraApplication
        val language = app?.meterEngine?.currentSettings?.value?.language ?: AppLanguage.SINHALA
        ensureNotificationChannel(language)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val app = application as? MathraApplication
        if (app == null || !app.meterEngine.hasPreciseLocationPermission()) {
            stopSelf()
            return START_NOT_STICKY
        }

        app.meterEngine.ensureBackgroundTrackingIfActive()
        val initialState = app.meterEngine.state.value
        val initialLang = app.meterEngine.currentSettings.value.language
        ensureNotificationChannel(initialLang)
        startForeground(NOTIFICATION_ID, buildNotification(initialState, initialLang))

        if (observerJob == null) {
            observerJob = serviceScope.launch {
                combine(
                    app.meterEngine.state,
                    app.meterEngine.currentSettings,
                    app.meterEngine.isRestorationComplete
                ) { state, settings, restorationComplete ->
                    Triple(state, settings.language, restorationComplete)
                }.collectLatest { (state, language, restorationComplete) ->
                    if (restorationComplete && (state.status == MeterStatus.IDLE || state.status == MeterStatus.FINISHED)) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    } else {
                        ensureNotificationChannel(language)
                        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        manager.notify(NOTIFICATION_ID, buildNotification(state, language))
                    }
                }
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        observerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun ensureNotificationChannel(language: AppLanguage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && lastChannelLanguage != language) {
            lastChannelLanguage = language
            val strings = stringsFor(language)
            val channel = NotificationChannel(
                CHANNEL_ID,
                strings.notificationChannelName,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = strings.notificationChannelDesc
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(state: MeterState, language: AppLanguage): Notification {
        val strings = stringsFor(language)
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when {
            state.status == MeterStatus.PAUSED -> strings.notificationPausedTitle
            state.isWaitingTimerRunning -> strings.notificationWaitingTitle
            else -> strings.notificationRunningTitle
        }

        val gpsText = localizedGpsLabel(state.gpsSignalStatus, strings)
        val fareText = String.format(Locale.US, "%s %.2f", strings.currencyPrefix, state.fareBreakdown.totalFareLkr)
        val distText = String.format(Locale.US, "%.2f %s", state.distanceKm, strings.kmUnit)
        val mins = state.elapsedSeconds / 60
        val secs = state.elapsedSeconds % 60
        val timeText = String.format(Locale.US, "%02d:%02d", mins, secs)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText("$fareText  •  $distText  •  $timeText  •  GPS: $gpsText")
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun localizedGpsLabel(status: GpsSignalStatus, strings: AppStrings): String = when (status) {
        GpsSignalStatus.STRONG -> strings.gpsStrong
        GpsSignalStatus.GOOD -> strings.gpsGood
        GpsSignalStatus.FAIR -> strings.gpsFair
        GpsSignalStatus.WEAK -> strings.gpsWeak
        GpsSignalStatus.SEARCHING -> strings.gpsSearching
        GpsSignalStatus.SIGNAL_LOST -> strings.gpsSignalLost
        GpsSignalStatus.GPS_DISABLED -> strings.gpsDisabled
        GpsSignalStatus.PERMISSION_REQUIRED -> strings.gpsPermissionNeeded
        GpsSignalStatus.PRECISE_LOCATION_REQUIRED -> strings.gpsPreciseNeeded
    }

    companion object {
        const val CHANNEL_ID = "mathra_meter_active_trip"
        const val NOTIFICATION_ID = 3001
        const val ACTION_UPDATE = "com.example.action.UPDATE_METER"
        const val ACTION_STOP = "com.example.action.STOP_METER"
    }
}
