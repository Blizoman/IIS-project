package vut.iis.xpruzir00.sections.match

import org.springframework.http.ResponseEntity
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import vut.iis.xpruzir00.config.ApiUrls
import vut.iis.xpruzir00.config.BadRequestException
import vut.iis.xpruzir00.config.orNotFound
import vut.iis.xpruzir00.sections.matchparticipant.MatchParticipantRepository
import vut.iis.xpruzir00.sections.participant.ParticipantRepository
import vut.iis.xpruzir00.sections.point.PointRepository
import vut.iis.xpruzir00.sections.teammember.TeamMemberRepository
import vut.iis.xpruzir00.sections.user.UserRepository
import java.util.UUID

@RestController
class MatchController(
	private val matchRepository: MatchRepository,
	private val participantRepository: ParticipantRepository,
	private val matchParticipantRepository: MatchParticipantRepository,
	private val teamMemberRepository: TeamMemberRepository,
	private val userRepository: UserRepository,
	private val pointRepository: PointRepository,
) {
	@GetMapping(ApiUrls.Match.GET_BY_ID)
	fun getOne(@PathVariable id: UUID): ResponseEntity<MatchResponse> {
		val match = matchRepository.findById(id).orNotFound()
		
		return ResponseEntity.ok(match.toResponse())
	}
	
	@GetMapping(ApiUrls.Match.PARTICIPANTS)
	fun participants(@PathVariable id: UUID): List<MatchParticipantResponse> =
		matchParticipantRepository.findByMatchId(id).map {
			MatchParticipantResponse(
				participantId = it.participant.id!!,
				displayName =
					it.participant.team?.name
						?: it.participant.user?.nickname
						?: throw IllegalStateException("Name required"),
			)
		}
	
	@GetMapping(ApiUrls.Match.MINE)
	fun mine(auth: Authentication): List<MatchResponse> {
		val user = userRepository.findByNickname(auth.name)!!
		
		val teamIds = teamMemberRepository.findByUserId(user.id!!)
			.filter { it.isActive }
			.map { it.team.id!! }
		val participantIds = (
			participantRepository.findByUserId(user.id!!) +
				participantRepository.findByTeamIdIn(teamIds)
			)
			.map { it.id!! }
		val matchIds = matchParticipantRepository.findByParticipantIdIn(participantIds)
			.map { it.match.id!! }
			.distinct()
		
		return matchRepository.findAllById(matchIds).map { it.toResponse() }
	}
	
	@PutMapping(ApiUrls.Match.STATE)
	fun updateState(
		auth: Authentication,
		@PathVariable id: UUID,
		@RequestBody request: UpdateMatchStateRequest,
	) {
		val match = matchRepository.findById(id).orNotFound()
		requireTournamentCreator(auth, match)
		if (match.state == MatchState.FINISHED && request.state != MatchState.FINISHED)
			throw BadRequestException("Cannot change state of finished match")
		if (
			request.state == MatchState.NOT_STARTED &&
			pointRepository.existsByMatchParticipantMatchId(id)
		) throw BadRequestException("Cannot set match back to not started once points were scored")

		match.state = request.state
		matchRepository.save(match)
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
		if (match.tournament.creator.nickname != auth.name) {
			throw AccessDeniedException("Requires being tournament creator")
		}
	}
}
