package com.example.meter

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

data class GpsSample(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val speedMps: Float?,
    val timestampMillis: Long
)

sealed class FilterDecision {
    data class AnchorEstablished(val sample: GpsSample) : FilterDecision()
    data class AcceptedMovement(
        val sample: GpsSample,
        val addedMeters: Double,
        val speedKmh: Double
    ) : FilterDecision()
    data class StationaryDriftIgnored(
        val sample: GpsSample,
        val currentSpeedKmh: Double
    ) : FilterDecision()
    data class RejectedInaccurate(val accuracyMeters: Float) : FilterDecision()
    data class RejectedOutOfOrder(val timestampMillis: Long) : FilterDecision()
    data class RejectedImpossibleJump(
        val impliedSpeedKmh: Double,
        val distanceMeters: Double
    ) : FilterDecision()
    data class SignalRecovering(val sample: GpsSample) : FilterDecision()
}

object GeoDistance {
    private const val EARTH_RADIUS_METERS = 6_371_008.8

    fun metersBetween(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)

        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(rLat1) * cos(rLat2) * sin(dLon / 2.0) * sin(dLon / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
        return EARTH_RADIUS_METERS * c
    }
}

class GpsDistanceFilter(
    private val maxAcceptableAccuracyMeters: Float = 25.0f,
    private val minDriftDistanceMeters: Double = 3.0,
    private val accuracyDriftMultiplier: Double = 0.45,
    private val maxPlausibleSpeedKmh: Double = 130.0,
    private val signalLossGapMillis: Long = 15_000L
) {
    var lastAcceptedSample: GpsSample? = null
        private set

    private var pendingJumpCandidate: GpsSample? = null
    private var pendingRecoverySample: GpsSample? = null

    fun restoreAnchor(sample: GpsSample?) {
        lastAcceptedSample = sample
        pendingJumpCandidate = null
        pendingRecoverySample = null
    }

    fun reset() {
        lastAcceptedSample = null
        pendingJumpCandidate = null
        pendingRecoverySample = null
    }

    fun clearTransientBuffersOnPause() {
        lastAcceptedSample = null
        pendingJumpCandidate = null
        pendingRecoverySample = null
    }

    fun process(sample: GpsSample): FilterDecision {
        if (!sample.accuracyMeters.isFinite() ||
            sample.accuracyMeters <= 0f ||
            sample.accuracyMeters > maxAcceptableAccuracyMeters
        ) {
            return FilterDecision.RejectedInaccurate(sample.accuracyMeters)
        }

        val anchor = lastAcceptedSample
        if (anchor == null) {
            lastAcceptedSample = sample
            pendingJumpCandidate = null
            pendingRecoverySample = null
            return FilterDecision.AnchorEstablished(sample)
        }

        if (sample.timestampMillis <= anchor.timestampMillis) {
            return FilterDecision.RejectedOutOfOrder(sample.timestampMillis)
        }

        val timeDeltaMillis = sample.timestampMillis - anchor.timestampMillis
        if (timeDeltaMillis > signalLossGapMillis) {
            return handleSignalRecovery(sample)
        }

        val deltaMeters = GeoDistance.metersBetween(
            anchor.latitude,
            anchor.longitude,
            sample.latitude,
            sample.longitude
        )
        val dtSeconds = max(0.2, timeDeltaMillis / 1000.0)
        val impliedSpeedKmh = (deltaMeters / dtSeconds) * 3.6

        if (impliedSpeedKmh > maxPlausibleSpeedKmh || (deltaMeters > 200.0 && dtSeconds < 3.0)) {
            val jumpCandidate = pendingJumpCandidate
            if (jumpCandidate != null && sample.timestampMillis > jumpCandidate.timestampMillis) {
                val candDelta = GeoDistance.metersBetween(
                    jumpCandidate.latitude,
                    jumpCandidate.longitude,
                    sample.latitude,
                    sample.longitude
                )
                val candDt = max(0.2, (sample.timestampMillis - jumpCandidate.timestampMillis) / 1000.0)
                val candSpeedKmh = (candDelta / candDt) * 3.6
                if (candSpeedKmh <= maxPlausibleSpeedKmh && candDt >= 0.5) {
                    // Two consistent fixes at the new location -> real re-anchor after outage
                    lastAcceptedSample = sample
                    pendingJumpCandidate = null
                    return FilterDecision.SignalRecovering(sample)
                }
            }
            pendingJumpCandidate = sample
            return FilterDecision.RejectedImpossibleJump(
                impliedSpeedKmh = impliedSpeedKmh,
                distanceMeters = deltaMeters
            )
        }

        pendingJumpCandidate = null
        pendingRecoverySample = null

        val driftThreshold = max(
            minDriftDistanceMeters,
            sample.accuracyMeters * accuracyDriftMultiplier
        )
        val sensorSpeedKmh = sample.speedMps?.let { (it * 3.6).coerceIn(0.0, maxPlausibleSpeedKmh) }

        if (deltaMeters < driftThreshold) {
            // Stationary drift or sub-threshold wobble: keep anchor fixed so jitter sums to 0
            val reportedSpeed = if (sensorSpeedKmh != null && sensorSpeedKmh >= 3.0) {
                sensorSpeedKmh
            } else {
                0.0
            }
            return FilterDecision.StationaryDriftIgnored(
                sample = sample,
                currentSpeedKmh = reportedSpeed
            )
        }

        val effectiveSpeedKmh = if (sensorSpeedKmh != null) {
            if (sensorSpeedKmh < 1.0 && impliedSpeedKmh < 2.0) 0.0 else max(sensorSpeedKmh, impliedSpeedKmh).coerceAtMost(maxPlausibleSpeedKmh)
        } else {
            impliedSpeedKmh
        }

        lastAcceptedSample = sample
        return FilterDecision.AcceptedMovement(
            sample = sample,
            addedMeters = deltaMeters,
            speedKmh = effectiveSpeedKmh
        )
    }

    private fun handleSignalRecovery(sample: GpsSample): FilterDecision {
        val pending = pendingRecoverySample
        if (pending == null || sample.timestampMillis <= pending.timestampMillis) {
            pendingRecoverySample = sample
            return FilterDecision.SignalRecovering(sample)
        }

        val recoveryDelta = GeoDistance.metersBetween(
            pending.latitude,
            pending.longitude,
            sample.latitude,
            sample.longitude
        )
        val recoveryDt = max(0.2, (sample.timestampMillis - pending.timestampMillis) / 1000.0)
        val recoverySpeedKmh = (recoveryDelta / recoveryDt) * 3.6

        if (recoverySpeedKmh <= maxPlausibleSpeedKmh) {
            lastAcceptedSample = sample
            pendingRecoverySample = null
            pendingJumpCandidate = null

            val driftThreshold = max(
                minDriftDistanceMeters,
                sample.accuracyMeters * accuracyDriftMultiplier
            )
            return if (recoveryDelta >= driftThreshold) {
                FilterDecision.AcceptedMovement(
                    sample = sample,
                    addedMeters = recoveryDelta,
                    speedKmh = recoverySpeedKmh
                )
            } else {
                FilterDecision.SignalRecovering(sample)
            }
        } else {
            pendingRecoverySample = sample
            return FilterDecision.RejectedImpossibleJump(
                impliedSpeedKmh = recoverySpeedKmh,
                distanceMeters = recoveryDelta
            )
        }
    }
}
