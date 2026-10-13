package vut.iis.xpruzir00.sections.match

import vut.iis.xpruzir00.helpers.Schedulable
import vut.iis.xpruzir00.states.EventState
import java.time.LocalDateTime
import java.util.UUID

data class UpdateMatchScheduleRequest(
	val startDate: LocalDateTime?,
	val endDate: LocalDateTime?,
)

data class MatchResponse(
	override val id: UUID,
	override val state: EventState,
	val round: Int,
	val orderInRound: Int,
	override val startDate: LocalDateTime?,
	val endDate: LocalDateTime?,
	val tournamentId: UUID,
	val tournamentTitle: String,
) : Schedulable

fun Match.toResponse() = MatchResponse(
	id = id!!,
	state = state,
	round = round,
	orderInRound = orderInRound,
	startDate = startDate,
	endDate = endDate,
	tournamentId = tournament.id!!,
	tournamentTitle = tournament.title,
)

data class MatchParticipantResponse(
	val participantId: UUID,
	val displayName: String,
	val logo: Int?,
	val teamId: UUID?,
	val userId: UUID?,
)
