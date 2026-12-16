package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val tripDate: String = formatDateKey(System.currentTimeMillis()),
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val distanceMeters: Double,
    val durationSeconds: Long,
    val waitingSeconds: Long,
    val baseFareLkr: Double,
    val distanceFareLkr: Double,
    val waitingFareLkr: Double,
    val additionalChargesLkr: Double = 0.0,
    val minimumFareApplied: Boolean = false,
    val nightSurchargeLkr: Double = 0.0,
    val totalFareLkr: Double,
    val isNightTariff: Boolean,
    val avgSpeedKmh: Double,
    val maxSpeedKmh: Double
) {
    val distanceKm: Double
        get() = distanceMeters / 1000.0

    val activeTravelSeconds: Long
        get() = (durationSeconds - waitingSeconds).coerceAtLeast(0L)

    companion object {
        fun formatDateKey(millis: Long): String {
            if (millis <= 0L) return ""
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
        }
    }
}
