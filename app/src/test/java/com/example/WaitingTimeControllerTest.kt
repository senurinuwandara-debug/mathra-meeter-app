package com.example

import com.example.meter.WaitingControlMode
import com.example.meter.WaitingTimeEvaluator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaitingTimeControllerTest {

    @Test
    fun autoModeDetectsStationaryVehicleAndStartsWaiting() {
        val eval = WaitingTimeEvaluator.evaluateTick(
            mode = WaitingControlMode.AUTO_GPS,
            currentSpeedKmh = 1.2,
            waitingSpeedThresholdKmh = 3.0,
            millisSinceLastMovement = 1_000L,
            fixIsStale = false
        )
        assertTrue(eval.shouldIncrementWaiting)
        assertTrue(eval.isVehicleStationary)
        assertTrue(eval.suppressGpsDistanceDrift)
    }

    @Test
    fun autoModeStopsWaitingWhenVehicleIsMovingAboveThreshold() {
        val eval = WaitingTimeEvaluator.evaluateTick(
            mode = WaitingControlMode.AUTO_GPS,
            currentSpeedKmh = 18.5,
            waitingSpeedThresholdKmh = 3.0,
            millisSinceLastMovement = 500L,
            fixIsStale = false
        )
        assertFalse(eval.shouldIncrementWaiting)
        assertFalse(eval.isVehicleStationary)
        assertFalse(eval.suppressGpsDistanceDrift)
    }

    @Test
    fun autoModeTreatsStaleMovementAsStationary() {
        val eval = WaitingTimeEvaluator.evaluateTick(
            mode = WaitingControlMode.AUTO_GPS,
            currentSpeedKmh = 8.0,
            waitingSpeedThresholdKmh = 3.0,
            millisSinceLastMovement = 4_000L,
            fixIsStale = false
        )
        assertTrue(eval.shouldIncrementWaiting)
        assertTrue(eval.isVehicleStationary)
    }

    @Test
    fun manualWaitingForcesTimerAndSuppressesDriftRegardlessOfSpeed() {
        val eval = WaitingTimeEvaluator.evaluateTick(
            mode = WaitingControlMode.MANUAL_WAITING,
            currentSpeedKmh = 12.0,
            waitingSpeedThresholdKmh = 3.0,
            millisSinceLastMovement = 200L,
            fixIsStale = false
        )
        assertTrue(eval.shouldIncrementWaiting)
        assertTrue(eval.isVehicleStationary)
        assertTrue(eval.suppressGpsDistanceDrift)
    }

    @Test
    fun manualStoppedHaltsWaitingTimerEvenWhenStationary() {
        val eval = WaitingTimeEvaluator.evaluateTick(
            mode = WaitingControlMode.MANUAL_STOPPED,
            currentSpeedKmh = 0.0,
            waitingSpeedThresholdKmh = 3.0,
            millisSinceLastMovement = 10_000L,
            fixIsStale = true
        )
        assertFalse(eval.shouldIncrementWaiting)
        assertTrue(eval.isVehicleStationary)
    }
}
