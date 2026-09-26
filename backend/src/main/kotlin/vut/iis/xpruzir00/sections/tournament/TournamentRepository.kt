package vut.iis.xpruzir00.sections.tournament

import org.springframework.data.jpa.repository.JpaRepository
import vut.iis.xpruzir00.states.EventState
import java.util.UUID

interface TournamentRepository : JpaRepository<Tournament, UUID> {
	fun findByState(state: EventState): List<Tournament>

	fun findByParticipantType(participantType: ParticipantType): List<Tournament>

	fun findByStateAndParticipantType(
		state: EventState,
		participantType: ParticipantType,
	): List<Tournament>

	fun findByCreatorId(creatorId: UUID): List<Tournament>
}
