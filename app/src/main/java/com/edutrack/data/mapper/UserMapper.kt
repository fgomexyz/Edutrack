package com.edutrack.data.mapper

import com.edutrack.data.model.UserDto
import com.edutrack.domain.model.User
import com.edutrack.domain.model.UserRole

object UserMapper {
    fun toDomain(dto: UserDto): User {
        val mappedRole = try {
            UserRole.valueOf(dto.role?.trim()?.uppercase() ?: "")
        } catch (e: Exception) {
            UserRole.STUDENT
        }

        return User(
            id = dto.id ?: "",
            name = dto.name ?: "",
            email = dto.email ?: "",
            role = mappedRole,
            profilePictureUrl = dto.profilePictureUrl
        )
    }

    fun toDto(domain: User): UserDto {
        return UserDto(
            id = domain.id,
            name = domain.name,
            email = domain.email,
            role = domain.role.name,
            profilePictureUrl = domain.profilePictureUrl
        )
    }
}

fun UserDto.toDomain(): User = UserMapper.toDomain(this)
fun User.toDto(): UserDto = UserMapper.toDto(this)
