package vut.iis.xpruzir00.sections.teammember

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import vut.iis.xpruzir00.endpointsConfig.ApiUrls
import vut.iis.xpruzir00.erroring.BadRequestException
import vut.iis.xpruzir00.erroring.NotFoundException
import vut.iis.xpruzir00.sections.participant.ParticipantRepository
import vut.iis.xpruzir00.sections.team.TeamRepository
import vut.iis.xpruzir00.sections.user.UserRepository
import vut.iis.xpruzir00.security.orNotFound
import java.util.UUID

@RestController
class TeamMemberController(
	private val teamMemberRepository: TeamMemberRepository,
	private val teamRepository: TeamRepository,
	private val userRepository: UserRepository,
	private val participantRepository: ParticipantRepository,
) {
	@GetMapping(ApiUrls.TeamMember.GET_ALL_TEAM_MEMBERS)
	fun getAllTeamMembers(@PathVariable id: UUID): List<TeamMemberResponse> =
		teamMemberRepository.findByTeamId(id).map { it.toResponse() }

	@PostMapping(ApiUrls.TeamMember.ADD)
	fun add(
		auth: Authentication,
		@PathVariable("id") teamId: UUID,
		@RequestBody request: AddTeamMemberRequest,
	): ResponseEntity<TeamMemberResponse> {
		requireTeamAdmin(auth, teamId)
		requireNotInTournament(teamId)
		val team = teamRepository.findById(teamId).orNotFound()
		val newMember = userRepository.findById(request.userId).orNotFound()
		
		if (teamMemberRepository.findByTeamIdAndUserId(teamId, request.userId) != null)
			return ResponseEntity.status(HttpStatus.CONFLICT).build()
		
		val member = teamMemberRepository.save(TeamMember(user = newMember, team = team))
		return ResponseEntity.ok(member.toResponse())
	}
	
	@DeleteMapping(ApiUrls.TeamMember.REMOVE)
	fun remove(
		auth: Authentication,
		@PathVariable id: UUID,
		@PathVariable userId: UUID,
	) {
		requireTeamAdmin(auth, id)
		requireNotInTournament(id)
		val member = teamMemberRepository.findByTeamIdAndUserId(id, userId)
			?: throw NotFoundException()
		
		teamMemberRepository.delete(member)
	}
	
	private fun requireTeamAdmin(
		auth: Authentication,
		teamId: UUID,
	) {
		val user = userRepository.findByNickname(auth.name)!!
		val membership = teamMemberRepository.findByTeamIdAndUserId(teamId, user.id!!)
		if (membership?.isLeader != true) throw AccessDeniedException("Requires team admin")
	}
	
	private fun requireNotInTournament(teamId: UUID) {
		if (participantRepository.existsByTeamId(teamId))
			throw BadRequestException(
				"Cannot change roster of team that is already registered to tournament",
			)
	}
}
