package vut.iis.xpruzir00.sections.match

import org.springframework.data.jpa.repository.JpaRepository
import vut.iis.xpruzir00.config.EventState
import java.util.UUID

interface


MatchRepository : JpaRepository<Match, UUID> {
	fun findByTournamentId(tournamentId: UUID): List<Match>
	
	fun findByTournamentIdAndState(
		tournamentId: UUID,
		state: EventState,
	): List<Match>
	
	fun findByState(state: EventState): List<Match>
	
	fun findByTournamentIdAndRoundAndOrderInRound(
		tournamentId: UUID,
		round: Int,
		orderInRound: Int,
	): Match?
}
