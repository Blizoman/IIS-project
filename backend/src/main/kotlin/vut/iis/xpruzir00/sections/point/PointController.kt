package vut.iis.xpruzir00.sections.point

import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import vut.iis.xpruzir00.config.ApiUrls
import vut.iis.xpruzir00.config.BadRequestException
import vut.iis.xpruzir00.config.orNotFound
import vut.iis.xpruzir00.sections.match.MatchState
import vut.iis.xpruzir00.sections.matchparticipant.MatchParticipantId
import vut.iis.xpruzir00.sections.matchparticipant.MatchParticipantRepository
import vut.iis.xpruzir00.sections.tournament.Tournament
import vut.iis.xpruzir00.sections.user.UserRepository
import java.util.UUID

@RestController
class PointController(
	private val pointRepository: PointRepository,
	private val matchParticipantRepository: MatchParticipantRepository,
	private val userRepository: UserRepository,
) {
	@GetMapping(ApiUrls.Point.ALL_POINTS)
	fun getAllPoints(@PathVariable id: UUID): List<PointResponse> =
		pointRepository.findByMatchParticipantMatchId(id).map { it.toResponse() }
	
	@PostMapping(ApiUrls.Point.CREATE)
	fun create(
		auth: Authentication,
		@PathVariable matchId: UUID,
		@Valid @RequestBody request: CreatePointRequest,
	): ResponseEntity<PointResponse> {
		val matchParticipant = matchParticipantRepository
			.findById(MatchParticipantId(matchId = matchId, participantId = request.participantId))
			.orNotFound()
		requireTournamentCreator(auth, matchParticipant.match.tournament)
		if (matchParticipant.match.state != MatchState.PLAYING)
			throw BadRequestException("Can only score points while match is ongoing")

		val scoredBy = userRepository.findById(request.scorerId).orNotFound()
		val point = pointRepository.save(
			Point(
				value = request.value,
				matchParticipant = matchParticipant,
				scoredBy = scoredBy,
			),
		)
		
		return ResponseEntity.ok(point.toResponse())
	}
	
	@DeleteMapping(ApiUrls.Point.DELETE)
	fun delete(
		auth: Authentication,
		@PathVariable id: UUID,
	) {
		val point = pointRepository.findById(id).orNotFound()
		requireTournamentCreator(auth, point.matchParticipant.match.tournament)

		pointRepository.delete(point)
	}
	
	private fun requireTournamentCreator(
		auth: Authentication,
		tournament: Tournament,
	) {
		if (tournament.creator.nickname != auth.name)
			throw AccessDeniedException("Requires being tournament creator")
	}
}
