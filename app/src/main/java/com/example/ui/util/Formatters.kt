package com.example.ui.util

import com.example.data.local.TripEntity
import com.example.localization.AppStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {

    fun formatLkr(amount: Double): String =
        String.format(Locale.US, "%.2f", amount)

    fun formatKm(km: Double): String =
        String.format(Locale.US, "%.2f", km)

    fun formatSpeed(kmh: Double): String =
        String.format(Locale.US, "%.1f", kmh)

    fun formatAccuracy(meters: Float?): String {
        return if (meters == null) "--" else String.format(Locale.US, "±%.0f m", meters)
    }

    fun formatDurationHms(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        val seconds = safe % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun formatDurationMs(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        val seconds = safe % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatDateTime(millis: Long): String {
        if (millis <= 0L) return "--"
        val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        return fmt.format(Date(millis))
    }

    fun formatDateOnly(millis: Long): String {
        if (millis <= 0L) return "--"
        val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return fmt.format(Date(millis))
    }

    fun formatTimeOnly(millis: Long): String {
        if (millis <= 0L) return "--"
        val fmt = SimpleDateFormat("hh:mm:ss a", Locale.getDefault())
        return fmt.format(Date(millis))
    }

    fun buildShareReceiptText(trip: TripEntity, strings: AppStrings): String {
        val dateText = trip.tripDate.ifEmpty { formatDateOnly(trip.startTimeMillis) }
        val tariffText = if (trip.isNightTariff) strings.nightTariff else strings.dayTariff
        return buildString {
            appendLine("===============================")
            appendLine("       ${strings.brandTitle}")
            appendLine("   ${strings.tripSummaryTitle}")
            appendLine("===============================")
            if (trip.id > 0L) {
                appendLine("${strings.tripNumberLabel}: #${trip.id} ($tariffText)")
            }
            appendLine("${strings.tripDateLabel}: $dateText")
            appendLine("${strings.startTimeLabel}: ${formatTimeOnly(trip.startTimeMillis)}")
            appendLine("${strings.endTimeLabel}: ${formatTimeOnly(trip.endTimeMillis)}")
            appendLine("-------------------------------")
            appendLine("${strings.distanceTravelled}: ${formatKm(trip.distanceKm)} ${strings.kmUnit}")
            appendLine("${strings.tripDuration}: ${formatDurationHms(trip.durationSeconds)}")
            appendLine("${strings.waitingTime}: ${formatDurationMs(trip.waitingSeconds)}")
            appendLine("-------------------------------")
            appendLine("${strings.initialFareLabel}: ${strings.currencyPrefix} ${formatLkr(trip.baseFareLkr)}")
            appendLine("${strings.distanceFareLabel}: ${strings.currencyPrefix} ${formatLkr(trip.distanceFareLkr)}")
            appendLine("${strings.waitingFareLabel}: ${strings.currencyPrefix} ${formatLkr(trip.waitingFareLkr)}")
            appendLine("${strings.additionalChargesLabel}: ${strings.currencyPrefix} ${formatLkr(trip.additionalChargesLkr)}")
            if (trip.minimumFareApplied) {
                appendLine("(${strings.minimumFareAppliedBadge})")
            }
            appendLine("-------------------------------")
            appendLine("${strings.totalFareLabel}: ${strings.currencyPrefix} ${formatLkr(trip.totalFareLkr)}")
            appendLine("===============================")
        }
    }
}
