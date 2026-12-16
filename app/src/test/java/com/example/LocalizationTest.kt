package com.example

import com.example.data.local.TripEntity
import com.example.data.preferences.AppSettings
import com.example.localization.AppLanguage
import com.example.localization.EnglishStrings
import com.example.localization.SinhalaStrings
import com.example.localization.stringsFor
import com.example.ui.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalizationTest {

    @Test
    fun `default app language is Sinhala and secondary is English`() {
        val defaultSettings = AppSettings()
        assertEquals(AppLanguage.SINHALA, defaultSettings.language)
        assertEquals(listOf(AppLanguage.SINHALA, AppLanguage.ENGLISH), AppLanguage.entries)
        assertEquals(SinhalaStrings, stringsFor(AppLanguage.SINHALA))
        assertEquals(EnglishStrings, stringsFor(AppLanguage.ENGLISH))
    }

    @Test
    fun `sinhala strings contain proper Sinhala Unicode across buttons, settings, dashboard, history, receipts, errors, and GPS notifications`() {
        val si = stringsFor(AppLanguage.SINHALA)
        val en = stringsFor(AppLanguage.ENGLISH)

        fun containsSinhalaUnicode(text: String): Boolean =
            text.any { it in '\u0D80'..'\u0DFF' }

        // Buttons
        assertTrue(containsSinhalaUnicode(si.startTrip))
        assertTrue(containsSinhalaUnicode(si.pause))
        assertTrue(containsSinhalaUnicode(si.resume))
        assertTrue(containsSinhalaUnicode(si.finishTrip))
        assertTrue(containsSinhalaUnicode(si.reset))

        // Dashboard
        assertTrue(containsSinhalaUnicode(si.currentFareLkr))
        assertTrue(containsSinhalaUnicode(si.distanceTravelled))
        assertTrue(containsSinhalaUnicode(si.tripDuration))
        assertTrue(containsSinhalaUnicode(si.waitingTime))

        // Settings
        assertTrue(containsSinhalaUnicode(si.settingsTitle))
        assertTrue(containsSinhalaUnicode(si.dayTariffSection))
        assertTrue(containsSinhalaUnicode(si.nightTariffSection))
        assertTrue(containsSinhalaUnicode(si.languageLabel))

        // Trip History & Receipts
        assertTrue(containsSinhalaUnicode(si.historyTitle))
        assertTrue(containsSinhalaUnicode(si.tripSummaryTitle))
        assertTrue(containsSinhalaUnicode(si.shareReceipt))

        // GPS Notifications & Error messages
        assertTrue(containsSinhalaUnicode(si.notificationChannelName))
        assertTrue(containsSinhalaUnicode(si.notificationRunningTitle))
        assertTrue(containsSinhalaUnicode(si.notificationPausedTitle))
        assertTrue(containsSinhalaUnicode(si.enableGpsTitle))
        assertTrue(containsSinhalaUnicode(si.csvExportFailed))

        // Distinct from English
        assertNotEquals(en.startTrip, si.startTrip)
        assertNotEquals(en.settingsTitle, si.settingsTitle)
        assertNotEquals(en.notificationRunningTitle, si.notificationRunningTitle)
    }

    @Test
    fun `share receipt formats correctly in both Sinhala and English`() {
        val trip = TripEntity(
            id = 42L,
            tripDate = "2025-05-14",
            startTimeMillis = 1747200000000L,
            endTimeMillis = 1747200900000L,
            distanceMeters = 3500.0,
            durationSeconds = 900L,
            waitingSeconds = 120L,
            baseFareLkr = 100.0,
            distanceFareLkr = 225.0,
            waitingFareLkr = 10.0,
            additionalChargesLkr = 0.0,
            totalFareLkr = 335.0,
            isNightTariff = false,
            avgSpeedKmh = 20.0,
            maxSpeedKmh = 38.0
        )

        val siReceipt = Formatters.buildShareReceiptText(trip, SinhalaStrings)
        assertTrue(siReceipt.contains(SinhalaStrings.tripSummaryTitle))
        assertTrue(siReceipt.contains("රු. 335.00"))

        val enReceipt = Formatters.buildShareReceiptText(trip, EnglishStrings)
        assertTrue(enReceipt.contains(EnglishStrings.tripSummaryTitle))
        assertTrue(enReceipt.contains("Rs. 335.00"))
    }
}
