package vut.iis.xpruzir00.sections.point

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface PointRepository : JpaRepository<Point, UUID> {
	fun findByMatchParticipantMatchId(matchId: UUID): List<Point>

	fun findByMatchParticipantMatchIdIn(matchIds: List<UUID>): List<Point>

	fun existsByMatchParticipantMatchId(matchId: UUID): Boolean

	fun findByMatchParticipantParticipantTeamId(teamId: UUID): List<Point>

	fun findByScoredById(userId: UUID): List<Point>
}
