package com.example.data.repository

import com.example.data.local.TripDao
import com.example.data.local.TripEntity
import kotlinx.coroutines.flow.Flow

class TripRepository(private val tripDao: TripDao) {

    val allTrips: Flow<List<TripEntity>> = tripDao.getAllTrips()

    suspend fun getTripById(id: Long): TripEntity? = tripDao.getTripById(id)

    suspend fun saveTrip(trip: TripEntity): Long = tripDao.insertTrip(trip)

    suspend fun deleteTrip(id: Long) = tripDao.deleteTripById(id)

    suspend fun clearAll() = tripDao.clearAllTrips()
}
