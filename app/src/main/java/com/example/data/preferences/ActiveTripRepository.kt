package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.MeterStatus
import com.example.meter.GpsSample
import kotlinx.coroutines.flow.first

private val Context.activeTripDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mathra_active_trip"
)

data class ActiveTripCheckpoint(
    val status: MeterStatus,
    val tripStartTimeMillis: Long,
    val distanceMeters: Double,
    val elapsedSeconds: Long,
    val waitingSeconds: Long,
    val waitingControlMode: com.example.meter.WaitingControlMode = com.example.meter.WaitingControlMode.AUTO_GPS,
    val additionalChargesLkr: Double,
    val maxSpeedKmh: Double,
    val lastSavedWallClockMillis: Long,
    val lastSample: GpsSample?
)

class ActiveTripRepository(private val context: Context) {

    private object Keys {
        val IS_ACTIVE = booleanPreferencesKey("is_active")
        val STATUS = stringPreferencesKey("status")
        val TRIP_START_TIME = longPreferencesKey("trip_start_time")
        val DISTANCE_METERS = doublePreferencesKey("distance_meters")
        val ELAPSED_SECONDS = longPreferencesKey("elapsed_seconds")
        val WAITING_SECONDS = longPreferencesKey("waiting_seconds")
        val WAITING_CONTROL_MODE = stringPreferencesKey("waiting_control_mode")
        val ADDITIONAL_CHARGES_LKR = doublePreferencesKey("additional_charges_lkr")
        val MAX_SPEED_KMH = doublePreferencesKey("max_speed_kmh")
        val LAST_SAVED_WALL_CLOCK = longPreferencesKey("last_saved_wall_clock")
        val HAS_LAST_SAMPLE = booleanPreferencesKey("has_last_sample")
        val LAST_LAT = doublePreferencesKey("last_lat")
        val LAST_LON = doublePreferencesKey("last_lon")
        val LAST_ACCURACY = floatPreferencesKey("last_accuracy")
        val LAST_LOCATION_TIME = longPreferencesKey("last_location_time")
    }

    suspend fun saveCheckpoint(checkpoint: ActiveTripCheckpoint) {
        context.activeTripDataStore.edit { prefs ->
            prefs[Keys.IS_ACTIVE] = true
            prefs[Keys.STATUS] = checkpoint.status.name
            prefs[Keys.TRIP_START_TIME] = checkpoint.tripStartTimeMillis
            prefs[Keys.DISTANCE_METERS] = checkpoint.distanceMeters
            prefs[Keys.ELAPSED_SECONDS] = checkpoint.elapsedSeconds
            prefs[Keys.WAITING_SECONDS] = checkpoint.waitingSeconds
            prefs[Keys.WAITING_CONTROL_MODE] = checkpoint.waitingControlMode.name
            prefs[Keys.ADDITIONAL_CHARGES_LKR] = checkpoint.additionalChargesLkr
            prefs[Keys.MAX_SPEED_KMH] = checkpoint.maxSpeedKmh
            prefs[Keys.LAST_SAVED_WALL_CLOCK] = checkpoint.lastSavedWallClockMillis

            val sample = checkpoint.lastSample
            if (sample != null) {
                prefs[Keys.HAS_LAST_SAMPLE] = true
                prefs[Keys.LAST_LAT] = sample.latitude
                prefs[Keys.LAST_LON] = sample.longitude
                prefs[Keys.LAST_ACCURACY] = sample.accuracyMeters
                prefs[Keys.LAST_LOCATION_TIME] = sample.timestampMillis
            } else {
                prefs[Keys.HAS_LAST_SAMPLE] = false
            }
        }
    }

    suspend fun loadCheckpoint(): ActiveTripCheckpoint? {
        val prefs = context.activeTripDataStore.data.first()
        val isActive = prefs[Keys.IS_ACTIVE] ?: false
        if (!isActive) return null

        val statusName = prefs[Keys.STATUS] ?: return null
        val status = runCatching { MeterStatus.valueOf(statusName) }.getOrNull() ?: return null
        if (status != MeterStatus.RUNNING && status != MeterStatus.PAUSED) return null

        val hasSample = prefs[Keys.HAS_LAST_SAMPLE] ?: false
        val sample = if (hasSample) {
            val lat = prefs[Keys.LAST_LAT]
            val lon = prefs[Keys.LAST_LON]
            val acc = prefs[Keys.LAST_ACCURACY]
            val locTime = prefs[Keys.LAST_LOCATION_TIME]
            if (lat != null && lon != null && acc != null && locTime != null) {
                GpsSample(
                    latitude = lat,
                    longitude = lon,
                    accuracyMeters = acc,
                    speedMps = null,
                    timestampMillis = locTime
                )
            } else {
                null
            }
        } else {
            null
        }

        val waitingModeName = prefs[Keys.WAITING_CONTROL_MODE]
        val waitingMode = waitingModeName?.let {
            runCatching { com.example.meter.WaitingControlMode.valueOf(it) }.getOrNull()
        } ?: com.example.meter.WaitingControlMode.AUTO_GPS

        return ActiveTripCheckpoint(
            status = status,
            tripStartTimeMillis = prefs[Keys.TRIP_START_TIME] ?: 0L,
            distanceMeters = prefs[Keys.DISTANCE_METERS] ?: 0.0,
            elapsedSeconds = prefs[Keys.ELAPSED_SECONDS] ?: 0L,
            waitingSeconds = prefs[Keys.WAITING_SECONDS] ?: 0L,
            waitingControlMode = waitingMode,
            additionalChargesLkr = prefs[Keys.ADDITIONAL_CHARGES_LKR] ?: 0.0,
            maxSpeedKmh = prefs[Keys.MAX_SPEED_KMH] ?: 0.0,
            lastSavedWallClockMillis = prefs[Keys.LAST_SAVED_WALL_CLOCK] ?: System.currentTimeMillis(),
            lastSample = sample
        )
    }

    suspend fun clearCheckpoint() {
        context.activeTripDataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
