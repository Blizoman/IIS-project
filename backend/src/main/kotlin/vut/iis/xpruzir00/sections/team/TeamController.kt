package vut.iis.xpruzir00.sections.team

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
import vut.iis.xpruzir00.sections.teammember.TeamMember
import vut.iis.xpruzir00.sections.teammember.TeamMemberRepository
import vut.iis.xpruzir00.sections.user.UserRepository
import java.util.UUID

@RestController
class TeamController(
	private val teamRepository: TeamRepository,
	private val teamMemberRepository: TeamMemberRepository,
	private val userRepository: UserRepository,
) {
	@GetMapping(ApiUrls.Team.GET_ALL)
	fun getAll(): List<TeamResponse> = teamRepository.findAll().map { it.toResponse() }
	
	@GetMapping(ApiUrls.Team.GET_BY_ID)
	fun getById(@PathVariable id: UUID): ResponseEntity<TeamResponse> {
		val team = teamRepository.findById(id).orElse(null)
			?: return ResponseEntity.notFound().build()
		
		return ResponseEntity.ok(team.toResponse())
	}
	
	@PostMapping(ApiUrls.Team.CREATE)
	fun create(
		auth: Authentication,
		@RequestBody request: CreateTeamRequest,
	): TeamResponse {
		val creator = userRepository.findByNickname(auth.name)!!
		val team = teamRepository.save(Team(name = request.name, logo = request.logo))
		teamMemberRepository.save(TeamMember(user = creator, team = team, isLeader = true))
		//TODO: dont have to be @Transaction? For assignment's: cannot cause data inconsistency - also for others?
		return team.toResponse()
	}
	
	@PutMapping(ApiUrls.Team.NAME)
	fun updateName(
		auth: Authentication,
		@PathVariable id: UUID,
		@RequestBody request: UpdateNameRequest,
	): ResponseEntity<Unit> {
		val team = teamRepository.findById(id).orElse(null)
			?: return ResponseEntity.notFound().build()
		requireTeamAdmin(auth, id)
		
		team.name = request.name
		teamRepository.save(team)
		
		return ResponseEntity.ok().build()
	}
	
	@PutMapping(ApiUrls.Team.LOGO)
	fun updateLogo(
		auth: Authentication,
		@PathVariable id: UUID,
		@RequestBody request: UpdateLogoRequest,
	): ResponseEntity<Unit> {
		val team = teamRepository.findById(id).orElse(null)
			?: return ResponseEntity.notFound().build()
		requireTeamAdmin(auth, id)
		
		team.logo = request.logo
		teamRepository.save(team)
		
		return ResponseEntity.ok().build()
	}
	
	@PutMapping(ApiUrls.Team.ACTIVATE)
	fun activate(
		auth: Authentication,
		@PathVariable id: UUID,
	): ResponseEntity<Unit> {
		val team = teamRepository.findById(id).orElse(null)
			?: return ResponseEntity.notFound().build()
		requireTeamAdmin(auth, id)
		
		team.isActive = true
		teamRepository.save(team)
		
		return ResponseEntity.ok().build()
	}
	//TODO: i added activate, validate
	
	@PutMapping(ApiUrls.Team.DEACTIVATE)
	fun deactivate(
		auth: Authentication,
		@PathVariable id: UUID,
	): ResponseEntity<Unit> {
		val team = teamRepository.findById(id).orElse(null)
			?: return ResponseEntity.notFound().build()
		requireTeamAdmin(auth, id)
		
		team.isActive = false
		teamRepository.save(team)
		
		return ResponseEntity.ok().build()
	}
	
	private fun requireTeamAdmin(
		auth: Authentication,
		teamId: UUID,
	) {
		val user = userRepository.findByNickname(auth.name)!!
		val membership = teamMemberRepository.findByTeamIdAndUserId(teamId, user.id!!)
		if (membership?.isLeader != true) throw AccessDeniedException("Requires being team admin")
	}
}
