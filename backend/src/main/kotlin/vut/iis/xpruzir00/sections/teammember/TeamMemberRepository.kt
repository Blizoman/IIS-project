package vut.iis.xpruzir00.sections.teammember

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface TeamMemberRepository : JpaRepository<TeamMember, TeamMemberId> {
	fun findByTeamId(teamId: UUID): List<TeamMember>
	
	fun findByUserId(userId: UUID): List<TeamMember>
	
	fun findByTeamIdAndUserId(
		teamId: UUID,
		userId: UUID,
	): TeamMember?
}
