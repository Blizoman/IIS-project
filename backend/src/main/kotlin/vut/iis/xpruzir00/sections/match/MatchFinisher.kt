package vut.iis.xpruzir00.sections.match

import org.springframework.stereotype.Component
import vut.iis.xpruzir00.erroring.BadRequestException
import vut.iis.xpruzir00.sections.matchparticipant.MatchParticipant
import vut.iis.xpruzir00.sections.matchparticipant.MatchParticipantRepository
import vut.iis.xpruzir00.sections.participant.Participant
import vut.iis.xpruzir00.sections.participant.ParticipantRepository
import vut.iis.xpruzir00.sections.point.Point
import vut.iis.xpruzir00.sections.point.PointRepository
import vut.iis.xpruzir00.sections.team.TeamRepository
import vut.iis.xpruzir00.sections.teammember.TeamMemberRepository
import vut.iis.xpruzir00.sections.tournament.ParticipantType
import vut.iis.xpruzir00.sections.tournament.TournamentRepository
import vut.iis.xpruzir00.sections.user.User
import vut.iis.xpruzir00.states.EventState
import java.time.LocalDateTime
import java.util.UUID

@Component
class MatchFinisher(
	private val matchRepository: MatchRepository,
	private val matchParticipantRepository: MatchParticipantRepository,
	private val participantRepository: ParticipantRepository,
	private val pointRepository: PointRepository,
	private val tournamentRepository: TournamentRepository,
	private val teamMemberRepository: TeamMemberRepository,
	private val teamRepository: TeamRepository,
) {
	fun disqualify(participant: Participant) {
		if (participant.disqualified) throw BadRequestException("Participant already disqualified")

		val latestMatchParticipant = matchParticipantRepository.findByParticipantId(participant.id!!)
			.maxByOrNull { it.match.round }
			?: throw BadRequestException("Participant has no matches yet")
		val match = latestMatchParticipant.match
		val winner = matchParticipantRepository.findByMatchId(match.id!!)
			.firstOrNull { it.participant.id != participant.id }
			?.participant
			?: throw BadRequestException("Opponent of participant is not decided yet")

		finishWithForcedResult(match, winner)
		participant.disqualified = true
		participantRepository.save(participant)
	}
	
	fun finishWithForcedResult(
		match: Match,
		winner: Participant,
	) {
		val winnerMp = matchParticipantRepository.findByMatchId(match.id!!)
			.first { it.participant.id == winner.id }
		
		val winnerScorer: User =
			when (match.tournament.participantType) {
				ParticipantType.SOLO -> winner.user!!
				ParticipantType.TEAM ->
					teamMemberRepository.findByTeamId(winner.team!!.id!!).first { it.isLeader }.user
			}
		
		pointRepository.deleteAll(pointRepository.findByMatchParticipantMatchId(match.id!!))
		pointRepository.save(Point(value = 3, matchParticipant = winnerMp, scoredBy = winnerScorer))
		
		match.state = EventState.FINISHED
		match.startDate = match.startDate ?: LocalDateTime.now()
		match.endDate = LocalDateTime.now()
		matchRepository.save(match)
		
		advanceOrEndTournament(match, winner)
	}
	
	fun advanceOrEndTournament(
		match: Match,
		winner: Participant,
	) {
		val tournamentId = match.tournament.id!!
		val maxRound = matchRepository.findByTournamentId(tournamentId).maxOf { it.round }
		if (match.round == maxRound) {
			val tournament = match.tournament
			tournament.state = EventState.FINISHED
			tournament.endDate = LocalDateTime.now()
			tournamentRepository.save(tournament)
			deactivateTeams(tournamentId)
			return
		}
		
		val nextOrder = (match.orderInRound + 1) / 2
		val nextMatch = matchRepository.findByTournamentIdAndRoundAndOrderInRound(
			tournamentId = tournamentId,
			round = match.round + 1,
			orderInRound = nextOrder,
		)!!
		
		matchParticipantRepository.save(MatchParticipant(match = nextMatch, participant = winner))
	}

	/** Deactivates teams of all participants of tournament `tournamentId` */
	private fun deactivateTeams(tournamentId: UUID) {
		val teams = participantRepository.findByTournamentId(tournamentId).mapNotNull { it.team }
		teams.forEach { it.isActive = false }
		teamRepository.saveAll(teams)
	}
}
