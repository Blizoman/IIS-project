package vut.iis.xpruzir00.sections.teammember

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import vut.iis.xpruzir00.config.ApiUrls
import vut.iis.xpruzir00.sections.team.TeamRepository
import vut.iis.xpruzir00.sections.user.UserRepository
import java.util.UUID

@RestController
class TeamMemberController(
	private val teamMemberRepository: TeamMemberRepository,
	private val teamRepository: TeamRepository,
	private val userRepository: UserRepository,
) {
	@GetMapping(ApiUrls.TeamMember.GET_ALL_TEAM_MEMBERS)
	fun getAllTeamMembers(@PathVariable id: UUID): List<TeamMemberResponse> =
		teamMemberRepository.findByTeamId(id).map { it.toResponse() }
	
	/**
	 * Creates or activates membership:
	 * - if user never was in team: add him
	 * - if user is in team but deactivated: activate him
	 * - else error
	 * //TODO: note this in API_DOCS
	 */
	@PostMapping(ApiUrls.TeamMember.ADD)
	fun add(
		auth: Authentication,
		@PathVariable teamId: UUID,
		@RequestBody request: AddTeamMemberRequest,
	): ResponseEntity<TeamMemberResponse> {
		requireTeamAdmin(auth, teamId)
		val team = teamRepository.findById(teamId).orElse(null)
			?: return ResponseEntity.notFound().build()
		val newMember = userRepository.findById(request.userId).orElse(null)
			?: return ResponseEntity.notFound().build()
		
		val existing = teamMemberRepository.findByTeamIdAndUserId(teamId, request.userId)
		val member = when {
			existing == null -> TeamMember(user = newMember, team = team)
			!existing.isActive -> existing.also { it.isActive = true }
			else -> return ResponseEntity.status(HttpStatus.CONFLICT).build()
		}
		
		return ResponseEntity.ok(teamMemberRepository.save(member).toResponse())
	}
	
	@PutMapping(ApiUrls.TeamMember.DEACTIVATE)
	fun deactivate(
		auth: Authentication,
		@PathVariable id: UUID,
		@PathVariable userId: UUID,
	): ResponseEntity<Unit> {
		requireTeamAdmin(auth, id)
		val member = teamMemberRepository.findByTeamIdAndUserId(id, userId)
			?: return ResponseEntity.notFound().build()
		
		member.isActive = false
		teamMemberRepository.save(member)
		
		return ResponseEntity.ok().build()
	}
	
	private fun requireTeamAdmin(
		auth: Authentication,
		teamId: UUID,
	) {
		val user = userRepository.findByNickname(auth.name)!!
		val membership = teamMemberRepository.findByTeamIdAndUserId(teamId, user.id!!)
		if (membership?.isLeader != true) throw AccessDeniedException("Requires team admin")
	}
}
