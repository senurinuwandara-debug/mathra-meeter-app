package com.example

import com.example.data.local.TripEntity
import com.example.ui.util.CsvExporter
import com.example.ui.util.HistoryDateFilter
import com.example.ui.util.TripAnalytics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class TripAnalyticsTest {

    private fun calAt(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun sampleTrip(
        id: Long,
        startMillis: Long,
        endMillis: Long,
        distanceMeters: Double = 3200.0,
        durationSeconds: Long = 600L,
        waitingSeconds: Long = 120L,
        baseFare: Double = 100.0,
        distanceFare: Double = 240.0,
        waitingFare: Double = 20.0,
        additionalCharges: Double = 0.0,
        minimumFareApplied: Boolean = false,
        totalFare: Double = 360.0,
        isNightTariff: Boolean = false
    ): TripEntity {
        return TripEntity(
            id = id,
            tripDate = TripEntity.formatDateKey(startMillis),
            startTimeMillis = startMillis,
            endTimeMillis = endMillis,
            distanceMeters = distanceMeters,
            durationSeconds = durationSeconds,
            waitingSeconds = waitingSeconds,
            baseFareLkr = baseFare,
            distanceFareLkr = distanceFare,
            waitingFareLkr = waitingFare,
            additionalChargesLkr = additionalCharges,
            minimumFareApplied = minimumFareApplied,
            nightSurchargeLkr = 0.0,
            totalFareLkr = totalFare,
            isNightTariff = isNightTariff,
            avgSpeedKmh = 24.0,
            maxSpeedKmh = 42.0
        )
    }

    @Test
    fun `computeIncomeSummary aggregates daily weekly and monthly totals accurately`() {
        // Choose Wednesday, May 14, 2025 at 16:00 as "now"
        val nowMillis = calAt(2025, Calendar.MAY, 14, 16, 0)

        val todayTrip = sampleTrip(
            id = 1L,
            startMillis = calAt(2025, Calendar.MAY, 14, 9, 15),
            endMillis = calAt(2025, Calendar.MAY, 14, 9, 30),
            totalFare = 450.0
        )
        val sameWeekEarlierTrip = sampleTrip(
            id = 2L,
            startMillis = calAt(2025, Calendar.MAY, 12, 11, 0),
            endMillis = calAt(2025, Calendar.MAY, 12, 11, 20),
            totalFare = 300.0
        )
        val sameMonthEarlierWeekTrip = sampleTrip(
            id = 3L,
            startMillis = calAt(2025, Calendar.MAY, 2, 14, 0),
            endMillis = calAt(2025, Calendar.MAY, 2, 14, 25),
            totalFare = 550.0
        )
        val previousMonthTrip = sampleTrip(
            id = 4L,
            startMillis = calAt(2025, Calendar.APRIL, 25, 21, 0),
            endMillis = calAt(2025, Calendar.APRIL, 25, 21, 18),
            totalFare = 700.0,
            isNightTariff = true
        )

        val allTrips = listOf(todayTrip, sameWeekEarlierTrip, sameMonthEarlierWeekTrip, previousMonthTrip)
        val summary = TripAnalytics.computeIncomeSummary(allTrips, allTrips, nowMillis = nowMillis)

        assertEquals(450.0, summary.dailyIncomeLkr, 0.01)
        assertEquals(1, summary.dailyTrips)

        assertEquals(750.0, summary.weeklyIncomeLkr, 0.01)
        assertEquals(2, summary.weeklyTrips)

        assertEquals(1300.0, summary.monthlyIncomeLkr, 0.01)
        assertEquals(3, summary.monthlyTrips)

        assertEquals(2000.0, summary.filteredTotalLkr, 0.01)
        assertEquals(4, summary.filteredTripCount)
    }

    @Test
    fun `filterTrips supports TODAY WEEK MONTH CUSTOM_DATE and search query`() {
        val nowMillis = calAt(2025, Calendar.MAY, 14, 16, 0)

        val t1 = sampleTrip(101L, calAt(2025, Calendar.MAY, 14, 8, 0), calAt(2025, Calendar.MAY, 14, 8, 15), distanceMeters = 4500.0, totalFare = 520.0)
        val t2 = sampleTrip(102L, calAt(2025, Calendar.MAY, 12, 10, 0), calAt(2025, Calendar.MAY, 12, 10, 20), distanceMeters = 2100.0, totalFare = 310.0)
        val t3 = sampleTrip(103L, calAt(2025, Calendar.MAY, 3, 22, 0), calAt(2025, Calendar.MAY, 3, 22, 12), distanceMeters = 1800.0, totalFare = 410.0, isNightTariff = true)
        val t4 = sampleTrip(104L, calAt(2025, Calendar.APRIL, 20, 15, 0), calAt(2025, Calendar.APRIL, 20, 15, 30), distanceMeters = 6000.0, totalFare = 820.0)
        val trips = listOf(t1, t2, t3, t4)

        assertEquals(1, TripAnalytics.filterTrips(trips, HistoryDateFilter.TODAY, null, "", nowMillis).size)
        assertEquals(2, TripAnalytics.filterTrips(trips, HistoryDateFilter.WEEK, null, "", nowMillis).size)
        assertEquals(3, TripAnalytics.filterTrips(trips, HistoryDateFilter.MONTH, null, "", nowMillis).size)
        assertEquals(4, TripAnalytics.filterTrips(trips, HistoryDateFilter.ALL, null, "", nowMillis).size)

        val customFiltered = TripAnalytics.filterTrips(
            allTrips = trips,
            dateFilter = HistoryDateFilter.CUSTOM_DATE,
            customDateMillis = calAt(2025, Calendar.MAY, 3, 12, 0),
            searchQuery = "",
            nowMillis = nowMillis
        )
        assertEquals(listOf(t3), customFiltered)

        // Search by Trip ID
        assertEquals(listOf(t2), TripAnalytics.filterTrips(trips, HistoryDateFilter.ALL, null, "#102", nowMillis))
        // Search by Night tariff
        assertEquals(listOf(t3), TripAnalytics.filterTrips(trips, HistoryDateFilter.ALL, null, "night", nowMillis))
        // Search by Fare
        assertEquals(listOf(t4), TripAnalytics.filterTrips(trips, HistoryDateFilter.ALL, null, "820.00", nowMillis))
        // Search by Date
        assertEquals(listOf(t1), TripAnalytics.filterTrips(trips, HistoryDateFilter.ALL, null, "2025-05-14", nowMillis))
    }

    @Test
    fun `generateTripsCsv includes all required columns and accurate values`() {
        val start = calAt(2025, Calendar.MAY, 14, 9, 5)
        val end = calAt(2025, Calendar.MAY, 14, 9, 25)
        val trip = sampleTrip(
            id = 7L,
            startMillis = start,
            endMillis = end,
            distanceMeters = 5250.0,
            durationSeconds = 1200L,
            waitingSeconds = 180L,
            baseFare = 100.0,
            distanceFare = 425.0,
            waitingFare = 30.0,
            additionalCharges = 50.0,
            minimumFareApplied = false,
            totalFare = 605.0,
            isNightTariff = false
        )

        val csv = CsvExporter.generateTripsCsv(listOf(trip)).trim()
        val lines = csv.lines()
        assertEquals(2, lines.size)

        val header = lines[0]
        assertTrue(header.contains("Trip Date"))
        assertTrue(header.contains("Start Time"))
        assertTrue(header.contains("End Time"))
        assertTrue(header.contains("Distance (KM)"))
        assertTrue(header.contains("Travel Duration"))
        assertTrue(header.contains("Waiting Duration"))
        assertTrue(header.contains("Starting Fare (LKR)"))
        assertTrue(header.contains("Distance Fare (LKR)"))
        assertTrue(header.contains("Waiting Fare (LKR)"))
        assertTrue(header.contains("Final Fare (LKR)"))

        val row = lines[1]
        assertTrue(row.startsWith("7,2025-05-14,09:05:00,09:25:00,Day,5.25,00:20:00,00:03:00,100.00,425.00,30.00,50.00,No,605.00"))
    }
}
