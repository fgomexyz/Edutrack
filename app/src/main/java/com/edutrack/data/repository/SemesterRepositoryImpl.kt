package com.edutrack.data.repository

import com.edutrack.data.datasource.SemesterDataSource
import com.edutrack.data.mapper.toDomain
import com.edutrack.data.mapper.toDto
import com.edutrack.domain.model.Semester
import com.edutrack.domain.repository.SemesterRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SemesterRepositoryImpl @Inject constructor(
    private val semesterDataSource: SemesterDataSource
) : SemesterRepository {

    override fun getSemesters(): Flow<List<Semester>> {
        return semesterDataSource.getSemesters().map { dtoList ->
            dtoList.map { it.toDomain() }
        }
    }

    override suspend fun getSemesterById(semesterId: String): Semester? {
        return try {
            semesterDataSource.getSemesterById(semesterId)?.toDomain()
        } catch (e: Exception) {
            null
        }
    }

    override suspend fun getCurrentSemester(): Semester? {
        return try {
            semesterDataSource.getCurrentSemester()?.toDomain()
        } catch (e: Exception) {
            null
        }
    }

    override suspend fun createSemester(semester: Semester) {
        semesterDataSource.createSemester(semester.toDto())
    }

    override suspend fun updateSemester(semester: Semester) {
        semesterDataSource.updateSemester(semester.toDto())
    }

    override suspend fun deleteSemester(semesterId: String) {
        semesterDataSource.deleteSemester(semesterId)
    }

    override suspend fun createSemesters(semesters: List<Semester>) {
        semesterDataSource.createSemesters(semesters.map { it.toDto() })
    }

    override suspend fun deleteSemesters(semesterIds: List<String>) {
        semesterDataSource.deleteSemesters(semesterIds)
    }
}
