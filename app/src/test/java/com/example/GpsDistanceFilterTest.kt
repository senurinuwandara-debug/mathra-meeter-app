package com.example

import com.example.meter.FilterDecision
import com.example.meter.GeoDistance
import com.example.meter.GpsDistanceFilter
import com.example.meter.GpsSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GpsDistanceFilterTest {

    @Test
    fun calculatesAccurateDistanceAlongRealMovementPath() {
        val filter = GpsDistanceFilter()
        // Colombo Galle Road approximate northbound points (~100m steps every 10s = 36 km/h)
        // 1 deg lat ~= 111,195m -> 0.0009 deg ~= 100.07m
        val baseLat = 6.9271
        val baseLon = 79.8612
        var totalMeters = 0.0

        val startDecision = filter.process(
            GpsSample(baseLat, baseLon, accuracyMeters = 5f, speedMps = 10f, timestampMillis = 1_000L)
        )
        assertTrue(startDecision is FilterDecision.AnchorEstablished)

        for (step in 1..15) {
            val lat = baseLat + (step * 0.0009)
            val decision = filter.process(
                GpsSample(
                    latitude = lat,
                    longitude = baseLon,
                    accuracyMeters = 6f,
                    speedMps = 10f,
                    timestampMillis = 1_000L + step * 10_000L
                )
            )
            assertTrue("Step $step should be accepted", decision is FilterDecision.AcceptedMovement)
            totalMeters += (decision as FilterDecision.AcceptedMovement).addedMeters
        }

        val totalKm = totalMeters / 1000.0
        assertEquals(1.501, totalKm, 0.02)
    }

    @Test
    fun rejectsInaccurateReadingsWithoutAddingDistance() {
        val filter = GpsDistanceFilter(maxAcceptableAccuracyMeters = 25f)
        filter.process(GpsSample(6.9271, 79.8612, 5f, 0f, 1_000L))

        val noisy = filter.process(GpsSample(6.9300, 79.8612, 48f, 8f, 3_000L))
        assertTrue(noisy is FilterDecision.RejectedInaccurate)

        val zeroAcc = filter.process(GpsSample(6.9300, 79.8612, 0f, 8f, 4_000L))
        assertTrue(zeroAcc is FilterDecision.RejectedInaccurate)

        val nanAcc = filter.process(GpsSample(6.9300, 79.8612, Float.NaN, 8f, 5_000L))
        assertTrue(nanAcc is FilterDecision.RejectedInaccurate)
    }

    @Test
    fun ignoresStationaryGpsDriftAroundParkedLocation() {
        val filter = GpsDistanceFilter()
        val baseLat = 6.9271
        val baseLon = 79.8612
        filter.process(GpsSample(baseLat, baseLon, 6f, 0f, 1_000L))

        // Wobble ~1.5m - 2.2m around parked point (0.000015 deg ~= 1.67m)
        val jitterOffsets = listOf(
            0.000015 to 0.0,
            -0.000012 to 0.000014,
            0.000010 to -0.000015,
            -0.000016 to -0.000010,
            0.000014 to 0.000012
        )

        var totalMeters = 0.0
        jitterOffsets.forEachIndexed { idx, (dLat, dLon) ->
            val decision = filter.process(
                GpsSample(
                    latitude = baseLat + dLat,
                    longitude = baseLon + dLon,
                    accuracyMeters = 6f,
                    speedMps = 0.2f,
                    timestampMillis = 2_000L + idx * 1_000L
                )
            )
            assertTrue(
                "Expected drift ignored at step $idx, got $decision",
                decision is FilterDecision.StationaryDriftIgnored
            )
            if (decision is FilterDecision.AcceptedMovement) {
                totalMeters += decision.addedMeters
            }
        }

        assertEquals(0.0, totalMeters, 0.0001)
    }

    @Test
    fun rejectsImpossibleJumpAndPreservesPreviousAnchor() {
        val filter = GpsDistanceFilter()
        val p1 = GpsSample(6.9271, 79.8612, 5f, 8f, 1_000L)
        filter.process(p1)

        // Sudden 5 km teleport in 1 second (18,000 km/h)
        val glitch = GpsSample(6.9721, 79.8612, 8f, 10f, 2_000L)
        val jumpDecision = filter.process(glitch)
        assertTrue(jumpDecision is FilterDecision.RejectedImpossibleJump)

        // Next real reading 16m ahead of p1 after 2 seconds (~28 km/h) should still succeed!
        val p2 = GpsSample(6.92725, 79.8612, 5f, 8f, 3_000L)
        val validDecision = filter.process(p2)
        assertTrue(validDecision is FilterDecision.AcceptedMovement)
        val expectedMeters = GeoDistance.metersBetween(p1.latitude, p1.longitude, p2.latitude, p2.longitude)
        assertEquals(expectedMeters, (validDecision as FilterDecision.AcceptedMovement).addedMeters, 0.1)
    }

    @Test
    fun handlesTemporarySignalLossWithoutFabricatingGapDistance() {
        val filter = GpsDistanceFilter(signalLossGapMillis = 15_000L)
        filter.process(GpsSample(6.9271, 79.8612, 5f, 8f, 1_000L))

        // 25 seconds with no signal; first fix back enters SignalRecovering
        val firstAfterLoss = GpsSample(6.9350, 79.8612, 7f, 9f, 26_000L)
        val d1 = filter.process(firstAfterLoss)
        assertTrue(d1 is FilterDecision.SignalRecovering)

        // Second consistent fix 2 seconds later (~20m forward) resumes verified distance
        val secondAfterLoss = GpsSample(6.93518, 79.8612, 6f, 10f, 28_000L)
        val d2 = filter.process(secondAfterLoss)
        assertTrue(d2 is FilterDecision.AcceptedMovement)
        val added = (d2 as FilterDecision.AcceptedMovement).addedMeters
        assertTrue("Added distance should only reflect post-recovery segment (~20m)", added in 15.0..25.0)
    }

    @Test
    fun rejectsOutOfOrderTimestamps() {
        val filter = GpsDistanceFilter()
        filter.process(GpsSample(6.9271, 79.8612, 5f, 8f, 10_000L))

        val stale = filter.process(GpsSample(6.9275, 79.8612, 5f, 8f, 9_000L))
        assertTrue(stale is FilterDecision.RejectedOutOfOrder)
    }
}
