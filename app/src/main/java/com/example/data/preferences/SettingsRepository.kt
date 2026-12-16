package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.FareRoundingMode
import com.example.data.model.NightModeOption
import com.example.data.model.TariffConfig
import com.example.localization.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mathra_settings")

data class AppSettings(
    val tariff: TariffConfig = TariffConfig(),
    val language: AppLanguage = AppLanguage.SINHALA,
    val soundAlertsEnabled: Boolean = true,
    val keepScreenOn: Boolean = true
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val INITIAL_DISTANCE_KM = doublePreferencesKey("initial_distance_km")
        val DAY_INITIAL_FARE_LKR = doublePreferencesKey("day_initial_fare_lkr")
        val DAY_PER_KM_RATE_LKR = doublePreferencesKey("day_per_km_rate_lkr")
        val DAY_WAITING_RATE_PER_MIN_LKR = doublePreferencesKey("day_waiting_rate_per_min_lkr")
        val DAY_MINIMUM_FARE_LKR = doublePreferencesKey("day_minimum_fare_lkr")

        val NIGHT_INITIAL_FARE_LKR = doublePreferencesKey("night_initial_fare_lkr")
        val NIGHT_PER_KM_RATE_LKR = doublePreferencesKey("night_per_km_rate_lkr")
        val NIGHT_WAITING_RATE_PER_MIN_LKR = doublePreferencesKey("night_waiting_rate_per_min_lkr")
        val NIGHT_MINIMUM_FARE_LKR = doublePreferencesKey("night_minimum_fare_lkr")

        val DEFAULT_ADDITIONAL_CHARGES_LKR = doublePreferencesKey("default_additional_charges_lkr")
        val WAITING_SPEED_THRESHOLD_KMH = doublePreferencesKey("waiting_speed_threshold_kmh")
        val NIGHT_MODE_OPTION = stringPreferencesKey("night_mode_option")
        val ROUNDING_MODE = stringPreferencesKey("rounding_mode")

        val LANGUAGE = stringPreferencesKey("language")
        val SOUND_ALERTS_ENABLED = booleanPreferencesKey("sound_alerts_enabled")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val tariff = TariffConfig(
            initialDistanceKm = prefs[Keys.INITIAL_DISTANCE_KM] ?: 1.0,
            dayInitialFareLkr = prefs[Keys.DAY_INITIAL_FARE_LKR] ?: 100.0,
            dayPerKmRateLkr = prefs[Keys.DAY_PER_KM_RATE_LKR] ?: 90.0,
            dayWaitingRatePerMinLkr = prefs[Keys.DAY_WAITING_RATE_PER_MIN_LKR] ?: 5.0,
            dayMinimumFareLkr = prefs[Keys.DAY_MINIMUM_FARE_LKR] ?: 100.0,
            nightInitialFareLkr = prefs[Keys.NIGHT_INITIAL_FARE_LKR] ?: 120.0,
            nightPerKmRateLkr = prefs[Keys.NIGHT_PER_KM_RATE_LKR] ?: 105.0,
            nightWaitingRatePerMinLkr = prefs[Keys.NIGHT_WAITING_RATE_PER_MIN_LKR] ?: 6.0,
            nightMinimumFareLkr = prefs[Keys.NIGHT_MINIMUM_FARE_LKR] ?: 120.0,
            defaultAdditionalChargesLkr = prefs[Keys.DEFAULT_ADDITIONAL_CHARGES_LKR] ?: 0.0,
            waitingSpeedThresholdKmh = prefs[Keys.WAITING_SPEED_THRESHOLD_KMH] ?: 3.0,
            nightModeOption = NightModeOption.fromKey(
                prefs[Keys.NIGHT_MODE_OPTION] ?: NightModeOption.AUTO.key
            ),
            roundingMode = FareRoundingMode.fromKey(
                prefs[Keys.ROUNDING_MODE] ?: FareRoundingMode.NEAREST_1_LKR.key
            )
        )
        val langCode = prefs[Keys.LANGUAGE] ?: AppLanguage.SINHALA.code
        val language = if (langCode == AppLanguage.ENGLISH.code) AppLanguage.ENGLISH else AppLanguage.SINHALA
        AppSettings(
            tariff = tariff,
            language = language,
            soundAlertsEnabled = prefs[Keys.SOUND_ALERTS_ENABLED] ?: true,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true
        )
    }

    suspend fun updateTariff(tariff: TariffConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.INITIAL_DISTANCE_KM] = tariff.initialDistanceKm.coerceIn(0.0, 10.0)
            prefs[Keys.DAY_INITIAL_FARE_LKR] = tariff.dayInitialFareLkr.coerceAtLeast(0.0)
            prefs[Keys.DAY_PER_KM_RATE_LKR] = tariff.dayPerKmRateLkr.coerceAtLeast(0.0)
            prefs[Keys.DAY_WAITING_RATE_PER_MIN_LKR] = tariff.dayWaitingRatePerMinLkr.coerceAtLeast(0.0)
            prefs[Keys.DAY_MINIMUM_FARE_LKR] = tariff.dayMinimumFareLkr.coerceAtLeast(0.0)

            prefs[Keys.NIGHT_INITIAL_FARE_LKR] = tariff.nightInitialFareLkr.coerceAtLeast(0.0)
            prefs[Keys.NIGHT_PER_KM_RATE_LKR] = tariff.nightPerKmRateLkr.coerceAtLeast(0.0)
            prefs[Keys.NIGHT_WAITING_RATE_PER_MIN_LKR] = tariff.nightWaitingRatePerMinLkr.coerceAtLeast(0.0)
            prefs[Keys.NIGHT_MINIMUM_FARE_LKR] = tariff.nightMinimumFareLkr.coerceAtLeast(0.0)

            prefs[Keys.DEFAULT_ADDITIONAL_CHARGES_LKR] = tariff.defaultAdditionalChargesLkr.coerceAtLeast(0.0)
            prefs[Keys.WAITING_SPEED_THRESHOLD_KMH] = tariff.waitingSpeedThresholdKmh.coerceIn(0.5, 15.0)
            prefs[Keys.NIGHT_MODE_OPTION] = tariff.nightModeOption.key
            prefs[Keys.ROUNDING_MODE] = tariff.roundingMode.key
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun setSoundAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SOUND_ALERTS_ENABLED] = enabled
        }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEEP_SCREEN_ON] = enabled
        }
    }

    suspend fun resetDemoTariffs() {
        updateTariff(TariffConfig())
    }
}
