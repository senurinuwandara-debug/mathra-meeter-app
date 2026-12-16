package com.example.ui.util

import com.example.data.local.TripEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class HistoryDateFilter {
    ALL,
    TODAY,
    WEEK,
    MONTH,
    CUSTOM_DATE
}

data class IncomeSummary(
    val dailyIncomeLkr: Double = 0.0,
    val dailyTrips: Int = 0,
    val weeklyIncomeLkr: Double = 0.0,
    val weeklyTrips: Int = 0,
    val monthlyIncomeLkr: Double = 0.0,
    val monthlyTrips: Int = 0,
    val filteredTotalLkr: Double = 0.0,
    val filteredTripCount: Int = 0,
    val filteredDistanceKm: Double = 0.0
)

object TripAnalytics {

    fun startOfDayMillis(timeMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun startOfWeekMillis(timeMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
        }
        return cal.timeInMillis
    }

    fun startOfMonthMillis(timeMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timeMillis
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun filterTrips(
        allTrips: List<TripEntity>,
        dateFilter: HistoryDateFilter,
        customDateMillis: Long?,
        searchQuery: String,
        nowMillis: Long = System.currentTimeMillis()
    ): List<TripEntity> {
        val dayStart = startOfDayMillis(nowMillis)
        val weekStart = startOfWeekMillis(nowMillis)
        val monthStart = startOfMonthMillis(nowMillis)

        val dateFiltered = when (dateFilter) {
            HistoryDateFilter.ALL -> allTrips
            HistoryDateFilter.TODAY -> allTrips.filter { it.startTimeMillis >= dayStart }
            HistoryDateFilter.WEEK -> allTrips.filter { it.startTimeMillis >= weekStart }
            HistoryDateFilter.MONTH -> allTrips.filter { it.startTimeMillis >= monthStart }
            HistoryDateFilter.CUSTOM_DATE -> {
                if (customDateMillis == null) {
                    allTrips
                } else {
                    val targetKey = TripEntity.formatDateKey(customDateMillis)
                    val rangeStart = startOfDayMillis(customDateMillis)
                    val rangeEnd = rangeStart + 24L * 3600L * 1000L
                    allTrips.filter { trip ->
                        trip.tripDate == targetKey ||
                            (trip.startTimeMillis in rangeStart until rangeEnd)
                    }
                }
            }
        }

        val q = searchQuery.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) return dateFiltered

        return dateFiltered.filter { trip ->
            val dateText = trip.tripDate.ifEmpty { TripEntity.formatDateKey(trip.startTimeMillis) }
            val formattedDate = Formatters.formatDateTime(trip.startTimeMillis).lowercase(Locale.getDefault())
            val fareText = Formatters.formatLkr(trip.totalFareLkr)
            val distText = Formatters.formatKm(trip.distanceKm)
            val tariffTag = if (trip.isNightTariff) "night රාත්‍රී" else "day දිවා"
            val idTag = "#${trip.id}"

            dateText.lowercase(Locale.getDefault()).contains(q) ||
                formattedDate.contains(q) ||
                fareText.contains(q) ||
                distText.contains(q) ||
                tariffTag.contains(q) ||
                idTag.contains(q)
        }
    }

    fun computeIncomeSummary(
        allTrips: List<TripEntity>,
        filteredTrips: List<TripEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): IncomeSummary {
        val dayStart = startOfDayMillis(nowMillis)
        val weekStart = startOfWeekMillis(nowMillis)
        val monthStart = startOfMonthMillis(nowMillis)

        val dailyList = allTrips.filter { it.startTimeMillis >= dayStart }
        val weeklyList = allTrips.filter { it.startTimeMillis >= weekStart }
        val monthlyList = allTrips.filter { it.startTimeMillis >= monthStart }

        return IncomeSummary(
            dailyIncomeLkr = dailyList.sumOf { it.totalFareLkr },
            dailyTrips = dailyList.size,
            weeklyIncomeLkr = weeklyList.sumOf { it.totalFareLkr },
            weeklyTrips = weeklyList.size,
            monthlyIncomeLkr = monthlyList.sumOf { it.totalFareLkr },
            monthlyTrips = monthlyList.size,
            filteredTotalLkr = filteredTrips.sumOf { it.totalFareLkr },
            filteredTripCount = filteredTrips.size,
            filteredDistanceKm = filteredTrips.sumOf { it.distanceKm }
        )
    }
}

object CsvExporter {

    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.US)

    fun generateTripsCsv(trips: List<TripEntity>): String {
        val sb = StringBuilder()
        sb.appendLine(
            "Trip ID,Trip Date,Start Time,End Time,Tariff,Distance (KM),Travel Duration,Waiting Duration,Starting Fare (LKR),Distance Fare (LKR),Waiting Fare (LKR),Additional Charges (LKR),Minimum Fare Applied,Final Fare (LKR)"
        )
        for (trip in trips) {
            val dateKey = trip.tripDate.ifEmpty { TripEntity.formatDateKey(trip.startTimeMillis) }
            val startTime = if (trip.startTimeMillis > 0L) timeFormatter.format(Date(trip.startTimeMillis)) else "--"
            val endTime = if (trip.endTimeMillis > 0L) timeFormatter.format(Date(trip.endTimeMillis)) else "--"
            val tariff = if (trip.isNightTariff) "Night" else "Day"

            val row = listOf(
                trip.id.toString(),
                escapeCsv(dateKey),
                escapeCsv(startTime),
                escapeCsv(endTime),
                tariff,
                Formatters.formatKm(trip.distanceKm),
                Formatters.formatDurationHms(trip.durationSeconds),
                Formatters.formatDurationHms(trip.waitingSeconds),
                Formatters.formatLkr(trip.baseFareLkr),
                Formatters.formatLkr(trip.distanceFareLkr),
                Formatters.formatLkr(trip.waitingFareLkr),
                Formatters.formatLkr(trip.additionalChargesLkr),
                if (trip.minimumFareApplied) "Yes" else "No",
                Formatters.formatLkr(trip.totalFareLkr)
            ).joinToString(",")
            sb.appendLine(row)
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        return if (value.contains(',') || value.contains('"') || value.contains('\n')) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}
