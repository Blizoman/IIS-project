package vut.iis.xpruzir00.sections.tournament

import vut.iis.xpruzir00.config.ApprovedState
import java.time.LocalDateTime
import java.util.UUID

data class CreateTournamentRequest(
	val sport: String,
	val description: String?,
	val participantType: ParticipantType,
	val startDate: LocalDateTime,
	val endDate: LocalDateTime,
	val prize: String,
)

data class UpdateDescriptionRequest(
	val description: String?,
)

data class UpdatePrizeRequest(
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
	//TODO: send also creatorNickname or require fetch by ID for data consistency - also check in other files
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
