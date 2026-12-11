package com.edutrack.data.mapper

import com.edutrack.data.model.AttendanceDto
import com.edutrack.data.model.CourseDto
import com.edutrack.data.model.EnrollmentDto
import com.edutrack.data.model.JustificationDto
import com.edutrack.data.model.ProfessorDto
import com.edutrack.data.model.SessionDto
import com.edutrack.data.model.StudentDto
import com.edutrack.data.model.UserDto
import com.edutrack.domain.model.AttendanceStatus
import com.edutrack.domain.model.EnrollmentStatus
import com.edutrack.domain.model.JustificationStatus
import com.edutrack.domain.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Pruebas estructurales (caja blanca) para todos los mappers DTO <-> Dominio,
 * verificando conversión bidireccional y ramas de tolerancia ante nulos o enums desconocidos.
 */
class DataMappersStructuralTest {

    @Test
    fun `AttendanceMapper convierte ida y vuelta y aplica fallback ABSENT ante estado invalido`() {
        val valid = AttendanceDto("a1", "s1", "st1", 123L, " late ").toDomain()
        assertEquals(AttendanceStatus.LATE, valid.status)
        assertEquals("LATE", valid.toDto().status)

        val fallback = AttendanceDto(status = "INVALID_STATUS").toDomain()
        assertEquals(AttendanceStatus.ABSENT, fallback.status)
        assertEquals("", fallback.id)
        assertEquals(0L, fallback.timestamp)
    }

    @Test
    fun `CourseMapper convierte ida y vuelta y asigna defaults seguros`() {
        val domain = CourseDto("c1", "CS-101", "Algoritmos", 4, "p1", "sem1", "Lun 08:00").toDomain()
        assertEquals(domain, domain.toDto().toDomain())

        val empty = CourseDto().toDomain()
        assertEquals("", empty.id)
        assertEquals(0, empty.credits)
    }

    @Test
    fun `EnrollmentMapper convierte ida y vuelta y aplica fallback ACTIVE`() {
        val domain = EnrollmentDto("e1", "st1", "c1", "sem1", 999L, "withdrawn").toDomain()
        assertEquals(EnrollmentStatus.WITHDRAWN, domain.status)
        assertEquals(domain, domain.toDto().toDomain())

        val fallback = EnrollmentDto(status = null).toDomain()
        assertEquals(EnrollmentStatus.ACTIVE, fallback.status)
    }

    @Test
    fun `JustificationMapper convierte ida y vuelta y aplica fallback PENDING`() {
        val domain = JustificationDto("j1", "a1", "st1", "s1", "Salud", 500L, "approved").toDomain()
        assertEquals(JustificationStatus.APPROVED, domain.status)
        assertEquals(domain, domain.toDto().toDomain())

        val fallback = JustificationDto(status = "???").toDomain()
        assertEquals(JustificationStatus.PENDING, fallback.status)
    }

    @Test
    fun `ProfessorMapper y StudentMapper convierten ida y vuelta con tolerancia a nulos`() {
        val prof = ProfessorDto("p1", "u1", "EMP-01").toDomain()
        assertEquals(prof, prof.toDto().toDomain())
        assertEquals("", ProfessorDto().toDomain().employeeCode)

        val stu = StudentDto("st1", "u2", "EST-01").toDomain()
        assertEquals(stu, stu.toDto().toDomain())
        assertEquals("", StudentDto().toDomain().studentCode)
    }

    @Test
    fun `SessionMapper conserva coordenadas GPS opcionales y aplica default de 50m`() {
        val withGps = SessionDto(
            id = "s1",
            courseId = "c1",
            professorId = "p1",
            semesterId = "sem1",
            date = 10L,
            startTime = 10L,
            endTime = 20L,
            durationMinutes = 60,
            qrCode = "QR-1",
            isActive = true,
            latitude = 8.65,
            longitude = -70.25,
            radiusMeters = 75
        ).toDomain()
        assertEquals(withGps, withGps.toDto().toDomain())

        val defaults = SessionDto(radiusMeters = null).toDomain()
        assertNull(defaults.latitude)
        assertEquals(50, defaults.radiusMeters)
    }

    @Test
    fun `UserMapper normaliza roles y aplica fallback STUDENT ante rol desconocido`() {
        val coord = UserDto("u1", "Coord", "c@edutrack.edu", " coordinator ", "https://img").toDomain()
        assertEquals(UserRole.COORDINATOR, coord.role)
        assertEquals(coord, coord.toDto().toDomain())

        val fallback = UserDto(role = "SUPER_HACKER").toDomain()
        assertEquals(UserRole.STUDENT, fallback.role)
    }
}
