package vut.iis.xpruzir00.seed

import org.springframework.stereotype.Component
import vut.iis.xpruzir00.sections.participant.AddParticipantRequest
import vut.iis.xpruzir00.sections.participant.ParticipantController
import vut.iis.xpruzir00.sections.participant.ParticipantResponse
import vut.iis.xpruzir00.sections.team.Team
import vut.iis.xpruzir00.sections.user.User
import java.util.UUID

@Component
class ParticipantSeeder(
	private val participantController: ParticipantController,
) {
	fun registerSolo(
		tournamentId: UUID,
		user: User,
	): ParticipantResponse =
		participantController.add(authAs(user.nickname), tournamentId, null).body!!

	fun registerTeam(
		tournamentId: UUID,
		team: Team,
		leader: User,
	): ParticipantResponse = participantController.add(
		authAs(leader.nickname),
		tournamentId,
		AddParticipantRequest(teamId = team.id!!),
	).body!!

	fun approve(
		creatorNickname: String,
		participantId: UUID,
	) = participantController.approve(authAs(creatorNickname), participantId)

	fun reject(
		creatorNickname: String,
		participantId: UUID,
	) = participantController.reject(authAs(creatorNickname), participantId)

	fun disqualify(
		creatorNickname: String,
		participantId: UUID,
	) = participantController.disqualify(authAs(creatorNickname), participantId)
}
