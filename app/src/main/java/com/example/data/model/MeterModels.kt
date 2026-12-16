package com.example.data.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Calendar
import kotlin.math.max

enum class MeterStatus {
    IDLE,
    RUNNING,
    PAUSED,
    FINISHED
}

enum class GpsSignalStatus {
    PERMISSION_REQUIRED,
    PRECISE_LOCATION_REQUIRED,
    GPS_DISABLED,
    SEARCHING,
    SIGNAL_LOST,
    WEAK,
    FAIR,
    GOOD,
    STRONG
}

enum class NightModeOption(val key: String) {
    AUTO("auto"),
    ALWAYS_ON("on"),
    ALWAYS_OFF("off");

    companion object {
        fun fromKey(key: String): NightModeOption =
            entries.firstOrNull { it.key == key } ?: AUTO
    }
}

enum class FareRoundingMode(val key: String, val stepLkr: Int) {
    EXACT_CENTS("exact", 0),
    NEAREST_1_LKR("nearest_1", 1),
    NEAREST_5_LKR("nearest_5", 5),
    NEAREST_10_LKR("nearest_10", 10);

    companion object {
        fun fromKey(key: String): FareRoundingMode =
            entries.firstOrNull { it.key == key } ?: NEAREST_1_LKR
    }
}

data class PeriodTariffRates(
    val initialFareLkr: Double,
    val perKmRateLkr: Double,
    val waitingRatePerMinLkr: Double,
    val minimumFareLkr: Double
)

/**
 * Editable demo tariff configuration for Mathra Meter.
 * Demo defaults are sample values only and do not represent official rates.
 */
data class TariffConfig(
    val initialDistanceKm: Double = 1.0,
    val dayInitialFareLkr: Double = 100.0,
    val dayPerKmRateLkr: Double = 90.0,
    val dayWaitingRatePerMinLkr: Double = 5.0,
    val dayMinimumFareLkr: Double = 100.0,
    val nightInitialFareLkr: Double = 120.0,
    val nightPerKmRateLkr: Double = 105.0,
    val nightWaitingRatePerMinLkr: Double = 6.0,
    val nightMinimumFareLkr: Double = 120.0,
    val defaultAdditionalChargesLkr: Double = 0.0,
    val waitingSpeedThresholdKmh: Double = 3.0,
    val nightModeOption: NightModeOption = NightModeOption.AUTO,
    val roundingMode: FareRoundingMode = FareRoundingMode.NEAREST_1_LKR
) {
    fun ratesFor(isNight: Boolean): PeriodTariffRates {
        return if (isNight) {
            PeriodTariffRates(
                initialFareLkr = nightInitialFareLkr,
                perKmRateLkr = nightPerKmRateLkr,
                waitingRatePerMinLkr = nightWaitingRatePerMinLkr,
                minimumFareLkr = nightMinimumFareLkr
            )
        } else {
            PeriodTariffRates(
                initialFareLkr = dayInitialFareLkr,
                perKmRateLkr = dayPerKmRateLkr,
                waitingRatePerMinLkr = dayWaitingRatePerMinLkr,
                minimumFareLkr = dayMinimumFareLkr
            )
        }
    }
}

data class FareBreakdown(
    val initialFareLkr: Double = 0.0,
    val distanceFareLkr: Double = 0.0,
    val waitingFareLkr: Double = 0.0,
    val additionalChargesLkr: Double = 0.0,
    val minimumFareLkr: Double = 0.0,
    val minimumFareApplied: Boolean = false,
    val totalFareLkr: Double = 0.0,
    val isNightTariffActive: Boolean = false,
    val activePerKmRateLkr: Double = 0.0,
    val activeWaitingRatePerMinLkr: Double = 0.0
)

data class MeterState(
    val status: MeterStatus = MeterStatus.IDLE,
    val distanceMeters: Double = 0.0,
    val elapsedSeconds: Long = 0L,
    val waitingSeconds: Long = 0L,
    val currentSpeedKmh: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val gpsAccuracyMeters: Float? = null,
    val gpsSignalStatus: GpsSignalStatus = GpsSignalStatus.SEARCHING,
    val isMoving: Boolean = false,
    val waitingControlMode: com.example.meter.WaitingControlMode = com.example.meter.WaitingControlMode.AUTO_GPS,
    val isWaitingTimerRunning: Boolean = false,
    val tripAdditionalChargesLkr: Double = 0.0,
    val fareBreakdown: FareBreakdown = FareBreakdown(),
    val tripStartTimeMillis: Long = 0L,
    val tripEndTimeMillis: Long = 0L,
    val lastCompletedTripId: Long? = null,
    val wasRestoredFromRestart: Boolean = false,
    val rejectedReadingsCount: Int = 0
) {
    val distanceKm: Double
        get() = distanceMeters / 1000.0

    val averageSpeedKmh: Double
        get() = if (elapsedSeconds > 0L) (distanceKm / (elapsedSeconds / 3600.0)) else 0.0
}

object FareCalculator {

    fun isNightTariffActive(
        option: NightModeOption,
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): Boolean {
        return when (option) {
            NightModeOption.ALWAYS_ON -> true
            NightModeOption.ALWAYS_OFF -> false
            NightModeOption.AUTO -> hourOfDay >= 22 || hourOfDay < 5
        }
    }

    fun roundCurrency(amount: BigDecimal, mode: FareRoundingMode): Double {
        val safe = amount.max(BigDecimal.ZERO)
        val rounded = when (mode) {
            FareRoundingMode.EXACT_CENTS -> safe.setScale(2, RoundingMode.HALF_UP)
            FareRoundingMode.NEAREST_1_LKR -> safe.setScale(0, RoundingMode.HALF_UP).setScale(2)
            FareRoundingMode.NEAREST_5_LKR -> {
                val step = BigDecimal(5)
                safe.divide(step, 0, RoundingMode.HALF_UP).multiply(step).setScale(2)
            }
            FareRoundingMode.NEAREST_10_LKR -> {
                val step = BigDecimal(10)
                safe.divide(step, 0, RoundingMode.HALF_UP).multiply(step).setScale(2)
            }
        }
        return rounded.toDouble()
    }

    fun calculate(
        distanceMeters: Double,
        waitingSeconds: Long,
        tariff: TariffConfig,
        isStarted: Boolean,
        additionalChargesOverrideLkr: Double? = null,
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): FareBreakdown {
        val nightActive = isNightTariffActive(tariff.nightModeOption, hourOfDay)
        val rates = tariff.ratesFor(nightActive)

        if (!isStarted) {
            return FareBreakdown(
                initialFareLkr = 0.0,
                distanceFareLkr = 0.0,
                waitingFareLkr = 0.0,
                additionalChargesLkr = 0.0,
                minimumFareLkr = rates.minimumFareLkr,
                minimumFareApplied = false,
                totalFareLkr = 0.0,
                isNightTariffActive = nightActive,
                activePerKmRateLkr = rates.perKmRateLkr,
                activeWaitingRatePerMinLkr = rates.waitingRatePerMinLkr
            )
        }

        val distanceKm = BigDecimal.valueOf(max(0.0, distanceMeters))
            .divide(BigDecimal.valueOf(1000.0), 6, RoundingMode.HALF_UP)
        val initialDist = BigDecimal.valueOf(max(0.0, tariff.initialDistanceKm))
        val extraKm = distanceKm.subtract(initialDist).max(BigDecimal.ZERO)

        val initialFareBd = BigDecimal.valueOf(max(0.0, rates.initialFareLkr))
            .setScale(2, RoundingMode.HALF_UP)
        val distanceFareBd = extraKm
            .multiply(BigDecimal.valueOf(max(0.0, rates.perKmRateLkr)))
            .setScale(2, RoundingMode.HALF_UP)
        val waitingMinutes = BigDecimal.valueOf(max(0L, waitingSeconds))
            .divide(BigDecimal.valueOf(60.0), 6, RoundingMode.HALF_UP)
        val waitingFareBd = waitingMinutes
            .multiply(BigDecimal.valueOf(max(0.0, rates.waitingRatePerMinLkr)))
            .setScale(2, RoundingMode.HALF_UP)

        val extraChargeVal = additionalChargesOverrideLkr ?: tariff.defaultAdditionalChargesLkr
        val additionalChargesBd = BigDecimal.valueOf(max(0.0, extraChargeVal))
            .setScale(2, RoundingMode.HALF_UP)

        // Total Fare = Initial Fare + Distance Fare + Waiting Fare + Additional Charges
        val rawTotalBd = initialFareBd
            .add(distanceFareBd)
            .add(waitingFareBd)
            .add(additionalChargesBd)

        val minimumFareBd = BigDecimal.valueOf(max(0.0, rates.minimumFareLkr))
            .setScale(2, RoundingMode.HALF_UP)

        val minApplied = rawTotalBd < minimumFareBd
        val effectiveTotalBd = if (minApplied) minimumFareBd else rawTotalBd
        val roundedTotal = roundCurrency(effectiveTotalBd, tariff.roundingMode)

        return FareBreakdown(
            initialFareLkr = initialFareBd.toDouble(),
            distanceFareLkr = distanceFareBd.toDouble(),
            waitingFareLkr = waitingFareBd.toDouble(),
            additionalChargesLkr = additionalChargesBd.toDouble(),
            minimumFareLkr = minimumFareBd.toDouble(),
            minimumFareApplied = minApplied,
            totalFareLkr = roundedTotal,
            isNightTariffActive = nightActive,
            activePerKmRateLkr = rates.perKmRateLkr,
            activeWaitingRatePerMinLkr = rates.waitingRatePerMinLkr
        )
    }

    fun classifyGpsSignal(
        hasPrecisePermission: Boolean,
        hasCoarsePermission: Boolean,
        isLocationEnabled: Boolean,
        accuracyMeters: Float?,
        lastFixAgeMillis: Long,
        hadPriorFix: Boolean = false
    ): GpsSignalStatus {
        if (!hasPrecisePermission && !hasCoarsePermission) return GpsSignalStatus.PERMISSION_REQUIRED
        if (!hasPrecisePermission && hasCoarsePermission) return GpsSignalStatus.PRECISE_LOCATION_REQUIRED
        if (!isLocationEnabled) return GpsSignalStatus.GPS_DISABLED
        if (accuracyMeters == null) return GpsSignalStatus.SEARCHING
        if (lastFixAgeMillis > 10_000L) {
            return if (hadPriorFix) GpsSignalStatus.SIGNAL_LOST else GpsSignalStatus.SEARCHING
        }
        return when {
            accuracyMeters <= 10f -> GpsSignalStatus.STRONG
            accuracyMeters <= 20f -> GpsSignalStatus.GOOD
            accuracyMeters <= 30f -> GpsSignalStatus.FAIR
            else -> GpsSignalStatus.WEAK
        }
    }
}
