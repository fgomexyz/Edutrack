package com.edutrack.domain.model

data class Course(
    val id: String,
    val code: String,
    val name: String,
    val credits: Int,
    val professorId: String,
    val semesterId: String,
    val schedule: String
)
