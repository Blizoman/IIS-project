package vut.iis.xpruzir00.sections.match

import vut.iis.xpruzir00.helpers.Schedulable
import vut.iis.xpruzir00.sections.matchparticipant.MatchParticipant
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
	val participants: List<MatchParticipantResponse>,
) : Schedulable

fun Match.toResponse(participants: List<MatchParticipantResponse>) = MatchResponse(
	id = id!!,
	state = state,
	round = round,
	orderInRound = orderInRound,
	startDate = startDate,
	endDate = endDate,
	tournamentId = tournament.id!!,
	tournamentTitle = tournament.title,
	participants = participants,
)

data class MatchParticipantResponse(
	val participantId: UUID,
	val displayName: String,
	val logo: Int?,
	val teamId: UUID?,
	val userId: UUID?,
	val score: Int,
)

fun MatchParticipant.toResponse(score: Int) = MatchParticipantResponse(
	participantId = participant.id!!,
	displayName = participant.team?.name ?: participant.user?.nickname
		?: throw IllegalStateException("Name required"),
	logo = participant.team?.logo,
	teamId = participant.team?.id,
	userId = participant.user?.id,
	score = score,
)
