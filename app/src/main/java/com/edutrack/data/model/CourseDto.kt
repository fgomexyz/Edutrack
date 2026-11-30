package com.edutrack.data.model

import com.google.firebase.firestore.PropertyName

data class CourseDto(
    @get:PropertyName("id") @set:PropertyName("id") var id: String? = null,
    @get:PropertyName("code") @set:PropertyName("code") var code: String? = null,
    @get:PropertyName("name") @set:PropertyName("name") var name: String? = null,
    @get:PropertyName("credits") @set:PropertyName("credits") var credits: Int? = null,
    @get:PropertyName("professorId") @set:PropertyName("professorId") var professorId: String? = null,
    @get:PropertyName("semesterId") @set:PropertyName("semesterId") var semesterId: String? = null,
    @get:PropertyName("schedule") @set:PropertyName("schedule") var schedule: String? = null
)
