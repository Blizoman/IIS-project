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
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import vut.iis.xpruzir00.endpointsConfig.ApiUrls
import vut.iis.xpruzir00.erroring.BadRequestException
import vut.iis.xpruzir00.sections.matchparticipant.MatchParticipantId
import vut.iis.xpruzir00.sections.matchparticipant.MatchParticipantRepository
import vut.iis.xpruzir00.sections.tournament.Tournament
import vut.iis.xpruzir00.sections.user.UserRepository
import vut.iis.xpruzir00.security.orNotFound
import vut.iis.xpruzir00.states.EventState
import java.util.UUID

@RestController
class PointController(
	private val pointRepository: PointRepository,
	private val matchParticipantRepository: MatchParticipantRepository,
	private val userRepository: UserRepository,
) {
	@GetMapping(ApiUrls.Point.ALL_POINTS)
	fun getAllPoints(@PathVariable("id") matchId: UUID): List<PointResponse> =
		pointRepository.findByMatchParticipantMatchId(matchId).map { it.toResponse() }
	
	@PostMapping(ApiUrls.Point.CREATE)
	fun create(
		auth: Authentication,
		@PathVariable("id") matchId: UUID,
		@Valid @RequestBody request: CreatePointRequest,
	): ResponseEntity<PointResponse> {
		val matchParticipant = matchParticipantRepository
			.findById(MatchParticipantId(matchId = matchId, participantId = request.participantId))
			.orNotFound()
		
		requireTournamentCreator(auth, matchParticipant.match.tournament)
		if (matchParticipant.match.state != EventState.ONGOING)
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
		if (point.matchParticipant.match.state != EventState.ONGOING)
			throw BadRequestException("Can only delete points while match is ONGOING")

		pointRepository.delete(point)
	}
	
	@GetMapping(ApiUrls.Point.TEAM_SCORE)
	fun teamScore(
		@PathVariable id: UUID,
		@RequestParam(required = false) tournamentId: UUID?,
		@RequestParam(required = false) matchId: UUID?,
	): Int = pointRepository.findByMatchParticipantParticipantTeamId(id)
		.filterByScope(tournamentId, matchId)
		.sumOf { it.value }
	
	@GetMapping(ApiUrls.Point.TEAM_POINTS)
	fun teamPoints(
		@PathVariable id: UUID,
		@RequestParam(required = false) tournamentId: UUID?,
	): List<PointResponse> = pointRepository.findByMatchParticipantParticipantTeamId(id)
		.filterByScope(tournamentId, null)
		.sortedBy { it.dateTime }
		.map { it.toResponse() }
	
	@GetMapping(ApiUrls.Point.USER_RECORDED)
	fun userRecordedScore(
		@PathVariable id: UUID,
		@RequestParam(required = false) tournamentId: UUID?,
		@RequestParam(required = false) matchId: UUID?,
	): Int = pointRepository.findByScoredById(id)
		.filterByScope(tournamentId, matchId)
		.sumOf { it.value }
	
	private fun List<Point>.filterByScope(
		tournamentId: UUID?,
		matchId: UUID?,
	): List<Point> = this
		.filter { tournamentId == null || it.matchParticipant.match.tournament.id == tournamentId }
		.filter { matchId == null || it.matchParticipant.match.id == matchId }

	private fun requireTournamentCreator(
		auth: Authentication,
		tournament: Tournament,
	) {
		if (tournament.creator.nickname != auth.name)
			throw AccessDeniedException("Requires being tournament creator")
	}
}
