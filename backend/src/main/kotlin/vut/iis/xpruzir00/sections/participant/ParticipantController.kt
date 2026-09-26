package vut.iis.xpruzir00.sections.participant

import org.springframework.dao.DataIntegrityViolationException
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
import org.springframework.web.server.ResponseStatusException
import vut.iis.xpruzir00.endpointsConfig.ApiUrls
import vut.iis.xpruzir00.erroring.BadRequestException
import vut.iis.xpruzir00.sections.match.MatchFinisher
import vut.iis.xpruzir00.sections.teammember.TeamMemberRepository
import vut.iis.xpruzir00.sections.tournament.ParticipantType
import vut.iis.xpruzir00.sections.tournament.Tournament
import vut.iis.xpruzir00.sections.tournament.TournamentRepository
import vut.iis.xpruzir00.sections.user.UserRepository
import vut.iis.xpruzir00.security.orNotFound
import vut.iis.xpruzir00.states.ApprovedState
import java.time.LocalDateTime
import java.util.UUID

@RestController
class ParticipantController(
	private val participantRepository: ParticipantRepository,
	private val tournamentRepository: TournamentRepository,
	private val teamMemberRepository: TeamMemberRepository,
	private val userRepository: UserRepository,
	private val matchFinisher: MatchFinisher,
) {
	@GetMapping(ApiUrls.Participant.GET_ALL)
	fun getAll(@PathVariable id: UUID): List<ParticipantResponse> =
		participantRepository.findByTournamentId(id).map { it.toResponse() }

	@PostMapping(ApiUrls.Participant.ADD)
	fun add(
		auth: Authentication,
		@PathVariable id: UUID,
		@RequestBody(required = false) teamRequest: AddParticipantRequest?,
	): ResponseEntity<ParticipantResponse> {
		val user = userRepository.findByNickname(auth.name)!!
		val tournament = tournamentRepository.findById(id).orNotFound()
		requireBeforeStart(tournament)

		val participant =
			if (teamRequest != null) {
				if (tournament.participantType != ParticipantType.TEAM)
					throw ResponseStatusException(
						HttpStatus.BAD_REQUEST,
						"Cannot register team to solo tournament",
					)

				val membership =
					teamMemberRepository.findByTeamIdAndUserId(teamRequest.teamId, user.id!!)
						?: throw AccessDeniedException("Not member of registering team")
				
				if (!membership.isLeader)
					throw AccessDeniedException("Requires being team admin of registering team")
				
				if (participantRepository.existsByTeamId(teamRequest.teamId))
					throw BadRequestException("Team already registered to tournament before")
				
				if (!membership.team.isActive)
					throw BadRequestException("Team is not active anymore")
				
				val memberCount = teamMemberRepository.findByTeamId(teamRequest.teamId).size
				if (memberCount != tournament.peopleInTeam)
					throw BadRequestException(
						"Team must have exactly ${tournament.peopleInTeam} members but has $memberCount",
					)

				Participant(tournament = tournament, team = membership.team)
			} else {
				if (tournament.participantType != ParticipantType.SOLO)
					throw ResponseStatusException(
						HttpStatus.BAD_REQUEST,
						"Cannot register solo to team tournament",
					)

				Participant(tournament = tournament, user = user)
			}

		return try {
			ResponseEntity.ok(participantRepository.save(participant).toResponse())
		} catch (_: DataIntegrityViolationException) {
			ResponseEntity.status(HttpStatus.CONFLICT).build()
		}
	}

	@PutMapping(ApiUrls.Participant.APPROVE)
	fun approve(
		auth: Authentication,
		@PathVariable id: UUID,
	) {
		val participant = participantRepository.findById(id).orNotFound()
		requireTournamentCreator(auth, participant)
		requireBeforeStart(participant.tournament)

		participant.approvedState = ApprovedState.APPROVED
		participantRepository.save(participant)
	}

	@PutMapping(ApiUrls.Participant.REJECT)
	fun reject(
		auth: Authentication,
		@PathVariable id: UUID,
	) {
		val participant = participantRepository.findById(id).orNotFound()
		requireTournamentCreator(auth, participant)
		requireBeforeStart(participant.tournament)

		participant.approvedState = ApprovedState.REJECTED
		participantRepository.save(participant)
	}
	
	@DeleteMapping(ApiUrls.Participant.DELETE)
	fun delete(
		auth: Authentication,
		@PathVariable id: UUID,
	) {
		val participant = participantRepository.findById(id).orNotFound()
		requireTournamentCreator(auth, participant)
		requireBeforeStart(participant.tournament)
		
		participantRepository.delete(participant)
	}
	
	@PutMapping(ApiUrls.Participant.DISQUALIFY)
	fun disqualify(
		auth: Authentication,
		@PathVariable id: UUID,
	) {
		val participant = participantRepository.findById(id).orNotFound()
		requireTournamentCreator(auth, participant)
		
		matchFinisher.disqualify(participant)
	}

	private fun requireTournamentCreator(
		auth: Authentication,
		participant: Participant,
	) {
		if (participant.tournament.creator.nickname != auth.name)
			throw AccessDeniedException("Requires being tournament creator")
	}
	
	private fun requireBeforeStart(tournament: Tournament) {
		if (!LocalDateTime.now().isBefore(tournament.startDate))
			throw BadRequestException("Only allowed before tournament start")
	}
}
