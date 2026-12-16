package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ElectricRickshaw
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TripEntity
import com.example.localization.LocalAppStrings
import com.example.ui.components.TariffPeriodBadge
import com.example.ui.components.TripReceiptContent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MeterBorder
import com.example.ui.theme.MeterBorderBright
import com.example.ui.theme.MeterCarbon
import com.example.ui.theme.MeterGraphite
import com.example.ui.theme.MeterGraphiteHigh
import com.example.ui.theme.OnTaxiYellow
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalEmeraldBg
import com.example.ui.theme.SignalRed
import com.example.ui.theme.TaxiYellow
import com.example.ui.theme.TaxiYellowContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.CsvExporter
import com.example.ui.util.Formatters
import com.example.ui.util.HistoryDateFilter
import com.example.ui.util.IncomeSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripHistoryScreen(
    trips: List<TripEntity>,
    totalStoredTripsCount: Int,
    incomeSummary: IncomeSummary,
    selectedFilter: HistoryDateFilter,
    customDateMillis: Long?,
    searchQuery: String,
    onSelectFilter: (HistoryDateFilter) -> Unit,
    onSelectCustomDate: (Long) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onDeleteTrip: (Long) -> Unit,
    onClearAllTrips: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var selectedTrip by remember { mutableStateOf<TripEntity?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var exportMessage by remember { mutableStateOf<String?>(null) }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val csvText = CsvExporter.generateTripsCsv(trips)
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(csvText.toByteArray(Charsets.UTF_8))
                    }
                    true
                }.getOrDefault(false)
            }
            exportMessage = if (saved) strings.csvExportSuccess else strings.csvExportFailed
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.historyTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (trips.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                val fileName = "mathra_trips_${TripEntity.formatDateKey(System.currentTimeMillis())}.csv"
                                csvLauncher.launch(fileName)
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, TaxiYellow.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TaxiYellow),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("export_csv_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.exportCsvAction,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    if (totalStoredTripsCount > 0) {
                        TextButton(
                            onClick = { showClearConfirm = true },
                            modifier = Modifier.testTag("clear_all_trips_button")
                        ) {
                            Text(
                                text = strings.clearAllTrips,
                                color = SignalRed,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = exportMessage != null) {
                exportMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SignalEmeraldBg,
                        border = BorderStroke(1.dp, SignalEmerald.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = SignalEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { exportMessage = null }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = strings.dismissLabel,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Daily / Weekly / Monthly Income Cards
            IncomeOverviewRow(summary = incomeSummary)

            Spacer(modifier = Modifier.height(10.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                singleLine = true,
                placeholder = {
                    Text(
                        text = strings.searchTripsHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = TaxiYellow
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = strings.dismissLabel,
                                tint = TextSecondary
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MeterCarbon,
                    unfocusedContainerColor = MeterCarbon,
                    focusedBorderColor = TaxiYellow,
                    unfocusedBorderColor = MeterBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trip_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Date Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChipItem(
                    label = strings.filterAll,
                    selected = selectedFilter == HistoryDateFilter.ALL,
                    onClick = { onSelectFilter(HistoryDateFilter.ALL) },
                    testTag = "filter_all_chip"
                )
                FilterChipItem(
                    label = strings.filterToday,
                    selected = selectedFilter == HistoryDateFilter.TODAY,
                    onClick = { onSelectFilter(HistoryDateFilter.TODAY) },
                    testTag = "filter_today_chip"
                )
                FilterChipItem(
                    label = strings.filterWeek,
                    selected = selectedFilter == HistoryDateFilter.WEEK,
                    onClick = { onSelectFilter(HistoryDateFilter.WEEK) },
                    testTag = "filter_week_chip"
                )
                FilterChipItem(
                    label = strings.filterMonth,
                    selected = selectedFilter == HistoryDateFilter.MONTH,
                    onClick = { onSelectFilter(HistoryDateFilter.MONTH) },
                    testTag = "filter_month_chip"
                )
                FilterChip(
                    selected = selectedFilter == HistoryDateFilter.CUSTOM_DATE,
                    onClick = { showDatePicker = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        val label = if (selectedFilter == HistoryDateFilter.CUSTOM_DATE && customDateMillis != null) {
                            TripEntity.formatDateKey(customDateMillis)
                        } else {
                            strings.filterPickDate
                        }
                        Text(text = label, style = MaterialTheme.typography.labelLarge)
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MeterGraphite,
                        labelColor = TextSecondary,
                        iconColor = TaxiYellow,
                        selectedContainerColor = TaxiYellowContainer,
                        selectedLabelColor = TaxiYellow,
                        selectedLeadingIconColor = TaxiYellow
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedFilter == HistoryDateFilter.CUSTOM_DATE,
                        borderColor = MeterBorder,
                        selectedBorderColor = TaxiYellow
                    ),
                    modifier = Modifier.testTag("filter_date_picker_chip")
                )
            }

            // Filtered totals strip
            if (trips.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${incomeSummary.filteredTripCount} ${strings.totalTrips}  •  ${Formatters.formatKm(incomeSummary.filteredDistanceKm)} ${strings.kmUnit}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = "${strings.lkrUnit} ${Formatters.formatLkr(incomeSummary.filteredTotalLkr)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = TaxiYellow
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (trips.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ElectricRickshaw,
                            contentDescription = null,
                            tint = TaxiYellow.copy(alpha = 0.6f),
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = if (totalStoredTripsCount == 0) strings.noTripsTitle else strings.noMatchingTrips,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        if (totalStoredTripsCount == 0) {
                            Text(
                                text = strings.noTripsSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(trips, key = { it.id }) { trip ->
                        TripHistoryCard(
                            trip = trip,
                            onClick = { selectedTrip = trip },
                            onDelete = { onDeleteTrip(trip.id) }
                        )
                    }
                }
            }
        }
    }

    selectedTrip?.let { trip ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedTrip = null },
            sheetState = sheetState,
            containerColor = MeterCarbon,
            contentColor = TextPrimary
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                TripReceiptContent(
                    trip = trip,
                    context = context,
                    onPrimaryAction = {
                        onDeleteTrip(trip.id)
                        selectedTrip = null
                    },
                    primaryActionLabel = strings.deleteTrip
                )
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = customDateMillis ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = utcMillis
                            }
                            val localCal = Calendar.getInstance().apply {
                                set(
                                    utcCal.get(Calendar.YEAR),
                                    utcCal.get(Calendar.MONTH),
                                    utcCal.get(Calendar.DAY_OF_MONTH),
                                    12, 0, 0
                                )
                                set(Calendar.MILLISECOND, 0)
                            }
                            onSelectCustomDate(localCal.timeInMillis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(strings.applyAction, color = TaxiYellow)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.cancelAction, color = TextSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = MeterCarbon,
            title = {
                Text(strings.confirmClearTitle, color = TextPrimary)
            },
            text = {
                Text(strings.confirmClearMessage, color = TextSecondary)
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearAllTrips()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SignalRed,
                        contentColor = TextPrimary
                    )
                ) {
                    Text(strings.clearAllTrips)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(strings.cancelAction, color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun IncomeOverviewRow(summary: IncomeSummary) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IncomeCard(
            title = strings.dailyIncomeLabel,
            amountLkr = summary.dailyIncomeLkr,
            tripsCount = summary.dailyTrips,
            tripsLabel = strings.totalTrips,
            highlighted = true,
            modifier = Modifier
                .weight(1f)
                .testTag("daily_income_card")
        )
        IncomeCard(
            title = strings.weeklyIncomeLabel,
            amountLkr = summary.weeklyIncomeLkr,
            tripsCount = summary.weeklyTrips,
            tripsLabel = strings.totalTrips,
            highlighted = false,
            modifier = Modifier
                .weight(1f)
                .testTag("weekly_income_card")
        )
        IncomeCard(
            title = strings.monthlyIncomeLabel,
            amountLkr = summary.monthlyIncomeLkr,
            tripsCount = summary.monthlyTrips,
            tripsLabel = strings.totalTrips,
            highlighted = false,
            modifier = Modifier
                .weight(1f)
                .testTag("monthly_income_card")
        )
    }
}

@Composable
private fun IncomeCard(
    title: String,
    amountLkr: Double,
    tripsCount: Int,
    tripsLabel: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MeterCarbon,
        border = BorderStroke(
            width = 1.2.dp,
            color = if (highlighted) TaxiYellow.copy(alpha = 0.75f) else MeterBorderBright
        ),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(if (highlighted) TaxiYellow else MeterBorderBright)
            )
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (highlighted) TaxiYellow else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = Formatters.formatLkr(amountLkr),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$tripsCount $tripsLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun FilterChipItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge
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
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
private fun TripHistoryCard(
    trip: TripEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val dateDisplay = trip.tripDate.ifEmpty { Formatters.formatDateOnly(trip.startTimeMillis) }
    val timeWindow = "${Formatters.formatTimeOnly(trip.startTimeMillis)} – ${Formatters.formatTimeOnly(trip.endTimeMillis)}"

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MeterGraphite,
        border = BorderStroke(1.dp, MeterBorderBright),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trip_history_card_${trip.id}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "#${trip.id}  •  $dateDisplay",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = TaxiYellow
                    )
                    Text(
                        text = timeWindow,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = strings.lkrUnit,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = TaxiYellow,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Text(
                            text = Formatters.formatLkr(trip.totalFareLkr),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = PureWhite
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TariffPeriodBadge(isNightTariff = trip.isNightTariff)
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = strings.deleteTrip,
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TripStatInline(
                    icon = Icons.Filled.Route,
                    text = "${Formatters.formatKm(trip.distanceKm)} ${strings.kmUnit}"
                )
                TripStatInline(
                    icon = Icons.Filled.AccessTime,
                    text = Formatters.formatDurationMs(trip.durationSeconds)
                )
                TripStatInline(
                    icon = Icons.Filled.HourglassBottom,
                    text = Formatters.formatDurationMs(trip.waitingSeconds)
                )
            }
        }
    }
}

@Composable
private fun TripStatInline(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold
            ),
            color = TextPrimary
        )
    }
}
