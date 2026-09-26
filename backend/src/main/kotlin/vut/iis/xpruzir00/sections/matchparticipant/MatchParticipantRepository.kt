package vut.iis.xpruzir00.sections.matchparticipant

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface MatchParticipantRepository : JpaRepository<MatchParticipant, MatchParticipantId> {
	fun findByMatchId(matchId: UUID): List<MatchParticipant>

	fun findByMatchIdIn(matchIds: List<UUID>): List<MatchParticipant>

	fun findByParticipantIdIn(participantIds: List<UUID>): List<MatchParticipant>

	fun findByParticipantId(participantId: UUID): List<MatchParticipant>
}
