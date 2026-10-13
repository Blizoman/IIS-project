package vut.iis.xpruzir00.sections.match

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.http.ResponseEntity
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import vut.iis.xpruzir00.endpointsConfig.ApiUrls
import vut.iis.xpruzir00.erroring.BadRequestException
import vut.iis.xpruzir00.helpers.SortingType
import vut.iis.xpruzir00.helpers.normalizedForSearch
import vut.iis.xpruzir00.helpers.schedulableOrder
import vut.iis.xpruzir00.helpers.sortingOrder
import vut.iis.xpruzir00.helpers.toPage
import vut.iis.xpruzir00.sections.matchparticipant.MatchParticipantRepository
import vut.iis.xpruzir00.sections.participant.Participant
import vut.iis.xpruzir00.sections.participant.ParticipantRepository
import vut.iis.xpruzir00.sections.point.PointRepository
import vut.iis.xpruzir00.sections.teammember.TeamMemberRepository
import vut.iis.xpruzir00.sections.user.UserRepository
import vut.iis.xpruzir00.security.orNotFound
import vut.iis.xpruzir00.states.EventState
import java.time.LocalDateTime
import java.util.UUID

/** Keeps matches whose tournament title contains `query`, blank or `null` keeps all */
private fun List<Match>.filterByTournamentTitle(query: String?): List<Match> {
	val normalizedQuery = query?.trim()?.takeUnless { it.isBlank() }?.normalizedForSearch()
		?: return this
	return filter { it.tournament.title.normalizedForSearch().contains(normalizedQuery) }
}

/** Orders by `startDate` in `sortDate` direction, then tournament title in `sortName` direction */
private fun matchOrder(
	sortDate: SortingType,
	sortName: SortingType,
) = sortingOrder(
	sortDate,
	MatchResponse::startDate,
	sortName,
	MatchResponse::tournamentTitle,
	schedulableOrder,
)

@RestController
class MatchController(
	private val matchRepository: MatchRepository,
	private val participantRepository: ParticipantRepository,
	private val matchParticipantRepository: MatchParticipantRepository,
	private val teamMemberRepository: TeamMemberRepository,
	private val userRepository: UserRepository,
	private val pointRepository: PointRepository,
	private val matchFinisher: MatchFinisher,
) {
	@GetMapping(ApiUrls.Match.GET_ALL)
	fun getAll(
		@RequestParam(required = false) state: EventState?,
		@RequestParam(required = false) wantedTournamentTitleQuery: String?,
		@RequestParam(required = false) sortDate: SortingType = SortingType.NONE,
		@RequestParam(required = false) sortName: SortingType = SortingType.NONE,
		pageable: Pageable,
	): Page<MatchResponse> {
		val matches =
			if (state != null) matchRepository.findByState(state)
			else matchRepository.findAll()
		
		return matches
			.filterByTournamentTitle(wantedTournamentTitleQuery)
			.map { it.toResponse() }
			.toPage(matchOrder(sortDate, sortName), pageable)
	}

	@GetMapping(ApiUrls.Match.GET_BY_ID)
	fun getById(@PathVariable id: UUID): ResponseEntity<MatchResponse> {
		val match = matchRepository.findById(id).orNotFound()
		return ResponseEntity.ok(match.toResponse())
	}
	
	@GetMapping(ApiUrls.Match.PARTICIPANTS)
	fun participants(@PathVariable id: UUID): List<MatchParticipantResponse> =
		matchParticipantRepository.findByMatchId(id).map {
			MatchParticipantResponse(
				participantId = it.participant.id!!,
				displayName = it.participant.team?.name ?: it.participant.user?.nickname
						?: throw IllegalStateException("Name required"),
				logo = it.participant.team?.logo,
				teamId = it.participant.team?.id,
				userId = it.participant.user?.id,
			)
		}
	
	@GetMapping(ApiUrls.Match.MINE)
	fun mine(
		auth: Authentication,
		@RequestParam(required = false) state: EventState?,
		@RequestParam(required = false) wantedTournamentTitleQuery: String?,
		@RequestParam(required = false) sortDate: SortingType = SortingType.NONE,
		@RequestParam(required = false) sortName: SortingType = SortingType.NONE,
		pageable: Pageable,
	): Page<MatchResponse> {
		val user = userRepository.findByNickname(auth.name)!!
		
		val teamIds = teamMemberRepository.findByUserId(user.id!!).map { it.team.id!! }
		val participantIds = (
			participantRepository.findByUserId(user.id!!) +
				participantRepository.findByTeamIdIn(teamIds)
			)
			.map { it.id!! }
		val matchIds = matchParticipantRepository.findByParticipantIdIn(participantIds)
			.map { it.match.id!! }
			.distinct()
		
		return matchRepository.findAllById(matchIds)
			.filter { state == null || it.state == state }
			.filterByTournamentTitle(wantedTournamentTitleQuery)
			.map { it.toResponse() }
			.toPage(matchOrder(sortDate, sortName), pageable)
	}
	
	@PutMapping(ApiUrls.Match.START)
	fun startMatch(
		auth: Authentication,
		@PathVariable id: UUID,
	) {
		val match = matchRepository.findById(id).orNotFound()
		requireTournamentCreator(auth, match)
		if (match.state != EventState.NOT_STARTED)
			throw BadRequestException("Match already started")
		if (matchParticipantRepository.findByMatchId(id).size != 2)
			throw BadRequestException("Match needs exactly 2 participants before it can start")
		
		match.state = EventState.ONGOING
		match.startDate = match.startDate ?: LocalDateTime.now()
		matchRepository.save(match)
	}
	
	@PutMapping(ApiUrls.Match.END)
	fun endMatch(
		auth: Authentication,
		@PathVariable id: UUID,
	) {
		val match = matchRepository.findById(id).orNotFound()
		requireTournamentCreator(auth, match)
		
		if (match.state == EventState.FINISHED)
			throw BadRequestException("Cannot finish finished match")
		val winner = determineWinner(match) ?: throw BadRequestException("Cannot be draw")
		
		match.state = EventState.FINISHED
		match.endDate = LocalDateTime.now()
		matchRepository.save(match)
		
		matchFinisher.advanceOrEndTournament(match, winner)
	}
	
	private fun determineWinner(match: Match): Participant? {
		val (mp1, mp2) = matchParticipantRepository.findByMatchId(match.id!!)
		val points = pointRepository.findByMatchParticipantMatchId(match.id!!)
		
		val mp1Score = points.filter { it.matchParticipant.id == mp1.id }.sumOf { it.value }
		val mp2Score = points.filter { it.matchParticipant.id == mp2.id }.sumOf { it.value }
		
		return when {
			mp1Score > mp2Score -> mp1.participant
			mp1Score < mp2Score -> mp2.participant
			else -> null
		}
	}

	@PutMapping(ApiUrls.Match.SCHEDULE)
	fun updateSchedule(
		auth: Authentication,
		@PathVariable id: UUID,
		@RequestBody request: UpdateMatchScheduleRequest,
	) {
		val match = matchRepository.findById(id).orNotFound()
		requireTournamentCreator(auth, match)
		val startDate = request.startDate
		val endDate = request.endDate
		
		if (startDate != null && endDate != null && startDate.isAfter(endDate))
			throw BadRequestException("startDate must be before endDate")
		if (startDate != null && startDate.isBefore(match.tournament.startDate))
			throw BadRequestException("startDate must be within tournament dates")
		if (endDate != null && endDate.isAfter(match.tournament.endDate))
			throw BadRequestException("endDate must be within tournament dates")

		match.startDate = startDate
		match.endDate = endDate
		matchRepository.save(match)
	}
	
	private fun requireTournamentCreator(
		auth: Authentication,
		match: Match,
	) {
		if (match.tournament.creator.nickname != auth.name) 
			throw AccessDeniedException("Requires being tournament creator")
	}
}
