package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ElectricRickshaw
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TripEntity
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
import com.example.ui.theme.TaxiAmber
import com.example.ui.theme.TaxiYellow
import com.example.ui.theme.TaxiYellowBright
import com.example.ui.theme.TextSecondary
import com.example.ui.util.Formatters

@Composable
fun TripReceiptContent(
    trip: TripEntity,
    context: Context,
    onPrimaryAction: () -> Unit,
    primaryActionLabel: String,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val tripDateDisplay = trip.tripDate.ifEmpty { Formatters.formatDateOnly(trip.startTimeMillis) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Modern Taxi Receipt Card with glowing yellow header band & perforated ticket divider
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MeterGraphite,
            border = BorderStroke(1.2.dp, MeterBorderBright),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("modern_receipt_card")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Yellow Brand Header Strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(TaxiYellow, TaxiAmber)
                            )
                        )
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MeterBlack),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ElectricRickshaw,
                                    contentDescription = strings.brandTitle,
                                    tint = TaxiYellow,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = strings.brandTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    ),
                                    color = OnTaxiYellow
                                )
                                Text(
                                    text = strings.receiptIssuedBadge,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = OnTaxiYellow.copy(alpha = 0.8f)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            if (trip.id > 0L) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MeterBlack
                                ) {
                                    Text(
                                        text = "#${trip.id}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = TaxiYellow,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            TariffPeriodBadge(isNightTariff = trip.isNightTariff)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Hero Final Fare Ticket Showcase (Large White Digital Display)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MeterBlack,
                        border = BorderStroke(1.dp, TaxiYellow.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = strings.totalFareLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    letterSpacing = 1.4.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = TaxiYellow
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = strings.lkrUnit,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = TaxiYellowBright,
                                    modifier = Modifier.padding(bottom = 7.dp, end = 6.dp)
                                )
                                Text(
                                    text = Formatters.formatLkr(trip.totalFareLkr),
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontSize = 42.sp,
                                        lineHeight = 46.sp
                                    ),
                                    color = PureWhite
                                )
                            }
                            if (trip.minimumFareApplied) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SignalAmberBg,
                                    border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = strings.minimumFareAppliedBadge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = SignalAmber,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Key Telemetry Mini-Cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReceiptStatChip(
                            icon = Icons.Filled.Route,
                            label = strings.distanceTravelled,
                            value = "${Formatters.formatKm(trip.distanceKm)} ${strings.kmUnit}",
                            accent = TaxiYellow,
                            modifier = Modifier.weight(1f)
                        )
                        ReceiptStatChip(
                            icon = Icons.Filled.AccessTime,
                            label = strings.tripDuration,
                            value = Formatters.formatDurationMs(trip.durationSeconds),
                            accent = PureWhite,
                            modifier = Modifier.weight(1f)
                        )
                        ReceiptStatChip(
                            icon = Icons.Filled.HourglassBottom,
                            label = strings.waitingTime,
                            value = Formatters.formatDurationMs(trip.waitingSeconds),
                            accent = SignalAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Perforated Ticket Tear Line
                    PerforatedTicketDivider()

                    // Timestamps & Speed Details
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        ReceiptRow(label = strings.tripDateLabel, value = tripDateDisplay)
                        ReceiptRow(label = strings.startTimeLabel, value = Formatters.formatTimeOnly(trip.startTimeMillis))
                        ReceiptRow(label = strings.endTimeLabel, value = Formatters.formatTimeOnly(trip.endTimeMillis))
                        ReceiptRow(
                            label = "${strings.avgSpeedLabel} / ${strings.maxSpeedLabel}",
                            value = "${Formatters.formatSpeed(trip.avgSpeedKmh)} / ${Formatters.formatSpeed(trip.maxSpeedKmh)} ${strings.kmhUnit}"
                        )
                    }

                    HorizontalDivider(color = MeterBorder)

                    // Itemized Fare Breakdown
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        ReceiptRow(
                            label = strings.initialFareLabel,
                            value = "${strings.currencyPrefix} ${Formatters.formatLkr(trip.baseFareLkr)}"
                        )
                        ReceiptRow(
                            label = strings.distanceFareLabel,
                            value = "${strings.currencyPrefix} ${Formatters.formatLkr(trip.distanceFareLkr)}"
                        )
                        ReceiptRow(
                            label = strings.waitingFareLabel,
                            value = "${strings.currencyPrefix} ${Formatters.formatLkr(trip.waitingFareLkr)}"
                        )
                        ReceiptRow(
                            label = strings.additionalChargesLabel,
                            value = "${strings.currencyPrefix} ${Formatters.formatLkr(trip.additionalChargesLkr)}",
                            valueColor = if (trip.additionalChargesLkr > 0.0) TaxiAmber else PureWhite
                        )
                    }
                }
            }
        }

        // Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = {
                    try {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "${strings.brandTitle} - ${strings.tripSummaryTitle}")
                            putExtra(Intent.EXTRA_TEXT, Formatters.buildShareReceiptText(trip, strings))
                        }
                        context.startActivity(Intent.createChooser(shareIntent, strings.shareReceipt))
                    } catch (_: Exception) {
                        // Safe fallback if no share target exists
                    }
                },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.2.dp, MeterBorderBright),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MeterGraphite,
                    contentColor = PureWhite
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .testTag("share_receipt_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = null,
                    tint = TaxiYellow,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.shareReceipt,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = onPrimaryAction,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TaxiYellow,
                    contentColor = OnTaxiYellow
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .testTag("receipt_primary_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = primaryActionLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PerforatedTicketDivider() {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(14.dp)
    ) {
        val midY = size.height / 2f
        val dash = 6.dp.toPx()
        val gap = 5.dp.toPx()
        drawLine(
            color = MeterBorderBright,
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, gap), 0f)
        )
    }
}

@Composable
private fun ReceiptStatChip(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MeterCarbon,
        border = BorderStroke(1.dp, MeterBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ReceiptRow(
    label: String,
    value: String,
    valueColor: Color = PureWhite
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold
            ),
            color = valueColor
        )
    }
}
