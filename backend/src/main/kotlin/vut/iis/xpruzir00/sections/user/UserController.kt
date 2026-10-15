package vut.iis.xpruzir00.sections.user

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import jakarta.validation.Valid
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import vut.iis.xpruzir00.endpointsConfig.ApiUrls
import vut.iis.xpruzir00.helpers.normalizedForSearch
import vut.iis.xpruzir00.helpers.toPage
import vut.iis.xpruzir00.sections.match.MatchRepository
import vut.iis.xpruzir00.sections.match.MatchResponse
import vut.iis.xpruzir00.sections.match.MatchResponseBuilder
import vut.iis.xpruzir00.sections.match.scoresByParticipant
import vut.iis.xpruzir00.sections.matchparticipant.MatchParticipantRepository
import vut.iis.xpruzir00.sections.participant.ParticipantRepository
import vut.iis.xpruzir00.sections.point.PointRepository
import vut.iis.xpruzir00.sections.team.TeamResponse
import vut.iis.xpruzir00.sections.team.toResponse
import vut.iis.xpruzir00.sections.teammember.TeamMemberRepository
import vut.iis.xpruzir00.sections.tournament.TournamentRepository
import vut.iis.xpruzir00.sections.tournament.TournamentResponse
import vut.iis.xpruzir00.sections.tournament.toResponse
import vut.iis.xpruzir00.security.getHashFrom
import vut.iis.xpruzir00.security.orNotFound
import vut.iis.xpruzir00.states.EventState
import java.util.UUID
import kotlin.math.ceil

@RestController
class UserController(
	private val userRepository: UserRepository,
	private val passwordEncoder: PasswordEncoder,
	private val authController: AuthController,
	private val userAuther: UserAuther,
	private val securityContextRepository: SecurityContextRepository,
	private val teamMemberRepository: TeamMemberRepository,
	private val participantRepository: ParticipantRepository,
	private val tournamentRepository: TournamentRepository,
	private val matchRepository: MatchRepository,
	private val matchResponseBuilder: MatchResponseBuilder,
	private val matchParticipantRepository: MatchParticipantRepository,
	private val pointRepository: PointRepository,
) {
	private fun User.toStatsResponse(): UserResponse {
		val userId = id!!
		val teamIds = teamMemberRepository.findByUserId(userId).map { it.team.id!! }
		val participants =
			participantRepository.findByUserId(userId) + participantRepository.findByTeamIdIn(teamIds)
		val attendedTournamentIds = participants.map { it.tournament.id!! }.toSet()
		
		return toResponse(
			totalGoalsScored = pointRepository.findByScoredById(userId).sumOf { it.value },
			tournamentsAttended = attendedTournamentIds.size,
			winRate = winRateOf(participants.map { it.id!! }),
		)
	}
	
	/** Percentage 0..100 rounded up of finished matches won by any of `participantIds`, null if none */
	private fun winRateOf(participantIds: List<UUID>): Int? {
		val finishedMatchIds = matchParticipantRepository.findByParticipantIdIn(participantIds)
			.map { it.match }
			.filter { it.state == EventState.FINISHED }
			.map { it.id!! }
			.distinct()
		if (finishedMatchIds.isEmpty()) return null
		
		val scores = pointRepository.findByMatchParticipantMatchIdIn(finishedMatchIds)
			.scoresByParticipant()
		val wins = matchParticipantRepository.findByMatchIdIn(finishedMatchIds)
			.groupBy { it.match.id!! }
			.count { (matchId, mps) ->
				mps.maxBy { scores[matchId to it.participant.id!!] ?: 0 }.participant.id in participantIds
			}
		
		return ceil(wins * 100.0 / finishedMatchIds.size).toInt()
	}
	
	@PostMapping(ApiUrls.User.REGISTER)
	fun register(
		@Valid @RequestBody request: RegisterUserRequest,
		httpRequest: HttpServletRequest,
		httpResponse: HttpServletResponse,
	): ResponseEntity<Unit> {
		val user = User(
			nickname = request.nickname,
			dateOfBirth = request.dateOfBirth,
			password = passwordEncoder.getHashFrom(request.password),
		)
		
		return try {
			userRepository.save(user)
			authController.login(
				request = LoginRequest(request.nickname, request.password),
				httpRequest = httpRequest,
				httpResponse = httpResponse,
			)
		} catch (_: DataIntegrityViolationException) {
			ResponseEntity.status(HttpStatus.CONFLICT).build()
		}
	}
	
	@GetMapping(ApiUrls.User.ME)
	fun me(auth: Authentication): UserResponse =
		userRepository.findByNickname(auth.name)!!.toStatsResponse()
	
	@GetMapping(ApiUrls.User.GET_ALL)
	fun getAll(
		@RequestParam(required = false) wantedNicknameQuery: String?,
		@RequestParam(required = false) ignoreMembersOfTeam: UUID?,
		pageable: Pageable,
	): Page<UserResponse> {
		val normalizedQuery =
			wantedNicknameQuery?.trim()?.takeUnless { it.isBlank() }?.normalizedForSearch()
		
		val ignoredUserIds = ignoreMembersOfTeam
			?.let { teamId -> teamMemberRepository.findByTeamId(teamId).map { it.user.id!! }.toSet() }
			.orEmpty()
		
		return userRepository.findAll()
			.filter { it.id !in ignoredUserIds }
			.filter {
				normalizedQuery == null || it.nickname.normalizedForSearch().contains(normalizedQuery)
			}
			.map { it.toStatsResponse() }
			.toPage(compareBy { it.nickname }, pageable)
	}
	
	@GetMapping(ApiUrls.User.GET_BY_ID)
	fun getById(@PathVariable id: UUID): ResponseEntity<UserResponse> {
		val user = userRepository.findById(id).orNotFound()

		return ResponseEntity.ok(user.toStatsResponse())
	}
	
	@GetMapping(ApiUrls.User.TEAMS)
	fun teams(
		@PathVariable("id") userId: UUID,
		@RequestParam(required = false) wantActive: Boolean?,
	): List<TeamResponse> = teamMemberRepository.findByUserId(userId)
		.map { it.team }
		.distinct()
		.filter { wantActive == null || it.isActive == wantActive }
		.map {
			it.toResponse(
				teamMemberRepository.findByTeamId(it.id!!),
				participantRepository.findByTeamId(it.id!!)?.tournament,
			)
		}
	
	@GetMapping(ApiUrls.User.TOURNAMENTS_AS_PLAYER)
	fun tournamentsAsPlayer(
		@PathVariable("id") userId: UUID,
		@RequestParam(required = false) wantedState: EventState?,
		pageable: Pageable,
	): Page<TournamentResponse> {
		val teamIds = teamMemberRepository.findByUserId(userId).map { it.team.id!! }
		val participatingIds = (
			participantRepository.findByUserId(userId) + participantRepository.findByTeamIdIn(teamIds)
			).map { it.tournament.id!! }

		return tournamentRepository.findAllById(participatingIds)
			.filter { wantedState == null || it.state == wantedState }
			.map { it.toResponse() }
			.toPage(pageable)
	}

	@GetMapping(ApiUrls.User.TOURNAMENTS_CREATED)
	fun tournamentsCreated(
		@PathVariable("id") userId: UUID,
		@RequestParam(required = false) wantedState: EventState?,
		pageable: Pageable,
	): Page<TournamentResponse> = tournamentRepository.findByCreatorId(userId)
			.filter { wantedState == null || it.state == wantedState }
			.map { it.toResponse() }
			.toPage(pageable)
	
	@GetMapping(ApiUrls.User.MATCHES)
	fun matches(
		@PathVariable("id") userId: UUID,
		@RequestParam(required = false) state: EventState?,
		pageable: Pageable,
	): Page<MatchResponse> {
		val teamIds = teamMemberRepository.findByUserId(userId).map { it.team.id!! }
		val participantIds = (
			participantRepository.findByUserId(userId) + participantRepository.findByTeamIdIn(teamIds)
			).map { it.id!! }
		val matchIds = matchParticipantRepository.findByParticipantIdIn(participantIds)
			.map { it.match.id!! }
			.distinct()
		
		return matchResponseBuilder
			.build(matchRepository.findAllById(matchIds).filter { state == null || it.state == state })
			.toPage(pageable)
	}

	@PutMapping(ApiUrls.User.NICKNAME)
	fun updateNickname(
		auth: Authentication,
		@Valid @RequestBody request: UpdateNicknameRequest,
		httpRequest: HttpServletRequest,
		httpResponse: HttpServletResponse,
	): ResponseEntity<Unit> {
		val user = userRepository.findByNickname(auth.name)!!
		if (!passwordEncoder.matches(request.password, user.password))
			throw AccessDeniedException("Incorrect current password")

		user.nickname = request.nickname
		
		return try {
			userRepository.save(user)
			
			val newAuth = UsernamePasswordAuthenticationToken(
				userAuther.loadUserByUsername(user.nickname),
				null,
				auth.authorities,
			)
			val context = SecurityContextHolder.createEmptyContext()
			context.authentication = newAuth
			SecurityContextHolder.setContext(context)
			securityContextRepository.saveContext(context, httpRequest, httpResponse)

			ResponseEntity.ok().build()
		} catch (_: DataIntegrityViolationException) {
			ResponseEntity.status(HttpStatus.CONFLICT).build()
		}
	}
	
	@PutMapping(ApiUrls.User.PASSWORD)
	fun updatePassword(
		auth: Authentication,
		@Valid @RequestBody request: UpdatePasswordRequest,
	) {
		val user = userRepository.findByNickname(auth.name)!!
		if (!passwordEncoder.matches(request.oldPassword, user.password))
			throw AccessDeniedException("Incorrect current password")

		user.password = passwordEncoder.getHashFrom(request.password)
		userRepository.save(user)
	}
}
