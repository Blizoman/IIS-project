package vut.iis.xpruzir00.sections.team

import java.util.UUID

data class CreateTeamRequest(
	val name: String,
	val logo: String?,
)

data class UpdateNameRequest(
	val name: String,
)

data class UpdateLogoRequest(
	val logo: String?,
)

data class TeamResponse(
	val id: UUID,
	val name: String,
	val logo: String?,
	val isActive: Boolean,
)

fun Team.toResponse() = TeamResponse(
	id = id!!,
	name = name,
	logo = logo,
	isActive = isActive,
)
