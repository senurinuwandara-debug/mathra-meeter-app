package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.ElectricRickshaw
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsNotFixed
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GpsSignalStatus
import com.example.data.model.MeterState
import com.example.data.model.MeterStatus
import com.example.data.model.TariffConfig
import com.example.localization.AppLanguage
import com.example.localization.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MeterBlack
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
import com.example.ui.theme.SignalEmeraldBg
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SignalRedBg
import com.example.ui.theme.TaxiAmber
import com.example.ui.theme.TaxiYellow
import com.example.ui.theme.TaxiYellowBright
import com.example.ui.theme.TaxiYellowContainer
import com.example.ui.theme.TextSecondary
import com.example.ui.util.Formatters

@Composable
fun MathraTopHeader(
    gpsSignal: GpsSignalStatus,
    gpsAccuracyMeters: Float?,
    isNightTariff: Boolean,
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(TaxiYellowBright, TaxiYellow, TaxiAmber)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.ElectricRickshaw,
                    contentDescription = strings.brandTitle,
                    tint = OnTaxiYellow,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = strings.brandTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    ),
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = strings.brandSubtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TaxiYellow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TariffPeriodBadge(isNightTariff = isNightTariff)

            Surface(
                onClick = onToggleLanguage,
                shape = RoundedCornerShape(12.dp),
                color = MeterGraphite,
                border = BorderStroke(1.dp, MeterBorderBright),
                modifier = Modifier.testTag("language_toggle_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Language,
                        contentDescription = strings.languageLabel,
                        tint = TaxiYellow,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = language.shortLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite
                    )
                }
            }
        }
    }
}

@Composable
fun TariffPeriodBadge(
    isNightTariff: Boolean,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val bgColor = if (isNightTariff) TaxiYellowContainer else MeterGraphite
    val borderColor = if (isNightTariff) TaxiYellow.copy(alpha = 0.7f) else MeterBorderBright
    val iconTint = if (isNightTariff) TaxiYellowBright else TaxiAmber

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (isNightTariff) Icons.Filled.NightsStay else Icons.Filled.WbSunny,
                contentDescription = if (isNightTariff) strings.nightTariff else strings.dayTariff,
                tint = iconTint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (isNightTariff) strings.nightTariff else strings.dayTariff,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isNightTariff) TaxiYellowBright else PureWhite
            )
        }
    }
}

@Composable
fun GpsStatusBanner(
    gpsSignal: GpsSignalStatus,
    accuracyMeters: Float?,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val (label, color, bgColor, activeBars) = when (gpsSignal) {
        GpsSignalStatus.STRONG -> Quadruple(strings.gpsStrong, SignalEmerald, SignalEmeraldBg, 4)
        GpsSignalStatus.GOOD -> Quadruple(strings.gpsGood, SignalEmerald, SignalEmeraldBg, 3)
        GpsSignalStatus.FAIR -> Quadruple(strings.gpsFair, SignalAmber, SignalAmberBg, 2)
        GpsSignalStatus.WEAK -> Quadruple(strings.gpsWeak, SignalRed, SignalRedBg, 1)
        GpsSignalStatus.SEARCHING -> Quadruple(strings.gpsSearching, TaxiYellow, TaxiYellowContainer, 1)
        GpsSignalStatus.SIGNAL_LOST -> Quadruple(strings.gpsSignalLost, SignalRed, SignalRedBg, 0)
        GpsSignalStatus.GPS_DISABLED -> Quadruple(strings.gpsDisabled, SignalRed, SignalRedBg, 0)
        GpsSignalStatus.PERMISSION_REQUIRED -> Quadruple(strings.gpsPermissionNeeded, SignalRed, SignalRedBg, 0)
        GpsSignalStatus.PRECISE_LOCATION_REQUIRED -> Quadruple(strings.gpsPreciseNeeded, SignalAmber, SignalAmberBg, 0)
    }

    val gpsIcon = when (gpsSignal) {
        GpsSignalStatus.STRONG, GpsSignalStatus.GOOD -> Icons.Filled.GpsFixed
        GpsSignalStatus.FAIR, GpsSignalStatus.WEAK, GpsSignalStatus.SEARCHING -> Icons.Filled.GpsNotFixed
        GpsSignalStatus.SIGNAL_LOST,
        GpsSignalStatus.GPS_DISABLED,
        GpsSignalStatus.PERMISSION_REQUIRED,
        GpsSignalStatus.PRECISE_LOCATION_REQUIRED -> Icons.Filled.GpsOff
    }

    val shouldPulse = gpsSignal == GpsSignalStatus.STRONG ||
        gpsSignal == GpsSignalStatus.GOOD ||
        gpsSignal == GpsSignalStatus.SEARCHING
    val infiniteTransition = rememberInfiniteTransition(label = "gps_radar")
    val radarScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gps_radar_scale"
    )
    val radarAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gps_radar_alpha"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MeterCarbon,
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("gps_indicator_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (shouldPulse) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .scale(radarScale)
                                .alpha(radarAlpha)
                                .clip(CircleShape)
                                .background(color)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(bgColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = gpsIcon,
                            contentDescription = strings.gpsSignalLabel,
                            tint = color,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = strings.gpsSignalLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = color
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = strings.gpsAccuracyLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = Formatters.formatAccuracy(accuracyMeters),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = PureWhite
                    )
                }
                SignalBarsIndicator(activeBars = activeBars, activeColor = color)
            }
        }
    }
}

@Composable
private fun SignalBarsIndicator(
    activeBars: Int,
    activeColor: Color
) {
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.height(22.dp)
    ) {
        for (i in 1..4) {
            val barHeight = (6 + i * 3).dp
            val isActive = i <= activeBars
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(barHeight)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (isActive) activeColor else MeterBorder)
            )
        }
    }
}

@Composable
fun DigitalFareDisplayPanel(
    meterState: MeterState,
    tariff: TariffConfig,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val infiniteTransition = rememberInfiniteTransition(label = "meter_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val animatedFare by animateFloatAsState(
        targetValue = meterState.fareBreakdown.totalFareLkr.toFloat(),
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "fare_roll"
    )

    val statusColor by animateColorAsState(
        targetValue = when (meterState.status) {
            MeterStatus.IDLE -> TextSecondary
            MeterStatus.RUNNING -> TaxiYellow
            MeterStatus.PAUSED -> SignalAmber
            MeterStatus.FINISHED -> SignalEmerald
        },
        animationSpec = tween(250),
        label = "status_color"
    )

    val statusBgColor by animateColorAsState(
        targetValue = when (meterState.status) {
            MeterStatus.IDLE -> MeterGraphiteHigh
            MeterStatus.RUNNING -> TaxiYellowContainer
            MeterStatus.PAUSED -> SignalAmberBg
            MeterStatus.FINISHED -> SignalEmeraldBg
        },
        animationSpec = tween(250),
        label = "status_bg_color"
    )

    val statusText = when (meterState.status) {
        MeterStatus.IDLE -> strings.statusVacant
        MeterStatus.RUNNING -> strings.statusHired
        MeterStatus.PAUSED -> strings.statusPaused
        MeterStatus.FINISHED -> strings.statusFinished
    }

    val borderBrush = when (meterState.status) {
        MeterStatus.RUNNING -> Brush.linearGradient(
            colors = listOf(TaxiYellowBright, TaxiYellow, TaxiAmber)
        )
        MeterStatus.PAUSED -> Brush.linearGradient(
            colors = listOf(SignalAmber, TaxiAmber.copy(alpha = 0.5f))
        )
        MeterStatus.FINISHED -> Brush.linearGradient(
            colors = listOf(SignalEmerald, SignalEmerald.copy(alpha = 0.5f))
        )
        MeterStatus.IDLE -> Brush.linearGradient(
            colors = listOf(MeterBorderBright, MeterBorder)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(MeterCarbon, MeterBlack)
                )
            )
            .border(width = 2.dp, brush = borderBrush, shape = RoundedCornerShape(26.dp))
            .drawBehind {
                // Subtle sunlight bezel glow + digital corner ticks
                val cornerLen = 14.dp.toPx()
                val pad = 12.dp.toPx()
                val tickColor = if (meterState.status == MeterStatus.RUNNING) {
                    TaxiYellow.copy(alpha = 0.55f)
                } else {
                    MeterBorderBright.copy(alpha = 0.45f)
                }
                // Top-left & bottom-right meter corner ticks
                drawLine(tickColor, Offset(pad, pad), Offset(pad + cornerLen, pad), strokeWidth = 1.5.dp.toPx())
                drawLine(tickColor, Offset(pad, pad), Offset(pad, pad + cornerLen), strokeWidth = 1.5.dp.toPx())
                drawLine(
                    tickColor,
                    Offset(size.width - pad - cornerLen, size.height - pad),
                    Offset(size.width - pad, size.height - pad),
                    strokeWidth = 1.5.dp.toPx()
                )
                drawLine(
                    tickColor,
                    Offset(size.width - pad, size.height - pad - cornerLen),
                    Offset(size.width - pad, size.height - pad),
                    strokeWidth = 1.5.dp.toPx()
                )

                if (meterState.status == MeterStatus.RUNNING) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                TaxiYellow.copy(alpha = 0.13f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.48f),
                            radius = size.width * 0.65f
                        )
                    )
                }
            }
            .padding(horizontal = 20.dp, vertical = 20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Animated Trip Status Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = Triple(meterState.status, statusText, statusColor),
                    transitionSpec = {
                        (fadeIn(tween(220)) + scaleIn(initialScale = 0.92f)) togetherWith
                            (fadeOut(tween(180)) + scaleOut(targetScale = 0.92f))
                    },
                    label = "animated_trip_status"
                ) { (currentStatus, label, color) ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = statusBgColor,
                        border = BorderStroke(1.dp, color.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("trip_status_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (currentStatus == MeterStatus.RUNNING) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .scale(pulseScale)
                                            .alpha(pulseAlpha * 0.5f)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .alpha(if (currentStatus == MeterStatus.RUNNING) pulseAlpha else 1f)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                ),
                                color = color
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = meterState.status == MeterStatus.RUNNING) {
                    val isWaiting = meterState.isWaitingTimerRunning
                    val isStoppedWait = !isWaiting && !meterState.isMoving
                    val moveColor = when {
                        isWaiting -> SignalAmber
                        isStoppedWait -> TextSecondary
                        else -> SignalEmerald
                    }
                    val moveBg = when {
                        isWaiting -> SignalAmberBg
                        isStoppedWait -> MeterGraphiteHigh
                        else -> SignalEmeraldBg
                    }
                    val moveText = when {
                        isWaiting -> strings.statusWaiting
                        isStoppedWait -> strings.waitingModeStopped
                        else -> strings.statusMoving
                    }
                    val moveIcon = if (meterState.isMoving && !isWaiting) {
                        Icons.AutoMirrored.Filled.DirectionsRun
                    } else {
                        Icons.Filled.HourglassBottom
                    }

                    AnimatedContent(
                        targetState = Triple(moveText, moveColor, moveIcon),
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                        label = "movement_badge"
                    ) { (text, color, icon) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = moveBg,
                            border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = text,
                                    tint = color,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = text,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = color
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = strings.currentFareLkr,
                style = MaterialTheme.typography.labelMedium.copy(
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = TaxiYellow
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Large Digital White Fare Numbers (High Contrast for Outdoor Sunlight)
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.testTag("fare_display")
            ) {
                Text(
                    text = strings.currencyPrefix,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = TaxiYellow,
                    modifier = Modifier.padding(bottom = 11.dp, end = 6.dp)
                )
                Text(
                    text = Formatters.formatLkr(animatedFare.toDouble()),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 62.sp,
                        lineHeight = 66.sp
                    ),
                    color = PureWhite,
                    maxLines = 1
                )
            }

            val activeRates = tariff.ratesFor(meterState.fareBreakdown.isNightTariffActive)

            AnimatedVisibility(visible = meterState.fareBreakdown.minimumFareApplied && meterState.status != MeterStatus.IDLE) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SignalAmberBg,
                    border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.7f)),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text(
                        text = strings.minimumFareAppliedBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = SignalAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MeterGraphite,
                border = BorderStroke(1.dp, MeterBorder)
            ) {
                Text(
                    text = String.format(
                        strings.rateInfoFormat,
                        activeRates.initialFareLkr,
                        tariff.initialDistanceKm,
                        activeRates.perKmRateLkr,
                        activeRates.minimumFareLkr
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            AnimatedVisibility(visible = meterState.status != MeterStatus.IDLE) {
                val fb = meterState.fareBreakdown
                Text(
                    text = "${Formatters.formatLkr(fb.initialFareLkr)} + ${Formatters.formatLkr(fb.distanceFareLkr)} + ${Formatters.formatLkr(fb.waitingFareLkr)} + ${Formatters.formatLkr(fb.additionalChargesLkr)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = TaxiYellow.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
fun TelemetryMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    unit: String,
    subtext: String? = null,
    accentColor: Color = TaxiYellow,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MeterGraphite,
        border = BorderStroke(1.dp, MeterBorderBright),
        modifier = modifier.testTag(testTag)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top accent highlight stripe for fast glanceability
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(accentColor.copy(alpha = 0.85f))
            )
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(accentColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = accentColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = PureWhite,
                        maxLines = 1
                    )
                    if (unit.isNotEmpty()) {
                        Text(
                            text = unit,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = accentColor,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }

                if (subtext != null) {
                    Text(
                        text = subtext,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun MeterControlPad(
    status: MeterStatus,
    onStartTrip: () -> Unit,
    onPauseTrip: () -> Unit,
    onResumeTrip: () -> Unit,
    onFinishTrip: () -> Unit,
    onResetClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    AnimatedContent(
        targetState = status,
        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
        label = "meter_controls",
        modifier = modifier.fillMaxWidth()
    ) { currentStatus ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (currentStatus) {
                MeterStatus.IDLE, MeterStatus.FINISHED -> {
                    TactileYellowButton(
                        text = strings.startTrip,
                        icon = Icons.Filled.PlayArrow,
                        onClick = onStartTrip,
                        containerColor = TaxiYellow,
                        contentColor = OnTaxiYellow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(66.dp)
                            .testTag("start_trip_button")
                    )

                    OutlinedButton(
                        onClick = onResetClick,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, MeterBorderBright),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MeterCarbon,
                            contentColor = TextSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.reset,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                MeterStatus.RUNNING -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPauseTrip,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.8.dp, SignalAmber),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = SignalAmberBg,
                                contentColor = SignalAmber
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(66.dp)
                                .testTag("pause_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Pause,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.pause,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }

                        TactileYellowButton(
                            text = strings.finishTrip,
                            icon = Icons.Filled.Flag,
                            onClick = onFinishTrip,
                            containerColor = TaxiYellow,
                            contentColor = OnTaxiYellow,
                            modifier = Modifier
                                .weight(1f)
                                .height(66.dp)
                                .testTag("finish_trip_button")
                        )
                    }
                }

                MeterStatus.PAUSED -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TactileYellowButton(
                            text = strings.resume,
                            icon = Icons.Filled.PlayArrow,
                            onClick = onResumeTrip,
                            containerColor = TaxiYellow,
                            contentColor = OnTaxiYellow,
                            modifier = Modifier
                                .weight(1f)
                                .height(66.dp)
                                .testTag("resume_button")
                        )

                        TactileYellowButton(
                            text = strings.finishTrip,
                            icon = Icons.Filled.Stop,
                            onClick = onFinishTrip,
                            containerColor = SignalEmerald,
                            contentColor = OnTaxiYellow,
                            modifier = Modifier
                                .weight(1f)
                                .height(66.dp)
                                .testTag("finish_trip_button")
                        )
                    }

                    OutlinedButton(
                        onClick = onResetClick,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, SignalRed.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = SignalRedBg.copy(alpha = 0.45f),
                            contentColor = SignalRed
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.reset,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TactileYellowButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "btn_scale"
    )

    Button(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 4.dp,
            pressedElevation = 1.dp
        ),
        modifier = modifier.scale(scale)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
