package vut.iis.xpruzir00.sections.tournament

import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import vut.iis.xpruzir00.config.ApprovedState
import vut.iis.xpruzir00.config.ColumnMaxSize
import vut.iis.xpruzir00.config.ColumnMinSize
import vut.iis.xpruzir00.config.NotBlankEdges
import java.time.LocalDateTime
import java.util.UUID

data class CreateTournamentRequest(
	@field:Size(min = ColumnMinSize.Tournament.SPORT, max = ColumnMaxSize.Tournament.SPORT)
	@field:Pattern(regexp = NotBlankEdges.REGEX, message = NotBlankEdges.MESSAGE)
	val sport: String,
	@field:Size(max = ColumnMaxSize.Tournament.DESCRIPTION)
	val description: String?,
	val participantType: ParticipantType,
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
	val id: UUID,
	val sport: String,
	val description: String?,
	val participantType: ParticipantType,
	val startDate: LocalDateTime,
	val endDate: LocalDateTime,
	val prize: String,
	val creatorId: UUID,
	val creatorNickname: String,
	val approvedState: ApprovedState,
)

fun Tournament.toResponse() = TournamentResponse(
	id = id!!,
	sport = sport,
	description = description,
	participantType = participantType,
	startDate = startDate,
	endDate = endDate,
	prize = prize,
	creatorId = creator.id!!,
	creatorNickname = creator.nickname,
	approvedState = approvedState,
)
