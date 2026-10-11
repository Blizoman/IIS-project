package vut.iis.xpruzir00.sections.participant

import vut.iis.xpruzir00.states.ApprovedState
import java.time.LocalDateTime
import java.util.UUID

data class AddParticipantRequest(
	val teamId: UUID,
)

data class ParticipantResponse(
	val id: UUID,
	val userId: UUID?,
	val userNickname: String?,
	val teamId: UUID?,
	val teamName: String?,
	val approvedState: ApprovedState,
	val disqualified: Boolean,
	val joinedDate: LocalDateTime,
)

fun Participant.toResponse() = ParticipantResponse(
	id = id!!,
	userId = user?.id,
	userNickname = user?.nickname,
	teamId = team?.id,
	teamName = team?.name,
	approvedState = approvedState,
	disqualified = disqualified,
	joinedDate = joinedDate,
)
