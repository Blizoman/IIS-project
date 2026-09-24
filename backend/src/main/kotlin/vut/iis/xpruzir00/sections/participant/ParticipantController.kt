package vut.iis.xpruzir00.sections.participant

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import vut.iis.xpruzir00.config.ApiUrls
import vut.iis.xpruzir00.config.ApprovedState
import vut.iis.xpruzir00.sections.teammember.TeamMemberRepository
import vut.iis.xpruzir00.sections.tournament.ParticipantType
import vut.iis.xpruzir00.sections.tournament.TournamentRepository
import vut.iis.xpruzir00.sections.user.UserRepository
import java.util.UUID

@RestController
class ParticipantController(
	private val participantRepository: ParticipantRepository,
	private val tournamentRepository: TournamentRepository,
	private val teamMemberRepository: TeamMemberRepository,
	private val userRepository: UserRepository,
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
		val tournament = tournamentRepository.findById(id).orElse(null)
			?: return ResponseEntity.notFound().build()
		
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
				
				if (!membership.isLeader) throw AccessDeniedException("Requires being team admin of registering team")
				
				Participant(tournament = tournament, team = membership.team)
			} else {
				if (tournament.participantType != ParticipantType.SOLO)
					throw ResponseStatusException(
						HttpStatus.BAD_REQUEST,
						"Cannot register solo to team tournament",
					)
				
				Participant(tournament = tournament, user = user)
			}
		
		return ResponseEntity.ok(participantRepository.save(participant).toResponse())
	}
	
	@PutMapping(ApiUrls.Participant.APPROVE)
	fun approve(
		auth: Authentication,
		@PathVariable id: UUID,
	): ResponseEntity<Unit> {
		val participant = participantRepository.findById(id).orElse(null)
			?: return ResponseEntity.notFound().build()
		requireTournamentCreator(auth, participant)
		
		participant.approvedState = ApprovedState.APPROVED
		participantRepository.save(participant)
		
		return ResponseEntity.ok().build()
	}
	
	@PutMapping(ApiUrls.Participant.REJECT)
	fun reject(
		auth: Authentication,
		@PathVariable id: UUID,
	): ResponseEntity<Unit> {
		val participant = participantRepository.findById(id).orElse(null)
			?: return ResponseEntity.notFound().build()
		requireTournamentCreator(auth, participant)

		participant.approvedState = ApprovedState.REJECTED
		participantRepository.save(participant)

		return ResponseEntity.ok().build()
	}

	private fun requireTournamentCreator(
		auth: Authentication,
		participant: Participant,
	) {
		if (participant.tournament.creator.nickname != auth.name)
			throw AccessDeniedException("Requires being tournament creator")
	}
}

//TODO: disqualify -> change last match's points to be 3-0 for other one.
