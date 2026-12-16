package com.example.meter

enum class WaitingControlMode {
    AUTO_GPS,
    MANUAL_WAITING,
    MANUAL_STOPPED
}

data class WaitingEvaluation(
    val shouldIncrementWaiting: Boolean,
    val isVehicleStationary: Boolean,
    val suppressGpsDistanceDrift: Boolean
)

object WaitingTimeEvaluator {

    fun evaluateTick(
        mode: WaitingControlMode,
        currentSpeedKmh: Double,
        waitingSpeedThresholdKmh: Double,
        millisSinceLastMovement: Long,
        fixIsStale: Boolean
    ): WaitingEvaluation {
        val gpsStationary = fixIsStale ||
            currentSpeedKmh < waitingSpeedThresholdKmh ||
            millisSinceLastMovement >= 3_000L

        return when (mode) {
            WaitingControlMode.AUTO_GPS -> WaitingEvaluation(
                shouldIncrementWaiting = gpsStationary,
                isVehicleStationary = gpsStationary,
                suppressGpsDistanceDrift = gpsStationary
            )

            WaitingControlMode.MANUAL_WAITING -> WaitingEvaluation(
                shouldIncrementWaiting = true,
                isVehicleStationary = true,
                suppressGpsDistanceDrift = true
            )

            WaitingControlMode.MANUAL_STOPPED -> WaitingEvaluation(
                shouldIncrementWaiting = false,
                isVehicleStationary = gpsStationary,
                suppressGpsDistanceDrift = false
            )
        }
    }
}
