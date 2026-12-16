package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.TripEntity
import com.example.data.model.GpsSignalStatus
import com.example.data.model.MeterState
import com.example.data.model.MeterStatus
import com.example.data.preferences.AppSettings
import com.example.localization.LocalAppStrings
import com.example.meter.WaitingControlMode
import com.example.ui.components.DigitalFareDisplayPanel
import com.example.ui.components.GpsStatusBanner
import com.example.ui.components.MathraTopHeader
import com.example.ui.components.MeterControlPad
import com.example.ui.components.TelemetryMetricTile
import com.example.ui.components.TripReceiptContent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MeterBorder
import com.example.ui.theme.MeterBorderBright
import com.example.ui.theme.MeterCarbon
import com.example.ui.theme.MeterGraphite
import com.example.ui.theme.MeterGraphiteHigh
import com.example.ui.theme.OnTaxiYellow
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberBg
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SignalRedBg
import com.example.ui.theme.TaxiYellow
import com.example.ui.theme.TaxiYellowContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeterDashboardScreen(
    meterState: MeterState,
    settings: AppSettings,
    hasLocationPermission: Boolean,
    onRefreshGps: () -> Unit,
    onStartTrip: () -> Unit,
    onPauseTrip: () -> Unit,
    onResumeTrip: () -> Unit,
    onFinishTrip: () -> Unit,
    onResetMeter: () -> Unit,
    onStartWaiting: () -> Unit,
    onStopWaiting: () -> Unit,
    onSetAutoWaitingMode: () -> Unit,
    onSetTripAdditionalCharges: (Double) -> Unit,
    onDismissRestoredBanner: () -> Unit,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current

    var startPendingAfterPermission by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var showFinishedReceiptSheet by remember { mutableStateOf(false) }
    var showEditExtrasDialog by remember { mutableStateOf(false) }

    val permissionsToRequest = remember {
        buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val preciseGranted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
        onRefreshGps()
        if (preciseGranted && startPendingAfterPermission) {
            startPendingAfterPermission = false
            onStartTrip()
        } else {
            startPendingAfterPermission = false
        }
    }

    val openAppSettings: () -> Unit = {
        try {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            )
            context.startActivity(intent)
        } catch (_: Exception) {
            // Safe fallback if Settings screen is unavailable
        }
    }

    val handleStartClick = {
        val preciseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (preciseGranted) {
            onStartTrip()
        } else {
            startPendingAfterPermission = true
            permissionLauncher.launch(permissionsToRequest)
        }
    }

    val handleFinishClick = {
        onFinishTrip()
        showFinishedReceiptSheet = true
    }

    val handleResetClick = {
        if (meterState.status == MeterStatus.PAUSED &&
            (meterState.distanceMeters > 0.0 || meterState.elapsedSeconds > 0L)
        ) {
            showResetConfirmDialog = true
        } else {
            showFinishedReceiptSheet = false
            onResetMeter()
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWideLayout = maxWidth >= 680.dp
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .widthIn(max = if (isWideLayout) 960.dp else 560.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            MathraTopHeader(
                gpsSignal = meterState.gpsSignalStatus,
                gpsAccuracyMeters = meterState.gpsAccuracyMeters,
                isNightTariff = meterState.fareBreakdown.isNightTariffActive,
                language = settings.language,
                onToggleLanguage = onToggleLanguage
            )

            AnimatedVisibility(visible = meterState.wasRestoredFromRestart) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = TaxiYellowContainer,
                    border = BorderStroke(1.dp, TaxiYellow.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("restored_trip_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = TaxiYellow,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.tripRestoredBanner,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = TaxiYellow,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissRestoredBanner) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = strings.dismissLabel,
                                tint = TaxiYellow,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = meterState.gpsSignalStatus == GpsSignalStatus.PERMISSION_REQUIRED ||
                    meterState.gpsSignalStatus == GpsSignalStatus.PRECISE_LOCATION_REQUIRED ||
                    meterState.gpsSignalStatus == GpsSignalStatus.GPS_DISABLED
            ) {
                LocationAlertCard(
                    status = meterState.gpsSignalStatus,
                    onRequestPermission = { permissionLauncher.launch(permissionsToRequest) },
                    onOpenAppSettings = openAppSettings,
                    onOpenLocationSettings = {
                        try {
                            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                        } catch (_: Exception) {
                            // Safe fallback if Location Settings is unavailable
                        }
                    }
                )
            }

            if (isWideLayout) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1.05f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        DigitalFareDisplayPanel(
                            meterState = meterState,
                            tariff = settings.tariff
                        )
                        AnimatedVisibility(
                            visible = meterState.status == MeterStatus.RUNNING ||
                                meterState.status == MeterStatus.PAUSED
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                WaitingControlCard(
                                    meterState = meterState,
                                    onStartWaiting = onStartWaiting,
                                    onStopWaiting = onStopWaiting,
                                    onSetAutoMode = onSetAutoWaitingMode
                                )
                                AdditionalChargesQuickBar(
                                    currentAmountLkr = meterState.tripAdditionalChargesLkr,
                                    onDecrement = {
                                        onSetTripAdditionalCharges((meterState.tripAdditionalChargesLkr - 10.0).coerceAtLeast(0.0))
                                    },
                                    onIncrement = {
                                        onSetTripAdditionalCharges(meterState.tripAdditionalChargesLkr + 10.0)
                                    },
                                    onEditExact = { showEditExtrasDialog = true }
                                )
                            }
                        }
                        MeterControlPad(
                            status = meterState.status,
                            onStartTrip = handleStartClick,
                            onPauseTrip = onPauseTrip,
                            onResumeTrip = onResumeTrip,
                            onFinishTrip = handleFinishClick,
                            onResetClick = handleResetClick
                        )
                    }

                    Column(
                        modifier = Modifier.weight(0.95f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GpsStatusBanner(
                            gpsSignal = meterState.gpsSignalStatus,
                            accuracyMeters = meterState.gpsAccuracyMeters
                        )
                        TelemetryGrid(meterState = meterState)
                    }
                }
            } else {
                GpsStatusBanner(
                    gpsSignal = meterState.gpsSignalStatus,
                    accuracyMeters = meterState.gpsAccuracyMeters
                )

                DigitalFareDisplayPanel(
                    meterState = meterState,
                    tariff = settings.tariff
                )

                AnimatedVisibility(
                    visible = meterState.status == MeterStatus.RUNNING ||
                        meterState.status == MeterStatus.PAUSED
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        WaitingControlCard(
                            meterState = meterState,
                            onStartWaiting = onStartWaiting,
                            onStopWaiting = onStopWaiting,
                            onSetAutoMode = onSetAutoWaitingMode
                        )
                        AdditionalChargesQuickBar(
                            currentAmountLkr = meterState.tripAdditionalChargesLkr,
                            onDecrement = {
                                onSetTripAdditionalCharges((meterState.tripAdditionalChargesLkr - 10.0).coerceAtLeast(0.0))
                            },
                            onIncrement = {
                                onSetTripAdditionalCharges(meterState.tripAdditionalChargesLkr + 10.0)
                            },
                            onEditExact = { showEditExtrasDialog = true }
                        )
                    }
                }

                TelemetryGrid(meterState = meterState)

                MeterControlPad(
                    status = meterState.status,
                    onStartTrip = handleStartClick,
                    onPauseTrip = onPauseTrip,
                    onResumeTrip = onResumeTrip,
                    onFinishTrip = handleFinishClick,
                    onResetClick = handleResetClick
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showEditExtrasDialog) {
        var inputText by remember(meterState.tripAdditionalChargesLkr) {
            mutableStateOf(
                if (meterState.tripAdditionalChargesLkr == 0.0) "" else Formatters.formatLkr(meterState.tripAdditionalChargesLkr)
            )
        }
        AlertDialog(
            onDismissRequest = { showEditExtrasDialog = false },
            containerColor = MeterCarbon,
            title = {
                Text(
                    text = strings.editAdditionalChargesTitle,
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    label = { Text(strings.additionalChargesLabel) },
                    prefix = { Text("${strings.currencyPrefix} ") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = inputText.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        onSetTripAdditionalCharges(parsed)
                        showEditExtrasDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TaxiYellow,
                        contentColor = OnTaxiYellow
                    )
                ) {
                    Text(strings.applyAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditExtrasDialog = false }) {
                    Text(strings.cancelAction, color = TextSecondary)
                }
            }
        )
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            containerColor = MeterCarbon,
            title = {
                Text(
                    text = strings.confirmResetTitle,
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = strings.confirmResetMessage,
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirmDialog = false
                        showFinishedReceiptSheet = false
                        onResetMeter()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SignalRed,
                        contentColor = TextPrimary
                    )
                ) {
                    Text(strings.confirmAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text(strings.cancelAction, color = TextSecondary)
                }
            }
        )
    }

    if (showFinishedReceiptSheet && meterState.status == MeterStatus.FINISHED) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val completedTrip = remember(meterState) {
            TripEntity(
                id = meterState.lastCompletedTripId ?: 0L,
                tripDate = TripEntity.formatDateKey(meterState.tripStartTimeMillis),
                startTimeMillis = meterState.tripStartTimeMillis,
                endTimeMillis = meterState.tripEndTimeMillis,
                distanceMeters = meterState.distanceMeters,
                durationSeconds = meterState.elapsedSeconds,
                waitingSeconds = meterState.waitingSeconds,
                baseFareLkr = meterState.fareBreakdown.initialFareLkr,
                distanceFareLkr = meterState.fareBreakdown.distanceFareLkr,
                waitingFareLkr = meterState.fareBreakdown.waitingFareLkr,
                additionalChargesLkr = meterState.fareBreakdown.additionalChargesLkr,
                minimumFareApplied = meterState.fareBreakdown.minimumFareApplied,
                nightSurchargeLkr = 0.0,
                totalFareLkr = meterState.fareBreakdown.totalFareLkr,
                isNightTariff = meterState.fareBreakdown.isNightTariffActive,
                avgSpeedKmh = meterState.averageSpeedKmh,
                maxSpeedKmh = meterState.maxSpeedKmh
            )
        }

        ModalBottomSheet(
            onDismissRequest = { showFinishedReceiptSheet = false },
            sheetState = sheetState,
            containerColor = MeterCarbon,
            contentColor = TextPrimary
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                TripReceiptContent(
                    trip = completedTrip,
                    context = context,
                    onPrimaryAction = {
                        showFinishedReceiptSheet = false
                        onResetMeter()
                    },
                    primaryActionLabel = strings.doneNewTrip
                )
            }
        }
    }
}

@Composable
private fun WaitingControlCard(
    meterState: MeterState,
    onStartWaiting: () -> Unit,
    onStopWaiting: () -> Unit,
    onSetAutoMode: () -> Unit
) {
    val strings = LocalAppStrings.current
    val modeLabel = when (meterState.waitingControlMode) {
        WaitingControlMode.AUTO_GPS -> strings.waitingModeAuto
        WaitingControlMode.MANUAL_WAITING -> strings.waitingModeManual
        WaitingControlMode.MANUAL_STOPPED -> strings.waitingModeStopped
    }
    val isWaitingActive = meterState.isWaitingTimerRunning
    val accentColor = when (meterState.waitingControlMode) {
        WaitingControlMode.MANUAL_WAITING -> TaxiYellow
        WaitingControlMode.MANUAL_STOPPED -> TextSecondary
        WaitingControlMode.AUTO_GPS -> if (isWaitingActive) SignalAmber else SignalEmerald
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MeterGraphite,
        border = BorderStroke(
            width = 1.2.dp,
            color = if (isWaitingActive) accentColor.copy(alpha = 0.75f) else MeterBorderBright
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("waiting_control_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.HourglassBottom,
                        contentDescription = strings.waitingTime,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = modeLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = accentColor
                        )
                        Text(
                            text = "${Formatters.formatDurationMs(meterState.waitingSeconds)}  •  ${strings.currencyPrefix} ${Formatters.formatLkr(meterState.fareBreakdown.waitingFareLkr)}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = PureWhite
                        )
                    }
                }

                FilterChip(
                    selected = meterState.waitingControlMode == WaitingControlMode.AUTO_GPS,
                    onClick = onSetAutoMode,
                    label = {
                        Text(
                            text = strings.autoGpsAction,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MeterGraphiteHigh,
                        labelColor = TextSecondary,
                        selectedContainerColor = TaxiYellowContainer,
                        selectedLabelColor = TaxiYellow
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = meterState.waitingControlMode == WaitingControlMode.AUTO_GPS,
                        borderColor = MeterBorder,
                        selectedBorderColor = TaxiYellow
                    ),
                    modifier = Modifier.testTag("auto_waiting_chip")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onStartWaiting,
                    enabled = meterState.waitingControlMode != WaitingControlMode.MANUAL_WAITING,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TaxiYellow,
                        contentColor = OnTaxiYellow,
                        disabledContainerColor = SignalAmberBg,
                        disabledContentColor = TaxiYellow
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("start_waiting_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = strings.startWaiting,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onStopWaiting,
                    enabled = meterState.waitingControlMode != WaitingControlMode.MANUAL_STOPPED,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (meterState.waitingControlMode == WaitingControlMode.MANUAL_STOPPED) MeterBorder else SignalAmber
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = SignalAmber,
                        disabledContentColor = TextSecondary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("stop_waiting_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = strings.stopWaiting,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun AdditionalChargesQuickBar(
    currentAmountLkr: Double,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onEditExact: () -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MeterGraphite,
        border = BorderStroke(1.dp, MeterBorderBright),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("additional_charges_bar")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.additionalChargesLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextSecondary
                )
                Text(
                    text = "${strings.currencyPrefix} ${Formatters.formatLkr(currentAmountLkr)}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (currentAmountLkr > 0.0) TaxiYellow else PureWhite
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onDecrement,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MeterGraphiteHigh,
                        contentColor = TaxiYellow
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = strings.subtractExtra10Desc,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onIncrement,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MeterGraphiteHigh,
                        contentColor = TaxiYellow
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = strings.addExtra10Desc,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onEditExact,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = TaxiYellowContainer,
                        contentColor = TaxiYellow
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = strings.editAdditionalChargesTitle,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryGrid(
    meterState: MeterState
) {
    val strings = LocalAppStrings.current
    val signalLabel = when (meterState.gpsSignalStatus) {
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
    val signalAccent = when (meterState.gpsSignalStatus) {
        GpsSignalStatus.STRONG, GpsSignalStatus.GOOD -> SignalEmerald
        GpsSignalStatus.FAIR, GpsSignalStatus.SEARCHING, GpsSignalStatus.PRECISE_LOCATION_REQUIRED -> SignalAmber
        GpsSignalStatus.WEAK,
        GpsSignalStatus.SIGNAL_LOST,
        GpsSignalStatus.GPS_DISABLED,
        GpsSignalStatus.PERMISSION_REQUIRED -> SignalRed
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TelemetryMetricTile(
                icon = Icons.Filled.Route,
                label = strings.distanceTravelled,
                value = Formatters.formatKm(meterState.distanceKm),
                unit = strings.kmUnit,
                subtext = "${strings.speedLabel}: ${Formatters.formatSpeed(meterState.currentSpeedKmh)} ${strings.kmhUnit}",
                accentColor = TaxiYellow,
                testTag = "distance_tile",
                modifier = Modifier.weight(1f)
            )
            TelemetryMetricTile(
                icon = Icons.Filled.AccessTime,
                label = strings.tripDuration,
                value = Formatters.formatDurationHms(meterState.elapsedSeconds),
                unit = "",
                subtext = "${strings.avgSpeedLabel}: ${Formatters.formatSpeed(meterState.averageSpeedKmh)} ${strings.kmhUnit}",
                accentColor = TaxiYellow,
                testTag = "duration_tile",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TelemetryMetricTile(
                icon = Icons.Filled.HourglassBottom,
                label = strings.waitingTime,
                value = Formatters.formatDurationMs(meterState.waitingSeconds),
                unit = "",
                subtext = "${strings.waitingChargeLabel}: ${strings.currencyPrefix} ${Formatters.formatLkr(meterState.fareBreakdown.waitingFareLkr)}",
                accentColor = SignalAmber,
                testTag = "waiting_tile",
                modifier = Modifier.weight(1f)
            )
            TelemetryMetricTile(
                icon = Icons.Filled.GpsFixed,
                label = strings.gpsAccuracyLabel,
                value = Formatters.formatAccuracy(meterState.gpsAccuracyMeters),
                unit = "",
                subtext = "${strings.gpsSignalLabel}: $signalLabel",
                accentColor = signalAccent,
                testTag = "gps_accuracy_tile",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun LocationAlertCard(
    status: GpsSignalStatus,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenLocationSettings: () -> Unit
) {
    val strings = LocalAppStrings.current
    val title = when (status) {
        GpsSignalStatus.PRECISE_LOCATION_REQUIRED -> strings.preciseGpsTitle
        GpsSignalStatus.GPS_DISABLED -> strings.gpsDisabled
        else -> strings.enableGpsTitle
    }
    val subtitle = when (status) {
        GpsSignalStatus.PRECISE_LOCATION_REQUIRED -> strings.preciseGpsSubtitle
        else -> strings.enableGpsSubtitle
    }
    val actionLabel = when (status) {
        GpsSignalStatus.PERMISSION_REQUIRED -> strings.grantPermissionAction
        else -> strings.openSettingsAction
    }
    val actionClick = when (status) {
        GpsSignalStatus.PERMISSION_REQUIRED -> onRequestPermission
        GpsSignalStatus.PRECISE_LOCATION_REQUIRED -> onOpenAppSettings
        else -> onOpenLocationSettings
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SignalRedBg,
        border = BorderStroke(1.dp, SignalRed.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.LocationOff,
                contentDescription = null,
                tint = SignalRed,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            Button(
                onClick = actionClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TaxiYellow,
                    contentColor = OnTaxiYellow
                ),
                modifier = Modifier.testTag("gps_fix_button")
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
