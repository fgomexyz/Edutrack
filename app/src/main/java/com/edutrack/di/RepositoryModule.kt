package com.edutrack.di

import com.edutrack.data.repository.AttendanceRepositoryImpl
import com.edutrack.data.repository.AuthRepositoryImpl
import com.edutrack.data.repository.CourseRepositoryImpl
import com.edutrack.data.repository.EnrollmentRepositoryImpl
import com.edutrack.data.repository.JustificationRepositoryImpl
import com.edutrack.data.repository.LocationRepositoryImpl
import com.edutrack.data.repository.ProfessorRepositoryImpl
import com.edutrack.data.repository.SemesterRepositoryImpl
import com.edutrack.data.repository.SessionRepositoryImpl
import com.edutrack.data.repository.UserRepositoryImpl
import com.edutrack.domain.repository.AttendanceRepository
import com.edutrack.domain.repository.AuthRepository
import com.edutrack.domain.repository.CourseRepository
import com.edutrack.domain.repository.EnrollmentRepository
import com.edutrack.domain.repository.JustificationRepository
import com.edutrack.domain.repository.LocationRepository
import com.edutrack.domain.repository.ProfessorRepository
import com.edutrack.domain.repository.SemesterRepository
import com.edutrack.domain.repository.SessionRepository
import com.edutrack.domain.repository.UserRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        impl: AuthRepositoryImpl
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindAttendanceRepository(
        impl: AttendanceRepositoryImpl
    ): AttendanceRepository

    @Binds
    @Singleton
    abstract fun bindCourseRepository(
        impl: CourseRepositoryImpl
    ): CourseRepository

    @Binds
    @Singleton
    abstract fun bindSessionRepository(
        impl: SessionRepositoryImpl
    ): SessionRepository

    @Binds
    @Singleton
    abstract fun bindEnrollmentRepository(
        impl: EnrollmentRepositoryImpl
    ): EnrollmentRepository

    @Binds
    @Singleton
    abstract fun bindJustificationRepository(
        impl: JustificationRepositoryImpl
    ): JustificationRepository

    @Binds
    @Singleton
    abstract fun bindProfessorRepository(
        impl: ProfessorRepositoryImpl
    ): ProfessorRepository

    @Binds
    @Singleton
    abstract fun bindSemesterRepository(
        impl: SemesterRepositoryImpl
    ): SemesterRepository

    @Binds
    @Singleton
    abstract fun bindUserRepository(
        impl: UserRepositoryImpl
    ): UserRepository

    @Binds
    @Singleton
    abstract fun bindLocationRepository(
        impl: LocationRepositoryImpl
    ): LocationRepository
}
