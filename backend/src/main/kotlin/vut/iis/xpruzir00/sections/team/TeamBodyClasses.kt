package vut.iis.xpruzir00.sections.team

import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import vut.iis.xpruzir00.endpointsConfig.ColumnMaxSize
import vut.iis.xpruzir00.endpointsConfig.ColumnMinSize
import vut.iis.xpruzir00.erroring.NotBlankEdges
import vut.iis.xpruzir00.sections.teammember.TeamMember
import vut.iis.xpruzir00.sections.teammember.TeamMemberResponse
import vut.iis.xpruzir00.sections.teammember.toResponse
import vut.iis.xpruzir00.sections.tournament.Tournament
import java.time.LocalDateTime
import java.util.UUID

data class UpdateNameRequest(
	@field:Size(min = ColumnMinSize.Team.NAME, max = ColumnMaxSize.Team.NAME)
	@field:Pattern(regexp = NotBlankEdges.REGEX, message = NotBlankEdges.MESSAGE)
	val name: String,
)

data class TeamResponse(
	val id: UUID,
	val name: String,
	val logo: Int,
	val isActive: Boolean,
	val creationDate: LocalDateTime,
	val users: List<TeamMemberResponse>,
	val tournamentId: UUID?,
	val tournamentTitle: String?,
)

fun Team.toResponse(
	members: List<TeamMember>,
	tournament: Tournament?,
) = TeamResponse(
	id = id!!,
	name = name,
	logo = logo,
	isActive = isActive,
	creationDate = creationDate,
	users = members.map { it.toResponse() },
	tournamentId = tournament?.id,
	tournamentTitle = tournament?.title,
)
