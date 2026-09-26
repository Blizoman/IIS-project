package vut.iis.xpruzir00.sections.match

import vut.iis.xpruzir00.states.EventState
import java.time.LocalDateTime
import java.util.UUID

data class UpdateMatchScheduleRequest(
	val startDate: LocalDateTime?,
	val endDate: LocalDateTime?,
)

data class MatchResponse(
	val id: UUID,
	val state: EventState,
	val round: Int,
	val orderInRound: Int,
	val startDate: LocalDateTime?,
	val endDate: LocalDateTime?,
	val tournamentId: UUID,
)

fun Match.toResponse() = MatchResponse(
	id = id!!,
	state = state,
	round = round,
	orderInRound = orderInRound,
	startDate = startDate,
	endDate = endDate,
	tournamentId = tournament.id!!,
)

data class MatchParticipantResponse(
	val participantId: UUID,
	val displayName: String,
	val logo: String?,
)
