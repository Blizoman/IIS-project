package vut.iis.xpruzir00.sections.tournament

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface TournamentRepository : JpaRepository<Tournament, UUID> {
	fun findByCreatorId(creatorId: UUID): List<Tournament>
}
