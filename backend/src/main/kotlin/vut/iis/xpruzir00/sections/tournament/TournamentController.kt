package vut.iis.xpruzir00.sections.tournament

import jakarta.validation.Valid
import org.springframework.http.HttpStatus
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
import org.springframework.web.bind.annotation.RestController
import vut.iis.xpruzir00.config.ApiUrls
import vut.iis.xpruzir00.config.ApprovedState
import vut.iis.xpruzir00.config.BadRequestException
import vut.iis.xpruzir00.config.isAdmin
import vut.iis.xpruzir00.config.orNotFound
import vut.iis.xpruzir00.sections.match.MatchRepository
import vut.iis.xpruzir00.sections.match.toResponse
import vut.iis.xpruzir00.sections.matchparticipant.MatchParticipantRepository
import vut.iis.xpruzir00.sections.participant.ParticipantRepository
import vut.iis.xpruzir00.sections.point.PointRepository
import vut.iis.xpruzir00.sections.user.UserRepository
import java.util.UUID

@RestController
class TournamentController(
	private val tournamentRepository: TournamentRepository,
	private val matchRepository: MatchRepository,
	private val participantRepository: ParticipantRepository,
	private val matchParticipantRepository: MatchParticipantRepository,
	private val pointRepository: PointRepository,
	private val userRepository: UserRepository,
) {
	@GetMapping(ApiUrls.Tournament.GET_ALL)
	fun getAll(): List<TournamentResponse> = tournamentRepository.findAll().map { it.toResponse() }
	
	@GetMapping(ApiUrls.Tournament.GET_BY_ID)
	fun getById(@PathVariable id: UUID): ResponseEntity<TournamentResponse> {
		val tournament = tournamentRepository.findById(id).orNotFound()
		
		return ResponseEntity.ok(tournament.toResponse())
	}
	
	@GetMapping(ApiUrls.Tournament.MATCHES)
	fun matches(@PathVariable id: UUID) =
		matchRepository.findByTournamentId(id).map { it.toResponse() }
	
	@PostMapping(ApiUrls.Tournament.CREATE)
	fun create(
		auth: Authentication,
		@Valid @RequestBody request: CreateTournamentRequest,
	): TournamentResponse {
		if (request.startDate.isAfter(request.endDate))
			throw BadRequestException("startDate must be before endDate")

		val creator = userRepository.findByNickname(auth.name)!!
		val tournament = Tournament(
			sport = request.sport,
			description = request.description?.trim()?.ifBlank { null },
			participantType = request.participantType,
			startDate = request.startDate,
			endDate = request.endDate,
			prize = request.prize,
			creator = creator,
		)
		
		return tournamentRepository.save(tournament).toResponse()
	}
	
	@PostMapping(ApiUrls.Tournament.GENERATE_MATCHES)
	fun generateMatches(@PathVariable tournamentId: UUID): ResponseEntity<Unit> {
		// TODO: bracket generation
		return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build()
	}
	
	@PutMapping(ApiUrls.Tournament.CHANGE_DESCRIPTION)
	fun updateDescription(
		auth: Authentication,
		@PathVariable tournamentId: UUID,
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
		@PathVariable tournamentId: UUID,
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
		if (!auth.isAdmin() && tournament.creator.nickname != auth.name) 
			throw AccessDeniedException("Requires being tournament creator or ADMIN")
		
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
