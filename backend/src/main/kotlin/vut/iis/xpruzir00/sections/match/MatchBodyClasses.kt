package vut.iis.xpruzir00.sections.match

import java.time.LocalDateTime
import java.util.UUID

data class UpdateMatchStateRequest(
	val state: MatchState,
)

data class UpdateMatchScheduleRequest(
	val startDate: LocalDateTime?,
	val endDate: LocalDateTime?,
)

data class MatchResponse(
	val id: UUID,
	val state: MatchState,
	val startDate: LocalDateTime?,
	val endDate: LocalDateTime?,
	val tournamentId: UUID,
)

fun Match.toResponse() = MatchResponse(
	id = id!!,
	state = state,
	startDate = startDate,
	endDate = endDate,
	tournamentId = tournament.id!!,
)

data class MatchParticipantResponse(
	val participantId: UUID,
	val displayName: String,
)
