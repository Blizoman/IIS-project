package vut.iis.xpruzir00.sections.point

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import vut.iis.xpruzir00.endpointsConfig.ColumnMaxSize
import vut.iis.xpruzir00.endpointsConfig.ColumnMinSize
import java.time.LocalDateTime
import java.util.UUID

data class CreatePointRequest(
	val participantId: UUID,
	@field:Min(ColumnMinSize.Point.VALUE.toLong())
	@field:Max(ColumnMaxSize.Point.VALUE.toLong())
	val value: Int,
	val scorerId: UUID,
)

data class PointResponse(
	val id: UUID,
	val dateTime: LocalDateTime,
	val value: Int,
	val participantId: UUID,
	val scoredByUserId: UUID,
	val scoredByNickname: String,
)

fun Point.toResponse() = PointResponse(
	id = id!!,
	dateTime = dateTime,
	value = value,
	participantId = matchParticipant.participant.id!!,
	scoredByUserId = scoredBy.id!!,
	scoredByNickname = scoredBy.nickname,
)
