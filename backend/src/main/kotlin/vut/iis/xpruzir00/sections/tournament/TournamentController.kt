package vut.iis.xpruzir00.sections.tournament

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import vut.iis.xpruzir00.config.ApiUrls
import vut.iis.xpruzir00.config.ApprovedState
import vut.iis.xpruzir00.config.isAdmin
import vut.iis.xpruzir00.sections.match.MatchRepository
import vut.iis.xpruzir00.sections.match.toResponse
import vut.iis.xpruzir00.sections.user.UserRepository
import java.util.UUID

@RestController
class TournamentController(
	private val tournamentRepository: TournamentRepository,
	private val matchRepository: MatchRepository,
	private val userRepository: UserRepository,
) {
	@GetMapping(ApiUrls.Tournament.GET_ALL)
	fun getAll(): List<TournamentResponse> = tournamentRepository.findAll().map { it.toResponse() }
	
	@GetMapping(ApiUrls.Tournament.GET_BY_ID)
	fun getById(@PathVariable id: UUID): ResponseEntity<TournamentResponse> {
		val tournament = tournamentRepository.findById(id).orElse(null)
			?: return ResponseEntity.notFound().build()
		
		return ResponseEntity.ok(tournament.toResponse())
	}
	
	@GetMapping(ApiUrls.Tournament.MATCHES)
	fun matches(@PathVariable id: UUID) =
		matchRepository.findByTournamentId(id).map { it.toResponse() }
	
	@PostMapping(ApiUrls.Tournament.CREATE)
	fun create(
		auth: Authentication,
		@RequestBody request: CreateTournamentRequest,
	): TournamentResponse {
		val creator = userRepository.findByNickname(auth.name)!!
		val tournament = Tournament(
			sport = request.sport,
			description = request.description,
			participantType = request.participantType,
			startDate = request.startDate,
			endDate = request.endDate,
			prize = request.prize,
			creator = creator,
		)
		
		return tournamentRepository.save(tournament).toResponse()
	}
	
	@PostMapping(ApiUrls.Tournament.GENERATE_MATCHES)
	fun generateMatches(@PathVariable id: UUID): ResponseEntity<Unit> {
		// TODO: bracket generation - round 1 drawn at random among approved participants,
		//  later rounds built from previous round's winners
		return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build()
	}
	
	@PutMapping(ApiUrls.Tournament.CHANGE_DESCRIPTION)
	fun updateDescription(
		auth: Authentication,
		@PathVariable tournamentId: UUID,
		@RequestBody request: UpdateDescriptionRequest,
	): ResponseEntity<Unit> {
		val tournament = tournamentRepository.findById(tournamentId).orElse(null)
			?: return ResponseEntity.notFound().build()
		requireCreator(auth, tournament)
		
		tournament.description = request.description
		tournamentRepository.save(tournament)
		
		return ResponseEntity.ok().build()
	}
	
	@PutMapping(ApiUrls.Tournament.CHANGE_PRIZE)
	fun updatePrize(
		auth: Authentication,
		@PathVariable tournamentId: UUID,
		@RequestBody request: UpdatePrizeRequest,
	): ResponseEntity<Unit> {
		val tournament = tournamentRepository.findById(tournamentId).orElse(null)
			?: return ResponseEntity.notFound().build()
		requireCreator(auth, tournament)
		
		tournament.prize = request.prize
		tournamentRepository.save(tournament)
		
		return ResponseEntity.ok().build()
	}
	
	@PutMapping(ApiUrls.Tournament.CHANGE_SCHEDULE)
	fun updateSchedule(
		auth: Authentication,
		@PathVariable id: UUID,
		@RequestBody request: UpdateScheduleRequest,
	): ResponseEntity<Unit> {
		val tournament = tournamentRepository.findById(id).orElse(null)
			?: return ResponseEntity.notFound().build()
		requireCreator(auth, tournament)
		
		tournament.startDate = request.startDate
		tournament.endDate = request.endDate
		tournamentRepository.save(tournament)
		
		return ResponseEntity.ok().build()
	}
	
	@PutMapping(ApiUrls.Tournament.APPROVE)
	fun approve(@PathVariable id: UUID): ResponseEntity<Unit> {
		val tournament = tournamentRepository.findById(id).orElse(null)
			?: return ResponseEntity.notFound().build()
		
		tournament.approvedState = ApprovedState.APPROVED
		tournamentRepository.save(tournament)
		
		return ResponseEntity.ok().build()
	}
	//TODO: also reject
	
	@DeleteMapping(ApiUrls.Tournament.DELETE)
	fun delete(
		auth: Authentication,
		@PathVariable id: UUID,
	): ResponseEntity<Unit> {
		val tournament = tournamentRepository.findById(id).orElse(null)
			?: return ResponseEntity.notFound().build()
		if (!auth.isAdmin() && tournament.creator.nickname != auth.name) {
			throw AccessDeniedException("Requires being tournament creator or ADMIN")
		}
		
		tournamentRepository.delete(tournament)
		//TODO: cascading? also delete its matches, points, etc. ; i would even remove this endpoint as not needed
		
		return ResponseEntity.ok().build()
	}
	
	private fun requireCreator(
		auth: Authentication,
		tournament: Tournament,
	) {
		if (tournament.creator.nickname != auth.name)
			throw AccessDeniedException("Requires being tournament creator")
	}
}

//TODO: getAllOngoing
