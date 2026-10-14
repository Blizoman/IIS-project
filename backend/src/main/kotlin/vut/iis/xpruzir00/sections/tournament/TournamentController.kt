package vut.iis.xpruzir00.sections.tournament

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
import vut.iis.xpruzir00.erroring.BadRequestException
import vut.iis.xpruzir00.helpers.SortingType
import vut.iis.xpruzir00.helpers.normalizedForSearch
import vut.iis.xpruzir00.helpers.schedulableOrder
import vut.iis.xpruzir00.helpers.sortingOrder
import vut.iis.xpruzir00.helpers.toPage
import vut.iis.xpruzir00.sections.match.Match
import vut.iis.xpruzir00.sections.match.MatchRepository
import vut.iis.xpruzir00.sections.match.MatchResponseBuilder
import vut.iis.xpruzir00.sections.matchparticipant.MatchParticipant
import vut.iis.xpruzir00.sections.matchparticipant.MatchParticipantRepository
import vut.iis.xpruzir00.sections.participant.Participant
import vut.iis.xpruzir00.sections.participant.ParticipantRepository
import vut.iis.xpruzir00.sections.point.PointRepository
import vut.iis.xpruzir00.sections.teammember.TeamMemberRepository
import vut.iis.xpruzir00.sections.user.UserRepository
import vut.iis.xpruzir00.security.orNotFound
import vut.iis.xpruzir00.states.ApprovedState
import vut.iis.xpruzir00.states.EventState
import java.time.LocalDateTime
import java.util.UUID

@RestController
class TournamentController(
	private val tournamentRepository: TournamentRepository,
	private val matchRepository: MatchRepository,
	private val participantRepository: ParticipantRepository,
	private val matchParticipantRepository: MatchParticipantRepository,
	private val pointRepository: PointRepository,
	private val userRepository: UserRepository,
	private val teamMemberRepository: TeamMemberRepository,
	private val matchResponseBuilder: MatchResponseBuilder,
) {
	@GetMapping(ApiUrls.Tournament.GET_ALL)
	fun getAll(
		@RequestParam(required = false) wantedState: EventState?,
		@RequestParam(required = false) wantedApprovedState: ApprovedState?,
		@RequestParam(required = false) wantedParticipantType: ParticipantType?,
		@RequestParam(required = false) wantedSportQuery: String?,
		@RequestParam(required = false) wantedTitleQuery: String?,
		@RequestParam(required = false) wantedPeopleInTeam: Int?,
		@RequestParam(required = false) sortDate: SortingType = SortingType.NONE,
		@RequestParam(required = false) sortName: SortingType = SortingType.NONE,
		pageable: Pageable,
	): Page<TournamentResponse> = tournamentRepository.findAll().filterToPage(
			wantedState,
			wantedApprovedState,
			wantedParticipantType,
			wantedSportQuery,
			wantedTitleQuery,
			wantedPeopleInTeam,
			sortDate,
			sortName,
			pageable,
		)
	
	@GetMapping(ApiUrls.Tournament.MINE_PARTICIPATED)
	fun mineParticipated(
		auth: Authentication,
		@RequestParam(required = false) wantedState: EventState?,
		@RequestParam(required = false) wantedApprovedState: ApprovedState?,
		@RequestParam(required = false) wantedParticipantType: ParticipantType?,
		@RequestParam(required = false) wantedSportQuery: String?,
		@RequestParam(required = false) wantedTitleQuery: String?,
		@RequestParam(required = false) sortDate: SortingType = SortingType.NONE,
		@RequestParam(required = false) sortName: SortingType = SortingType.NONE,
		pageable: Pageable,
	): Page<TournamentResponse> {
		val user = userRepository.findByNickname(auth.name)!!
		val teamIds = teamMemberRepository.findByUserId(user.id!!).map { it.team.id!! }
		val participatingIds = (
			participantRepository.findByUserId(user.id!!) +
				participantRepository.findByTeamIdIn(teamIds)
			).map { it.tournament.id!! }
		
		return tournamentRepository.findAllById(participatingIds)
			.filterToPage(
				wantedState,
				wantedApprovedState,
				wantedParticipantType,
				wantedSportQuery,
				wantedTitleQuery,
				null,
				sortDate,
				sortName,
				pageable,
			)
	}
	
	@GetMapping(ApiUrls.Tournament.MINE_CREATED)
	fun mineCreated(
		auth: Authentication,
		@RequestParam(required = false) wantedState: EventState?,
		@RequestParam(required = false) wantedApprovedState: ApprovedState?,
		@RequestParam(required = false) wantedParticipantType: ParticipantType?,
		@RequestParam(required = false) wantedSportQuery: String?,
		@RequestParam(required = false) wantedTitleQuery: String?,
		@RequestParam(required = false) sortDate: SortingType = SortingType.NONE,
		@RequestParam(required = false) sortName: SortingType = SortingType.NONE,
		pageable: Pageable,
	): Page<TournamentResponse> {
		val user = userRepository.findByNickname(auth.name)!!
		
		return tournamentRepository.findByCreatorId(user.id!!)
			.filterToPage(
				wantedState,
				wantedApprovedState,
				wantedParticipantType,
				wantedSportQuery,
				wantedTitleQuery,
				null,
				sortDate,
				sortName,
				pageable,
			)
	}
	
	/** Keeps tournaments matching `state`, `approvedState`, `participantType`, `sportQuery` and `titleQuery` and `peopleInTeam`, then pages them sorted by `sortDate` and `sortName` */
	private fun List<Tournament>.filterToPage(
		state: EventState?,
		approvedState: ApprovedState?,
		participantType: ParticipantType?,
		sportQuery: String?,
		titleQuery: String?,
		peopleInTeam: Int?,
		sortDate: SortingType,
		sortName: SortingType,
		pageable: Pageable,
	): Page<TournamentResponse> {
		val normalizedSportQuery =
			sportQuery?.trim()?.takeUnless { it.isBlank() }?.normalizedForSearch()
		val normalizedTitleQuery =
			titleQuery?.trim()?.takeUnless { it.isBlank() }?.normalizedForSearch()
		
		return filter {
			(state == null || it.state == state) &&
				(peopleInTeam == null || it.peopleInTeam == peopleInTeam) &&
				(approvedState == null || it.approvedState == approvedState) &&
				(participantType == null || it.participantType == participantType) &&
				(
					normalizedSportQuery == null ||
					it.sport.normalizedForSearch().contains(normalizedSportQuery)
				) &&
				(
					normalizedTitleQuery == null ||
						it.title.normalizedForSearch().contains(normalizedTitleQuery)
					)
		}
			.map { it.toResponse() }
			.toPage(
				sortingOrder(
					sortDate,
					TournamentResponse::startDate,
					sortName,
					TournamentResponse::title,
					schedulableOrder,
				),
				pageable,
			)
	}

	@GetMapping(ApiUrls.Tournament.GET_BY_ID)
	fun getById(@PathVariable("id") tournamentId: UUID): ResponseEntity<TournamentResponse> {
		val tournament = tournamentRepository.findById(tournamentId).orNotFound()
		
		return ResponseEntity.ok(tournament.toResponse())
	}
	
	@GetMapping(ApiUrls.Tournament.MATCHES)
	fun matches(@PathVariable id: UUID) =
		matchResponseBuilder.build(matchRepository.findByTournamentId(id))
	
	@PostMapping(ApiUrls.Tournament.CREATE)
	fun create(
		auth: Authentication,
		@Valid @RequestBody request: CreateTournamentRequest,
	): TournamentResponse {
		if (request.startDate.isAfter(request.endDate))
			throw BadRequestException("startDate must be before endDate")
		if ((request.participantType == ParticipantType.SOLO) != (request.peopleInTeam == null))
			throw BadRequestException("peopleInTeam must be set if participantType is TEAM")

		val creator = userRepository.findByNickname(auth.name)!!
		val tournament = Tournament(
			title = request.title,
			sport = request.sport,
			description = request.description?.trim()?.ifBlank { null },
			participantType = request.participantType,
			peopleInTeam = request.peopleInTeam,
			startDate = request.startDate,
			endDate = request.endDate,
			prize = request.prize,
			creator = creator,
		)

		return tournamentRepository.save(tournament).toResponse()
	}
	
	@PutMapping(ApiUrls.Tournament.START)
	fun start(
		auth: Authentication,
		@PathVariable("id") tournamentId: UUID,
	): ResponseEntity<Unit> {
		val tournament = tournamentRepository.findById(tournamentId).orNotFound()
		requireCreator(auth, tournament)
		if (tournament.approvedState != ApprovedState.APPROVED)
			throw BadRequestException("Tournament is not approved")
		if (tournament.state != EventState.NOT_STARTED)
			throw BadRequestException("Tournament already started")
		if (tournament.endDate.isBefore(LocalDateTime.now()))
			throw BadRequestException("Cannot start tournament after its end date")
		
		val approvedParticipants = participantRepository.findByTournamentId(tournamentId)
			.filter { it.approvedState == ApprovedState.APPROVED }
		if (approvedParticipants.isEmpty() || approvedParticipants.size % 2 != 0)
			throw BadRequestException("Requires even non-zero approved participants")
		
		tournament.startDate = LocalDateTime.now()
		tournament.state = EventState.ONGOING
		tournamentRepository.save(tournament)
		
		generateBracket(tournament, approvedParticipants)
		
		return ResponseEntity.ok().build()
	}
	
	private fun generateBracket(
		tournament: Tournament,
		approvedParticipants: List<Participant>,
	) {
		var competitors: List<Participant?> = approvedParticipants.shuffled()
		var round = 1
		
		while (competitors.size > 1) {
			/** Largest power of 2 <= teams */
			val activeCount = competitors.size.takeHighestOneBit()
			
			val teamsPlayingThisRound = competitors.take(activeCount)
			val teamsAutomaticallyProgressing = competitors.drop(activeCount)
			
			val winners = teamsPlayingThisRound.chunked(2).mapIndexed { index, pair ->
				val match = matchRepository.save(
					Match(
						state = EventState.NOT_STARTED,
						round = round,
						orderInRound = index + 1,
						startDate = null,
						endDate = null,
						tournament = tournament,
					),
				)
				attachCompetitor(match, pair[0])
				attachCompetitor(match, pair[1])
				
				/** No winner yet */
				null
			}
			
			competitors = winners + teamsAutomaticallyProgressing
			round++
		}
	}
	
	private fun attachCompetitor(
		match: Match,
		participant: Participant?,
	) {
		if (participant != null)
			matchParticipantRepository.save(MatchParticipant(match = match, participant = participant))
	}
	
	@PutMapping(ApiUrls.Tournament.CHANGE_DESCRIPTION)
	fun updateDescription(
		auth: Authentication,
		@PathVariable("id") tournamentId: UUID,
		@Valid @RequestBody request: UpdateDescriptionRequest,
	) {
		val tournament = tournamentRepository.findById(tournamentId).orNotFound()
		requireCreator(auth, tournament)
		
		tournament.description = request.description?.trim()?.ifBlank { null }
		tournamentRepository.save(tournament)
	}
	
	@PutMapping(ApiUrls.Tournament.CHANGE_PRIZE)
	fun updatePrize(
		auth: Authentication,
		@PathVariable("id") tournamentId: UUID,
		@Valid @RequestBody request: UpdatePrizeRequest,
	) {
		val tournament = tournamentRepository.findById(tournamentId).orNotFound()
		requireCreator(auth, tournament)

		tournament.prize = request.prize
		tournamentRepository.save(tournament)
	}
	
	@PutMapping(ApiUrls.Tournament.CHANGE_SCHEDULE)
	fun updateSchedule(
		auth: Authentication,
		@PathVariable id: UUID,
		@RequestBody request: UpdateScheduleRequest,
	) {
		val tournament = tournamentRepository.findById(id).orNotFound()
		requireCreator(auth, tournament)
		if (request.startDate.isAfter(request.endDate))
			throw BadRequestException("startDate must be before endDate")

		tournament.startDate = request.startDate
		tournament.endDate = request.endDate
		tournamentRepository.save(tournament)
	}
	
	@PutMapping(ApiUrls.Tournament.APPROVE)
	fun approve(@PathVariable id: UUID) {
		val tournament = tournamentRepository.findById(id).orNotFound()

		tournament.approvedState = ApprovedState.APPROVED
		tournamentRepository.save(tournament)
	}
	
	@PutMapping(ApiUrls.Tournament.REJECT)
	fun reject(@PathVariable id: UUID) {
		val tournament = tournamentRepository.findById(id).orNotFound()
		
		tournament.approvedState = ApprovedState.REJECTED
		tournamentRepository.save(tournament)
	}
	
	@DeleteMapping(ApiUrls.Tournament.DELETE)
	@Transactional
	fun delete(
		auth: Authentication,
		@PathVariable id: UUID,
	) {
		val tournament = tournamentRepository.findById(id).orNotFound()
		requireCreator(auth, tournament)
		
		val matches = matchRepository.findByTournamentId(id)
		val matchIds = matches.map { it.id!! }
		val participants = participantRepository.findByTournamentId(id)
		
		pointRepository.deleteAll(pointRepository.findByMatchParticipantMatchIdIn(matchIds))
		matchParticipantRepository.deleteAll(matchParticipantRepository.findByMatchIdIn(matchIds))
		matchRepository.deleteAll(matches)
		participantRepository.deleteAll(participants)
		tournamentRepository.delete(tournament)
	}
	
	private fun requireCreator(
		auth: Authentication,
		tournament: Tournament,
	) {
		if (tournament.creator.nickname != auth.name)
			throw AccessDeniedException("Requires being tournament creator")
	}
}
