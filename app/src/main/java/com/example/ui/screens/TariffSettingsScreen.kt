package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.FareRoundingMode
import com.example.data.model.NightModeOption
import com.example.data.model.TariffConfig
import com.example.data.preferences.AppSettings
import com.example.localization.AppLanguage
import com.example.localization.LocalAppStrings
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
import com.example.ui.theme.TaxiAmber
import com.example.ui.theme.TaxiYellow
import com.example.ui.theme.TaxiYellowContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

private data class NumericEditRequest(
    val title: String,
    val initialValue: Double,
    val unitSuffix: String,
    val onConfirm: (Double) -> Unit
)

@Composable
fun TariffSettingsScreen(
    settings: AppSettings,
    onUpdateTariff: (TariffConfig) -> Unit,
    onApplyDemoEconomy: () -> Unit,
    onApplyDemoStandard: () -> Unit,
    onApplyDemoPremium: () -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetSoundAlerts: (Boolean) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onResetDemoDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val tariff = settings.tariff
    val scrollState = rememberScrollState()
    var editRequest by remember { mutableStateOf<NumericEditRequest?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = strings.settingsSavedHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            // Clearly marked Editable Demo Rates Disclaimer Banner
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SignalAmberBg,
                border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("demo_rates_notice")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = TaxiYellow,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = strings.demoRatesNoticeTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TaxiYellow
                        )
                        Text(
                            text = strings.demoRatesNoticeBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            }

            // Quick Demo Presets
            SectionCard(title = strings.tariffPresetsTitle) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PresetButton(
                        label = strings.presetDemoLow,
                        onClick = onApplyDemoEconomy,
                        modifier = Modifier.weight(1f)
                    )
                    PresetButton(
                        label = strings.presetDemoStd,
                        onClick = onApplyDemoStandard,
                        modifier = Modifier.weight(1f)
                    )
                    PresetButton(
                        label = strings.presetDemoHigh,
                        onClick = onApplyDemoPremium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Day Tariff (Editable)
            SectionCard(
                title = strings.dayTariffSection,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.WbSunny,
                        contentDescription = null,
                        tint = TaxiAmber,
                        modifier = Modifier.size(20.dp)
                    )
                }
            ) {
                EditableTariffRow(
                    label = strings.initialFareInputLabel,
                    valueText = String.format(Locale.US, "%s %.2f", strings.currencyPrefix, tariff.dayInitialFareLkr),
                    onDecrement = {
                        onUpdateTariff(tariff.copy(dayInitialFareLkr = (tariff.dayInitialFareLkr - 10.0).coerceAtLeast(0.0)))
                    },
                    onIncrement = {
                        onUpdateTariff(tariff.copy(dayInitialFareLkr = (tariff.dayInitialFareLkr + 10.0).coerceAtMost(2000.0)))
                    },
                    onTapValue = {
                        editRequest = NumericEditRequest(
                            title = "${strings.dayTariffSection} • ${strings.initialFareInputLabel}",
                            initialValue = tariff.dayInitialFareLkr,
                            unitSuffix = strings.lkrUnit
                        ) { onUpdateTariff(tariff.copy(dayInitialFareLkr = it)) }
                    },
                    testTag = "day_initial_fare_row"
                )
                HorizontalDivider(color = MeterBorder)

                EditableTariffRow(
                    label = strings.perKmRateInputLabel,
                    valueText = String.format(Locale.US, "%s %.2f", strings.currencyPrefix, tariff.dayPerKmRateLkr),
                    onDecrement = {
                        onUpdateTariff(tariff.copy(dayPerKmRateLkr = (tariff.dayPerKmRateLkr - 5.0).coerceAtLeast(0.0)))
                    },
                    onIncrement = {
                        onUpdateTariff(tariff.copy(dayPerKmRateLkr = (tariff.dayPerKmRateLkr + 5.0).coerceAtMost(1000.0)))
                    },
                    onTapValue = {
                        editRequest = NumericEditRequest(
                            title = "${strings.dayTariffSection} • ${strings.perKmRateInputLabel}",
                            initialValue = tariff.dayPerKmRateLkr,
                            unitSuffix = strings.lkrUnit
                        ) { onUpdateTariff(tariff.copy(dayPerKmRateLkr = it)) }
                    },
                    testTag = "day_per_km_row"
                )
                HorizontalDivider(color = MeterBorder)

                EditableTariffRow(
                    label = strings.waitingRateInputLabel,
                    valueText = String.format(Locale.US, "%s %.2f", strings.currencyPrefix, tariff.dayWaitingRatePerMinLkr),
                    onDecrement = {
                        onUpdateTariff(tariff.copy(dayWaitingRatePerMinLkr = (tariff.dayWaitingRatePerMinLkr - 1.0).coerceAtLeast(0.0)))
                    },
                    onIncrement = {
                        onUpdateTariff(tariff.copy(dayWaitingRatePerMinLkr = (tariff.dayWaitingRatePerMinLkr + 1.0).coerceAtMost(200.0)))
                    },
                    onTapValue = {
                        editRequest = NumericEditRequest(
                            title = "${strings.dayTariffSection} • ${strings.waitingRateInputLabel}",
                            initialValue = tariff.dayWaitingRatePerMinLkr,
                            unitSuffix = strings.lkrUnit
                        ) { onUpdateTariff(tariff.copy(dayWaitingRatePerMinLkr = it)) }
                    },
                    testTag = "day_waiting_row"
                )
                HorizontalDivider(color = MeterBorder)

                EditableTariffRow(
                    label = strings.minimumFareInputLabel,
                    valueText = String.format(Locale.US, "%s %.2f", strings.currencyPrefix, tariff.dayMinimumFareLkr),
                    onDecrement = {
                        onUpdateTariff(tariff.copy(dayMinimumFareLkr = (tariff.dayMinimumFareLkr - 10.0).coerceAtLeast(0.0)))
                    },
                    onIncrement = {
                        onUpdateTariff(tariff.copy(dayMinimumFareLkr = (tariff.dayMinimumFareLkr + 10.0).coerceAtMost(2000.0)))
                    },
                    onTapValue = {
                        editRequest = NumericEditRequest(
                            title = "${strings.dayTariffSection} • ${strings.minimumFareInputLabel}",
                            initialValue = tariff.dayMinimumFareLkr,
                            unitSuffix = strings.lkrUnit
                        ) { onUpdateTariff(tariff.copy(dayMinimumFareLkr = it)) }
                    },
                    testTag = "day_min_fare_row"
                )
            }

            // Night Tariff (Editable)
            SectionCard(
                title = strings.nightTariffSection,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.NightsStay,
                        contentDescription = null,
                        tint = TaxiYellow,
                        modifier = Modifier.size(20.dp)
                    )
                }
            ) {
                EditableTariffRow(
                    label = strings.initialFareInputLabel,
                    valueText = String.format(Locale.US, "%s %.2f", strings.currencyPrefix, tariff.nightInitialFareLkr),
                    onDecrement = {
                        onUpdateTariff(tariff.copy(nightInitialFareLkr = (tariff.nightInitialFareLkr - 10.0).coerceAtLeast(0.0)))
                    },
                    onIncrement = {
                        onUpdateTariff(tariff.copy(nightInitialFareLkr = (tariff.nightInitialFareLkr + 10.0).coerceAtMost(2000.0)))
                    },
                    onTapValue = {
                        editRequest = NumericEditRequest(
                            title = "${strings.nightTariffSection} • ${strings.initialFareInputLabel}",
                            initialValue = tariff.nightInitialFareLkr,
                            unitSuffix = strings.lkrUnit
                        ) { onUpdateTariff(tariff.copy(nightInitialFareLkr = it)) }
                    },
                    testTag = "night_initial_fare_row"
                )
                HorizontalDivider(color = MeterBorder)

                EditableTariffRow(
                    label = strings.perKmRateInputLabel,
                    valueText = String.format(Locale.US, "%s %.2f", strings.currencyPrefix, tariff.nightPerKmRateLkr),
                    onDecrement = {
                        onUpdateTariff(tariff.copy(nightPerKmRateLkr = (tariff.nightPerKmRateLkr - 5.0).coerceAtLeast(0.0)))
                    },
                    onIncrement = {
                        onUpdateTariff(tariff.copy(nightPerKmRateLkr = (tariff.nightPerKmRateLkr + 5.0).coerceAtMost(1000.0)))
                    },
                    onTapValue = {
                        editRequest = NumericEditRequest(
                            title = "${strings.nightTariffSection} • ${strings.perKmRateInputLabel}",
                            initialValue = tariff.nightPerKmRateLkr,
                            unitSuffix = strings.lkrUnit
                        ) { onUpdateTariff(tariff.copy(nightPerKmRateLkr = it)) }
                    },
                    testTag = "night_per_km_row"
                )
                HorizontalDivider(color = MeterBorder)

                EditableTariffRow(
                    label = strings.waitingRateInputLabel,
                    valueText = String.format(Locale.US, "%s %.2f", strings.currencyPrefix, tariff.nightWaitingRatePerMinLkr),
                    onDecrement = {
                        onUpdateTariff(tariff.copy(nightWaitingRatePerMinLkr = (tariff.nightWaitingRatePerMinLkr - 1.0).coerceAtLeast(0.0)))
                    },
                    onIncrement = {
                        onUpdateTariff(tariff.copy(nightWaitingRatePerMinLkr = (tariff.nightWaitingRatePerMinLkr + 1.0).coerceAtMost(200.0)))
                    },
                    onTapValue = {
                        editRequest = NumericEditRequest(
                            title = "${strings.nightTariffSection} • ${strings.waitingRateInputLabel}",
                            initialValue = tariff.nightWaitingRatePerMinLkr,
                            unitSuffix = strings.lkrUnit
                        ) { onUpdateTariff(tariff.copy(nightWaitingRatePerMinLkr = it)) }
                    },
                    testTag = "night_waiting_row"
                )
                HorizontalDivider(color = MeterBorder)

                EditableTariffRow(
                    label = strings.minimumFareInputLabel,
                    valueText = String.format(Locale.US, "%s %.2f", strings.currencyPrefix, tariff.nightMinimumFareLkr),
                    onDecrement = {
                        onUpdateTariff(tariff.copy(nightMinimumFareLkr = (tariff.nightMinimumFareLkr - 10.0).coerceAtLeast(0.0)))
                    },
                    onIncrement = {
                        onUpdateTariff(tariff.copy(nightMinimumFareLkr = (tariff.nightMinimumFareLkr + 10.0).coerceAtMost(2000.0)))
                    },
                    onTapValue = {
                        editRequest = NumericEditRequest(
                            title = "${strings.nightTariffSection} • ${strings.minimumFareInputLabel}",
                            initialValue = tariff.nightMinimumFareLkr,
                            unitSuffix = strings.lkrUnit
                        ) { onUpdateTariff(tariff.copy(nightMinimumFareLkr = it)) }
                    },
                    testTag = "night_min_fare_row"
                )
            }

            // General Fare, Schedule, Additional Charges & Rounding
            SectionCard(title = strings.generalTariffSection) {
                Text(
                    text = strings.nightModeLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SelectionChip(
                        label = strings.nightModeAuto,
                        selected = tariff.nightModeOption == NightModeOption.AUTO,
                        onClick = { onUpdateTariff(tariff.copy(nightModeOption = NightModeOption.AUTO)) },
                        modifier = Modifier.weight(1.25f)
                    )
                    SelectionChip(
                        label = strings.nightModeOff,
                        selected = tariff.nightModeOption == NightModeOption.ALWAYS_OFF,
                        onClick = { onUpdateTariff(tariff.copy(nightModeOption = NightModeOption.ALWAYS_OFF)) },
                        modifier = Modifier.weight(0.9f)
                    )
                    SelectionChip(
                        label = strings.nightModeOn,
                        selected = tariff.nightModeOption == NightModeOption.ALWAYS_ON,
                        onClick = { onUpdateTariff(tariff.copy(nightModeOption = NightModeOption.ALWAYS_ON)) },
                        modifier = Modifier.weight(0.95f)
                    )
                }

                HorizontalDivider(color = MeterBorder)

                Text(
                    text = strings.roundingModeLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SelectionChip(
                        label = strings.roundingExact,
                        selected = tariff.roundingMode == FareRoundingMode.EXACT_CENTS,
                        onClick = { onUpdateTariff(tariff.copy(roundingMode = FareRoundingMode.EXACT_CENTS)) },
                        modifier = Modifier.weight(1f)
                    )
                    SelectionChip(
                        label = strings.roundingNearest1,
                        selected = tariff.roundingMode == FareRoundingMode.NEAREST_1_LKR,
                        onClick = { onUpdateTariff(tariff.copy(roundingMode = FareRoundingMode.NEAREST_1_LKR)) },
                        modifier = Modifier.weight(1f)
                    )
                    SelectionChip(
                        label = strings.roundingNearest5,
                        selected = tariff.roundingMode == FareRoundingMode.NEAREST_5_LKR,
                        onClick = { onUpdateTariff(tariff.copy(roundingMode = FareRoundingMode.NEAREST_5_LKR)) },
                        modifier = Modifier.weight(1f)
                    )
                    SelectionChip(
                        label = strings.roundingNearest10,
                        selected = tariff.roundingMode == FareRoundingMode.NEAREST_10_LKR,
                        onClick = { onUpdateTariff(tariff.copy(roundingMode = FareRoundingMode.NEAREST_10_LKR)) },
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = MeterBorder)

                EditableTariffRow(
                    label = strings.initialDistanceInputLabel,
                    valueText = String.format(Locale.US, "%.1f %s", tariff.initialDistanceKm, strings.kmUnit),
                    onDecrement = {
                        onUpdateTariff(tariff.copy(initialDistanceKm = (tariff.initialDistanceKm - 0.5).coerceAtLeast(0.0)))
                    },
                    onIncrement = {
                        onUpdateTariff(tariff.copy(initialDistanceKm = (tariff.initialDistanceKm + 0.5).coerceAtMost(10.0)))
                    },
                    onTapValue = {
                        editRequest = NumericEditRequest(
                            title = strings.initialDistanceInputLabel,
                            initialValue = tariff.initialDistanceKm,
                            unitSuffix = strings.kmUnit
                        ) { onUpdateTariff(tariff.copy(initialDistanceKm = it.coerceIn(0.0, 10.0))) }
                    },
                    testTag = "initial_distance_row"
                )
                HorizontalDivider(color = MeterBorder)

                EditableTariffRow(
                    label = strings.additionalChargesInputLabel,
                    valueText = String.format(Locale.US, "%s %.2f", strings.currencyPrefix, tariff.defaultAdditionalChargesLkr),
                    onDecrement = {
                        onUpdateTariff(tariff.copy(defaultAdditionalChargesLkr = (tariff.defaultAdditionalChargesLkr - 10.0).coerceAtLeast(0.0)))
                    },
                    onIncrement = {
                        onUpdateTariff(tariff.copy(defaultAdditionalChargesLkr = (tariff.defaultAdditionalChargesLkr + 10.0).coerceAtMost(2000.0)))
                    },
                    onTapValue = {
                        editRequest = NumericEditRequest(
                            title = strings.additionalChargesInputLabel,
                            initialValue = tariff.defaultAdditionalChargesLkr,
                            unitSuffix = strings.lkrUnit
                        ) { onUpdateTariff(tariff.copy(defaultAdditionalChargesLkr = it)) }
                    },
                    testTag = "default_additional_charges_row"
                )
                HorizontalDivider(color = MeterBorder)

                EditableTariffRow(
                    label = strings.waitingSpeedThresholdLabel,
                    valueText = String.format(Locale.US, "%.1f %s", tariff.waitingSpeedThresholdKmh, strings.kmhUnit),
                    onDecrement = {
                        onUpdateTariff(tariff.copy(waitingSpeedThresholdKmh = (tariff.waitingSpeedThresholdKmh - 0.5).coerceAtLeast(0.5)))
                    },
                    onIncrement = {
                        onUpdateTariff(tariff.copy(waitingSpeedThresholdKmh = (tariff.waitingSpeedThresholdKmh + 0.5).coerceAtMost(15.0)))
                    },
                    onTapValue = {
                        editRequest = NumericEditRequest(
                            title = strings.waitingSpeedThresholdLabel,
                            initialValue = tariff.waitingSpeedThresholdKmh,
                            unitSuffix = strings.kmhUnit
                        ) { onUpdateTariff(tariff.copy(waitingSpeedThresholdKmh = it.coerceIn(0.5, 15.0))) }
                    },
                    testTag = "waiting_speed_row"
                )

                Text(
                    text = strings.fareFormulaHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            // Preferences
            SectionCard(title = strings.preferencesSection) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.languageLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = settings.language == lang,
                                onClick = { onSetLanguage(lang) },
                                label = { Text(lang.nativeName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MeterGraphiteHigh,
                                    labelColor = TextSecondary,
                                    selectedContainerColor = TaxiYellow,
                                    selectedLabelColor = OnTaxiYellow
                                ),
                                modifier = Modifier.testTag("language_chip_${lang.code}")
                            )
                        }
                    }
                }

                HorizontalDivider(color = MeterBorder)

                PreferenceSwitchRow(
                    title = strings.soundAlertsLabel,
                    subtitle = strings.soundAlertsDesc,
                    checked = settings.soundAlertsEnabled,
                    onCheckedChange = onSetSoundAlerts,
                    testTag = "sound_alerts_switch"
                )

                HorizontalDivider(color = MeterBorder)

                PreferenceSwitchRow(
                    title = strings.keepScreenOnLabel,
                    subtitle = strings.keepScreenOnDesc,
                    checked = settings.keepScreenOn,
                    onCheckedChange = onSetKeepScreenOn,
                    testTag = "keep_screen_on_switch"
                )
            }

            OutlinedButton(
                onClick = onResetDemoDefaults,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MeterBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TaxiYellow),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("restore_defaults_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.RestartAlt,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.resetDefaultsButton, style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    editRequest?.let { req ->
        var textValue by remember(req) {
            mutableStateOf(String.format(Locale.US, "%.2f", req.initialValue))
        }
        AlertDialog(
            onDismissRequest = { editRequest = null },
            containerColor = MeterCarbon,
            title = {
                Text(
                    text = req.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { textValue = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    suffix = { Text(req.unitSuffix) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = textValue.trim().toDoubleOrNull()?.coerceAtLeast(0.0)
                        if (parsed != null) {
                            req.onConfirm(parsed)
                        }
                        editRequest = null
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
                TextButton(onClick = { editRequest = null }) {
                    Text(strings.cancelAction, color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    leadingIcon: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MeterCarbon,
        border = BorderStroke(1.dp, MeterBorderBright),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                leadingIcon?.invoke()
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TaxiYellow
                )
            }
            content()
        }
    }
}

@Composable
private fun PresetButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MeterGraphiteHigh,
            contentColor = TextPrimary
        ),
        border = BorderStroke(1.dp, MeterBorder),
        modifier = modifier.height(48.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1
        )
    }
}

@Composable
private fun EditableTariffRow(
    label: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onTapValue: () -> Unit,
    testTag: String
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onDecrement,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MeterGraphite,
                    contentColor = TaxiYellow
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = String.format(strings.decreaseValueDescFormat, label),
                    modifier = Modifier.size(18.dp)
                )
            }

            Surface(
                onClick = onTapValue,
                shape = RoundedCornerShape(10.dp),
                color = MeterGraphiteHigh,
                border = BorderStroke(1.dp, TaxiYellow.copy(alpha = 0.55f))
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = PureWhite,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                )
            }

            IconButton(
                onClick = onIncrement,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MeterGraphite,
                    contentColor = TaxiYellow
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = String.format(strings.increaseValueDescFormat, label),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SelectionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MeterGraphite,
            labelColor = TextSecondary,
            selectedContainerColor = TaxiYellowContainer,
            selectedLabelColor = TaxiYellow
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MeterBorder,
            selectedBorderColor = TaxiYellow
        ),
        modifier = modifier
    )
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnTaxiYellow,
                checkedTrackColor = TaxiYellow,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = MeterGraphiteHigh
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
