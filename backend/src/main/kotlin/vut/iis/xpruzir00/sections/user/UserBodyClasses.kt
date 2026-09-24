package vut.iis.xpruzir00.sections.user

import java.time.LocalDateTime
import java.util.UUID

data class LoginRequest(
	val nickname: String,
	val password: String,
)

data class RegisterUserRequest(
	val nickname: String,
	val password: String,
	val dateOfBirth: LocalDateTime,
)

data class UpdateNicknameRequest(
	val nickname: String,
)

data class UpdatePasswordRequest(
	val oldPassword: String,
	val password: String,
)

data class UserResponse(
	val id: UUID,
	val nickname: String,
	val dateOfBirth: LocalDateTime,
	val isAdmin: Boolean,
	val isActive: Boolean,
	val regDate: LocalDateTime,
)

fun User.toResponse() = UserResponse(
	id = id!!,
	nickname = nickname,
	dateOfBirth = dateOfBirth,
	isAdmin = isAdmin,
	isActive = isActive,
	regDate = regDate,
)
