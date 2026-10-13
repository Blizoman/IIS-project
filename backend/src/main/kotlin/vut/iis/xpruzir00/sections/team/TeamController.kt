package vut.iis.xpruzir00.sections.team

import jakarta.validation.Valid
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.http.ResponseEntity
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.Authentication
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import vut.iis.xpruzir00.endpointsConfig.ApiUrls
import vut.iis.xpruzir00.endpointsConfig.ColumnMaxSize
import vut.iis.xpruzir00.endpointsConfig.ColumnMinSize
import vut.iis.xpruzir00.erroring.BadRequestException
import vut.iis.xpruzir00.helpers.SortingType
import vut.iis.xpruzir00.helpers.normalizedForSearch
import vut.iis.xpruzir00.helpers.sortingOrder
import vut.iis.xpruzir00.helpers.toPage
import vut.iis.xpruzir00.sections.participant.ParticipantRepository
import vut.iis.xpruzir00.sections.teammember.TeamMember
import vut.iis.xpruzir00.sections.teammember.TeamMemberRepository
import vut.iis.xpruzir00.sections.user.UserRepository
import vut.iis.xpruzir00.security.orNotFound
import java.util.UUID
import kotlin.random.Random

@RestController
class TeamController(
	private val teamRepository: TeamRepository,
	private val teamMemberRepository: TeamMemberRepository,
	private val userRepository: UserRepository,
	private val participantRepository: ParticipantRepository,
) {
	@GetMapping(ApiUrls.Team.GET_ALL)
	fun getAll(
		auth: Authentication?,
		@RequestParam(required = false) wantActive: Boolean?,
		@RequestParam(required = false) wantedNameQuery: String?,
		@RequestParam(required = false) showMine: Boolean = false,
		@RequestParam(required = false) sortDate: SortingType = SortingType.NONE,
		@RequestParam(required = false) sortName: SortingType = SortingType.NONE,
		pageable: Pageable,
	): Page<TeamResponse> {
		val normalizedQuery =
			wantedNameQuery?.trim()?.takeUnless { it.isBlank() }?.normalizedForSearch()
		val teams =
			if (showMine) {
				if (auth == null) throw AccessDeniedException("Requires being logged in")
				val user = userRepository.findByNickname(auth.name)!!
				teamMemberRepository.findByUserId(user.id!!).map { it.team }
			} else teamRepository.findAll()

		return teams
			.filter { wantActive == null || it.isActive == wantActive }
			.filter { normalizedQuery == null || it.name.normalizedForSearch().contains(normalizedQuery) }
			.toPage(
				sortingOrder(sortDate, Team::creationDate, sortName, Team::name, compareBy(Team::id)),
				pageable,
			)
			.map {
				it.toResponse(
					members = teamMemberRepository.findByTeamId(it.id!!),
					tournamentId = participantRepository.findByTeamId(it.id!!)?.tournament?.id,
				)
			}
	}
	
	@GetMapping(ApiUrls.Team.GET_BY_ID)
	fun getById(@PathVariable id: UUID): ResponseEntity<TeamResponse> {
		val team = teamRepository.findById(id).orNotFound()
		
		return ResponseEntity.ok(
			team.toResponse(
				members = teamMemberRepository.findByTeamId(id),
				tournamentId = participantRepository.findByTeamId(id)?.tournament?.id,
			),
		)
	}
	
	@PostMapping(ApiUrls.Team.CREATE)
	@Transactional
	fun create(auth: Authentication): TeamResponse {
		val creator = userRepository.findByNickname(auth.name)!!
		val team = teamRepository.save(
			Team(
				name = "Team ${teamRepository.count() + 1}",
				logo = Random.nextInt(ColumnMinSize.Team.LOGO, ColumnMaxSize.Team.LOGO + 1),
			),
		)
		val leader = teamMemberRepository.save(TeamMember(user = creator, team = team, isLeader = true))
		return team.toResponse(listOf(leader), null)
	}
	
	@PutMapping(ApiUrls.Team.NAME)
	fun updateName(
		auth: Authentication,
		@PathVariable id: UUID,
		@Valid @RequestBody request: UpdateNameRequest,
	) {
		val team = teamRepository.findById(id).orNotFound()
		requireTeamAdmin(auth, id)
		
		team.name = request.name
		teamRepository.save(team)
	}
	
	@PutMapping(ApiUrls.Team.LOGO)
	fun updateLogo(
		auth: Authentication,
		@PathVariable id: UUID,
		@RequestParam logo: Int,
	) {
		val team = teamRepository.findById(id).orNotFound()
		requireTeamAdmin(auth, id)
		if (logo !in ColumnMinSize.Team.LOGO..ColumnMaxSize.Team.LOGO)
			throw BadRequestException(
				"Logo must be between indexes ${ColumnMinSize.Team.LOGO} and ${ColumnMaxSize.Team.LOGO}",
			)
		
		team.logo = logo
		teamRepository.save(team)
	}
	
	@DeleteMapping(ApiUrls.Team.DELETE)
	@Transactional
	fun delete(
		auth: Authentication,
		@PathVariable id: UUID,
	) {
		val team = teamRepository.findById(id).orNotFound()
		requireTeamAdmin(auth, id)
		if (participantRepository.existsByTeamId(id))
			throw BadRequestException("Cannot delete team that is already registered to tournament")

		teamMemberRepository.deleteAll(teamMemberRepository.findByTeamId(id))
		teamRepository.delete(team)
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
