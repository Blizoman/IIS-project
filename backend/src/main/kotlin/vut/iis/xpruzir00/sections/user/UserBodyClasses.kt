package vut.iis.xpruzir00.sections.user

import jakarta.validation.constraints.Past
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import vut.iis.xpruzir00.endpointsConfig.ColumnMaxSize
import vut.iis.xpruzir00.endpointsConfig.ColumnMinSize
import vut.iis.xpruzir00.erroring.NoSpaces
import vut.iis.xpruzir00.erroring.NotBlankEdges
import java.time.LocalDateTime
import java.util.UUID

data class LoginRequest(
	val nickname: String,
	val password: String,
)

data class RegisterUserRequest(
	@field:Size(min = ColumnMinSize.User.NICKNAME, max = ColumnMaxSize.User.NICKNAME)
	@field:Pattern(regexp = NotBlankEdges.REGEX, message = NotBlankEdges.MESSAGE)
	val nickname: String,

	@field:Size(min = ColumnMinSize.User.PASSWORD, max = ColumnMaxSize.User.PASSWORD)
	@field:Pattern(regexp = NoSpaces.REGEX, message = NoSpaces.MESSAGE)
	val password: String,
	
	@field:Past
	val dateOfBirth: LocalDateTime,
)

data class UpdateNicknameRequest(
	@field:Size(min = ColumnMinSize.User.NICKNAME, max = ColumnMaxSize.User.NICKNAME)
	@field:Pattern(regexp = NotBlankEdges.REGEX, message = NotBlankEdges.MESSAGE)
	val nickname: String,
	
	@field:Size(min = ColumnMinSize.User.PASSWORD, max = ColumnMaxSize.User.PASSWORD)
	@field:Pattern(regexp = NoSpaces.REGEX, message = NoSpaces.MESSAGE)
	val password: String,
)

data class UpdatePasswordRequest(
	@field:Size(min = ColumnMinSize.User.PASSWORD, max = ColumnMaxSize.User.PASSWORD)
	@field:Pattern(regexp = NoSpaces.REGEX, message = NoSpaces.MESSAGE)
	val oldPassword: String,
	
	@field:Size(min = ColumnMinSize.User.PASSWORD, max = ColumnMaxSize.User.PASSWORD)
	@field:Pattern(regexp = NoSpaces.REGEX, message = NoSpaces.MESSAGE)
	val password: String,
)

data class UserResponse(
	val id: UUID,
	val nickname: String,
	val dateOfBirth: LocalDateTime,
	val isAdmin: Boolean,
	val isActive: Boolean,
	val regDate: LocalDateTime,
	val totalGoalsScored: Int,
	val tournamentsAttended: Int,
	val winRate: Int?,
)

fun User.toResponse(
	totalGoalsScored: Int,
	tournamentsAttended: Int,
	winRate: Int?,
) = UserResponse(
	id = id!!,
	nickname = nickname,
	dateOfBirth = dateOfBirth,
	isAdmin = isAdmin,
	isActive = isActive,
	regDate = regDate,
	totalGoalsScored = totalGoalsScored,
	tournamentsAttended = tournamentsAttended,
	winRate = winRate,
)
