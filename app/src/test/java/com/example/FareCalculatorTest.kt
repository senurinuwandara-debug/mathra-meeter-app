package com.example

import com.example.data.model.FareCalculator
import com.example.data.model.FareRoundingMode
import com.example.data.model.GpsSignalStatus
import com.example.data.model.NightModeOption
import com.example.data.model.TariffConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class FareCalculatorTest {

    private val demoDayTariff = TariffConfig(
        initialDistanceKm = 1.0,
        dayInitialFareLkr = 100.0,
        dayPerKmRateLkr = 90.0,
        dayWaitingRatePerMinLkr = 5.0,
        dayMinimumFareLkr = 150.0,
        nightInitialFareLkr = 120.0,
        nightPerKmRateLkr = 105.0,
        nightWaitingRatePerMinLkr = 6.0,
        nightMinimumFareLkr = 180.0,
        defaultAdditionalChargesLkr = 0.0,
        waitingSpeedThresholdKmh = 3.0,
        nightModeOption = NightModeOption.ALWAYS_OFF,
        roundingMode = FareRoundingMode.EXACT_CENTS
    )

    @Test
    fun idleMeterReturnsZeroFare() {
        val result = FareCalculator.calculate(
            distanceMeters = 2500.0,
            waitingSeconds = 120L,
            tariff = demoDayTariff,
            isStarted = false
        )
        assertEquals(0.0, result.totalFareLkr, 0.001)
    }

    @Test
    fun minimumFareEnforcedWhenCalculatedTotalIsBelowMinimum() {
        // 500m -> initial 100 + distance 0 + wait 0 + extra 0 = 100 < min 150
        val result = FareCalculator.calculate(
            distanceMeters = 500.0,
            waitingSeconds = 0L,
            tariff = demoDayTariff,
            isStarted = true
        )
        assertEquals(100.0, result.initialFareLkr, 0.001)
        assertEquals(0.0, result.distanceFareLkr, 0.001)
        assertTrue(result.minimumFareApplied)
        assertEquals(150.0, result.totalFareLkr, 0.001)
    }

    @Test
    fun calculatesFullFormulaInitialPlusDistancePlusWaitingPlusAdditional() {
        // 3.5 km -> initial 100 + (2.5 * 90 = 225) + (2 min * 5 = 10) + extra 35 = 370
        val result = FareCalculator.calculate(
            distanceMeters = 3500.0,
            waitingSeconds = 120L,
            tariff = demoDayTariff,
            isStarted = true,
            additionalChargesOverrideLkr = 35.0
        )
        assertEquals(100.0, result.initialFareLkr, 0.001)
        assertEquals(225.0, result.distanceFareLkr, 0.001)
        assertEquals(10.0, result.waitingFareLkr, 0.001)
        assertEquals(35.0, result.additionalChargesLkr, 0.001)
        assertFalse(result.minimumFareApplied)
        assertEquals(370.0, result.totalFareLkr, 0.001)
    }

    @Test
    fun switchesBetweenDayAndNightTariffAutomatically() {
        val autoTariff = demoDayTariff.copy(nightModeOption = NightModeOption.AUTO)

        // 2.0 km + 1 min wait at 11 PM (Night tariff: 120 + 105 + 6 + 0 = 231)
        val nightResult = FareCalculator.calculate(
            distanceMeters = 2000.0,
            waitingSeconds = 60L,
            tariff = autoTariff,
            isStarted = true,
            hourOfDay = 23
        )
        assertTrue(nightResult.isNightTariffActive)
        assertEquals(120.0, nightResult.initialFareLkr, 0.001)
        assertEquals(105.0, nightResult.distanceFareLkr, 0.001)
        assertEquals(6.0, nightResult.waitingFareLkr, 0.001)
        assertEquals(231.0, nightResult.totalFareLkr, 0.001)

        // Same trip at 2 PM (Day tariff: 100 + 90 + 5 + 0 = 195)
        val dayResult = FareCalculator.calculate(
            distanceMeters = 2000.0,
            waitingSeconds = 60L,
            tariff = autoTariff,
            isStarted = true,
            hourOfDay = 14
        )
        assertFalse(dayResult.isNightTariffActive)
        assertEquals(100.0, dayResult.initialFareLkr, 0.001)
        assertEquals(90.0, dayResult.distanceFareLkr, 0.001)
        assertEquals(5.0, dayResult.waitingFareLkr, 0.001)
        assertEquals(195.0, dayResult.totalFareLkr, 0.001)
    }

    @Test
    fun roundingModesRoundHalfUpAccurately() {
        val amount = BigDecimal("212.50")
        assertEquals(212.50, FareCalculator.roundCurrency(amount, FareRoundingMode.EXACT_CENTS), 0.001)
        assertEquals(213.0, FareCalculator.roundCurrency(amount, FareRoundingMode.NEAREST_1_LKR), 0.001)
        assertEquals(215.0, FareCalculator.roundCurrency(amount, FareRoundingMode.NEAREST_5_LKR), 0.001)
        assertEquals(210.0, FareCalculator.roundCurrency(amount, FareRoundingMode.NEAREST_10_LKR), 0.001)

        assertEquals(215.0, FareCalculator.roundCurrency(BigDecimal("215.00"), FareRoundingMode.NEAREST_5_LKR), 0.001)
        assertEquals(220.0, FareCalculator.roundCurrency(BigDecimal("215.00"), FareRoundingMode.NEAREST_10_LKR), 0.001)
    }

    @Test
    fun gpsSignalClassificationCoversAllLevels() {
        assertEquals(
            GpsSignalStatus.PERMISSION_REQUIRED,
            FareCalculator.classifyGpsSignal(false, false, true, 5f, 0L)
        )
        assertEquals(
            GpsSignalStatus.PRECISE_LOCATION_REQUIRED,
            FareCalculator.classifyGpsSignal(false, true, true, 5f, 0L)
        )
        assertEquals(
            GpsSignalStatus.GPS_DISABLED,
            FareCalculator.classifyGpsSignal(true, true, false, 5f, 0L)
        )
        assertEquals(
            GpsSignalStatus.STRONG,
            FareCalculator.classifyGpsSignal(true, true, true, 6f, 500L, hadPriorFix = true)
        )
        assertEquals(
            GpsSignalStatus.GOOD,
            FareCalculator.classifyGpsSignal(true, true, true, 16f, 500L, hadPriorFix = true)
        )
        assertEquals(
            GpsSignalStatus.FAIR,
            FareCalculator.classifyGpsSignal(true, true, true, 26f, 500L, hadPriorFix = true)
        )
        assertEquals(
            GpsSignalStatus.WEAK,
            FareCalculator.classifyGpsSignal(true, true, true, 55f, 500L, hadPriorFix = true)
        )
        assertEquals(
            GpsSignalStatus.SEARCHING,
            FareCalculator.classifyGpsSignal(true, true, true, 5f, 20_000L, hadPriorFix = false)
        )
        assertEquals(
            GpsSignalStatus.SIGNAL_LOST,
            FareCalculator.classifyGpsSignal(true, true, true, 5f, 20_000L, hadPriorFix = true)
        )
    }
}
