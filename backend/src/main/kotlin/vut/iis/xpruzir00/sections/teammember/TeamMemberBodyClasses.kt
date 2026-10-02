package vut.iis.xpruzir00.sections.teammember

import java.time.LocalDateTime
import java.util.UUID

data class AddTeamMemberRequest(
	val userId: UUID,
)

data class TeamMemberResponse(
	val userId: UUID,
	val nickname: String,
	val isLeader: Boolean,
	val joinedDate: LocalDateTime,
)

fun TeamMember.toResponse() = TeamMemberResponse(
	userId = user.id!!,
	nickname = user.nickname,
	isLeader = isLeader,
	joinedDate = joinedDate,
)
