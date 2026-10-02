package vut.iis.xpruzir00.sections.tournament

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import vut.iis.xpruzir00.endpointsConfig.ColumnMaxSize
import vut.iis.xpruzir00.endpointsConfig.ColumnMinSize
import vut.iis.xpruzir00.erroring.NotBlankEdges
import vut.iis.xpruzir00.helpers.Schedulable
import vut.iis.xpruzir00.states.ApprovedState
import vut.iis.xpruzir00.states.EventState
import java.time.LocalDateTime
import java.util.UUID

data class CreateTournamentRequest(
	@field:Size(min = ColumnMinSize.Tournament.TITLE, max = ColumnMaxSize.Tournament.TITLE)
	@field:Pattern(regexp = NotBlankEdges.REGEX, message = NotBlankEdges.MESSAGE)
	val title: String,
	@field:Size(min = ColumnMinSize.Tournament.SPORT, max = ColumnMaxSize.Tournament.SPORT)
	@field:Pattern(regexp = NotBlankEdges.REGEX, message = NotBlankEdges.MESSAGE)
	val sport: String,
	@field:Size(max = ColumnMaxSize.Tournament.DESCRIPTION)
	val description: String?,
	val participantType: ParticipantType,
	@field:Min(ColumnMinSize.Tournament.PEOPLE_IN_TEAM_MIN.toLong())
	@field:Max(ColumnMaxSize.Tournament.PEOPLE_IN_TEAM_MAX.toLong())
	val peopleInTeam: Int?,
	val startDate: LocalDateTime,
	val endDate: LocalDateTime,
	@field:Size(min = ColumnMinSize.Tournament.PRIZE, max = ColumnMaxSize.Tournament.PRIZE)
	@field:Pattern(regexp = NotBlankEdges.REGEX, message = NotBlankEdges.MESSAGE)
	val prize: String,
)

data class UpdateDescriptionRequest(
	@field:Size(max = ColumnMaxSize.Tournament.DESCRIPTION)
	val description: String?,
)

data class UpdatePrizeRequest(
	@field:Size(min = ColumnMinSize.Tournament.PRIZE, max = ColumnMaxSize.Tournament.PRIZE)
	@field:Pattern(regexp = NotBlankEdges.REGEX, message = NotBlankEdges.MESSAGE)
	val prize: String,
)

data class UpdateScheduleRequest(
	val startDate: LocalDateTime,
	val endDate: LocalDateTime,
)

data class TournamentResponse(
	override val id: UUID,
	val title: String,
	val sport: String,
	val description: String?,
	val participantType: ParticipantType,
	val peopleInTeam: Int?,
	override val startDate: LocalDateTime,
	val endDate: LocalDateTime,
	val prize: String,
	val creatorId: UUID,
	val creatorNickname: String,
	val approvedState: ApprovedState,
	override val state: EventState,
) : Schedulable

fun Tournament.toResponse() = TournamentResponse(
	id = id!!,
	title = title,
	sport = sport,
	description = description,
	participantType = participantType,
	peopleInTeam = peopleInTeam,
	startDate = startDate,
	endDate = endDate,
	prize = prize,
	creatorId = creator.id!!,
	creatorNickname = creator.nickname,
	approvedState = approvedState,
	state = state,
)
