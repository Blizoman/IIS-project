package vut.iis.xpruzir00.sections.participant

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ParticipantRepository : JpaRepository<Participant, UUID> {
	fun findByTournamentId(tournamentId: UUID): List<Participant>

	fun findByUserId(userId: UUID): List<Participant>

	fun findByTeamIdIn(teamIds: List<UUID>): List<Participant>

	fun findByTeamId(teamId: UUID): Participant?

	fun existsByTeamId(teamId: UUID): Boolean
}
