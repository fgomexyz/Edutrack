package com.edutrack.domain.usecase

import com.edutrack.domain.model.Coordinates
import com.edutrack.domain.repository.LocationRepository
import javax.inject.Inject

class GetCurrentLocationUseCase @Inject constructor(
    private val locationRepository: LocationRepository
) {
    suspend operator fun invoke(): Result<Coordinates?> {
        return try {
            Result.success(locationRepository.getCurrentLocation())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
