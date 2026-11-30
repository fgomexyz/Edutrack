package com.edutrack.data.model

import com.google.firebase.firestore.PropertyName

/**
 * DTO de persistencia en Cloud Firestore para la colección `semesters`.
 *
 * Todas las propiedades son nulables con valores por defecto para garantizar
 * deserialización tolerante a esquemas históricos o campos opcionales.
 */
data class SemesterDto(
    @get:PropertyName("id") @set:PropertyName("id") var id: String? = null,
    @get:PropertyName("name") @set:PropertyName("name") var name: String? = null,
    @get:PropertyName("startDate") @set:PropertyName("startDate") var startDate: Long? = null,
    @get:PropertyName("endDate") @set:PropertyName("endDate") var endDate: Long? = null,
    @get:PropertyName("recordsCloseDate") @set:PropertyName("recordsCloseDate") var recordsCloseDate: Long? = null,
    @get:PropertyName("status") @set:PropertyName("status") var status: String? = null
)
