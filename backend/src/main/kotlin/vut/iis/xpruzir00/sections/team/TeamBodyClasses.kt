package vut.iis.xpruzir00.sections.team

import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import vut.iis.xpruzir00.endpointsConfig.ColumnMaxSize
import vut.iis.xpruzir00.endpointsConfig.ColumnMinSize
import vut.iis.xpruzir00.erroring.NotBlankEdges
import vut.iis.xpruzir00.helpers.ImageMax2MBBase64
import java.util.UUID

data class CreateTeamRequest(
	@field:Size(min = ColumnMinSize.Team.NAME, max = ColumnMaxSize.Team.NAME)
	@field:Pattern(regexp = NotBlankEdges.REGEX, message = NotBlankEdges.MESSAGE)
	val name: String,
	@field:ImageMax2MBBase64
	val logo: String?,
)

data class UpdateNameRequest(
	@field:Size(min = ColumnMinSize.Team.NAME, max = ColumnMaxSize.Team.NAME)
	@field:Pattern(regexp = NotBlankEdges.REGEX, message = NotBlankEdges.MESSAGE)
	val name: String,
)

data class UpdateLogoRequest(
	@field:ImageMax2MBBase64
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
