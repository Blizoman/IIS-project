package vut.iis.xpruzir00.sections.user

import java.time.LocalDateTime

data class LoginRequest(
	val nickname: String,
	val password: String,
)

data class RegisterRequest(
	val nickname: String,
	val password: String,
	val dateOfBirth: LocalDateTime,
)
