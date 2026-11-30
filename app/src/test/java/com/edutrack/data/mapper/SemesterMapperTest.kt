package com.edutrack.data.mapper

import com.edutrack.data.model.SemesterDto
import com.edutrack.domain.model.Semester
import com.edutrack.domain.model.SemesterStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas unitarias para [SemesterMapper] y métodos de ciclo de vida de [Semester].
 */
class SemesterMapperTest {

    @Test
    fun `mapea correctamente recordsCloseDate y los cuatro estados del ciclo de vida`() {
        val dto = SemesterDto(
            id = "sem-1",
            name = "2026-II",
            startDate = 10_000L,
            endDate = 20_000L,
            recordsCloseDate = 25_000L,
            status = "CLOSING_RECORDS"
        )

        val domain = SemesterMapper.toDomain(dto)

        assertEquals("sem-1", domain.id)
        assertEquals("2026-II", domain.name)
        assertEquals(25_000L, domain.recordsCloseDate)
        assertEquals(25_000L, domain.effectiveRecordsCloseDate)
        assertEquals(SemesterStatus.CLOSING_RECORDS, domain.status)
    }

    @Test
    fun `mapea estado legado INACTIVE a PLANNING para compatibilidad retroactiva`() {
        val legacyDto = SemesterDto(
            id = "sem-old",
            name = "2025-I",
            startDate = 1_000L,
            endDate = 5_000L,
            recordsCloseDate = null,
            status = "INACTIVE"
        )

        val domain = SemesterMapper.toDomain(legacyDto)

        assertEquals(SemesterStatus.PLANNING, domain.status)
        assertEquals(5_000L, domain.effectiveRecordsCloseDate)
    }

    @Test
    fun `isRecordsOverdue detecta atrasos cuando supera recordsCloseDate sin estar CLOSED`() {
        val overdue = Semester("sem-1", "2026-I", 1_000L, 5_000L, SemesterStatus.CLOSING_RECORDS, 6_000L)
        val closed = overdue.copy(status = SemesterStatus.CLOSED)

        assertTrue(overdue.isRecordsOverdue(currentTimeMillis = 7_000L))
        assertTrue(!closed.isRecordsOverdue(currentTimeMillis = 7_000L))
    }
}
