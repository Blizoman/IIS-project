package vut.iis.xpruzir00.sections.match

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface MatchRepository : JpaRepository<Match, UUID> {
	fun findByTournamentId(tournamentId: UUID): List<Match>
}
