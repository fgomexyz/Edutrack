package com.edutrack.domain.repository

import com.edutrack.domain.model.Coordinates

interface LocationRepository {
    /**
     * Devuelve la ubicación actual o null si no hay permiso, el GPS está apagado
     * o el proveedor no pudo resolver una posición.
     */
    suspend fun getCurrentLocation(): Coordinates?
}
