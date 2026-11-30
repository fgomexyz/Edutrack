package com.edutrack.data.repository

import com.edutrack.data.datasource.LocationDataSource
import com.edutrack.domain.model.Coordinates
import com.edutrack.domain.repository.LocationRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocationRepositoryImpl @Inject constructor(
    private val locationDataSource: LocationDataSource
) : LocationRepository {
    override suspend fun getCurrentLocation(): Coordinates? {
        return locationDataSource.getCurrentLocation()
    }
}
