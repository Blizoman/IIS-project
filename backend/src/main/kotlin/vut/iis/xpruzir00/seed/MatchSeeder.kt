package vut.iis.xpruzir00.seed

import org.springframework.stereotype.Component
import vut.iis.xpruzir00.sections.match.Match
import vut.iis.xpruzir00.sections.match.MatchController
import vut.iis.xpruzir00.sections.match.MatchRepository
import vut.iis.xpruzir00.sections.matchparticipant.MatchParticipantRepository
import vut.iis.xpruzir00.sections.participant.Participant
import vut.iis.xpruzir00.sections.point.CreatePointRequest
import vut.iis.xpruzir00.sections.point.PointController
import vut.iis.xpruzir00.sections.teammember.TeamMemberRepository
import vut.iis.xpruzir00.states.EventState
import java.time.LocalDateTime
import java.util.UUID

@Component
class MatchSeeder(
	private val matchController: MatchController,
	private val pointController: PointController,
	private val matchRepository: MatchRepository,
	private val matchParticipantRepository: MatchParticipantRepository,
	private val teamMemberRepository: TeamMemberRepository,
) {
	/** First participant (of [candidateIds]) whose current match already has a real opponent */
	fun findDisqualifiable(candidateIds: List<UUID>): UUID? =
		candidateIds.firstOrNull { participantId ->
		val latest = matchParticipantRepository.findByParticipantId(participantId).maxByOrNull {
			it.match.round
		}
		latest != null && matchParticipantRepository.findByMatchId(latest.match.id!!).size == 2
	}

	/** Plays every playable match, round by round, until the tournament is fully finished */
	fun playToCompletion(
		tournamentId: UUID,
		creatorNickname: String,
	) {
		var wave = playable(tournamentId)
		while (wave.isNotEmpty()) {
			wave.forEach { playToEnd(it, creatorNickname) }
			wave = playable(tournamentId)
		}
	}

	/** Plays [wavesToFinish] rounds fully, then starts and scores one extra match without ending it */
	fun playPartially(
		tournamentId: UUID,
		creatorNickname: String,
		wavesToFinish: Int,
	) {
		repeat(wavesToFinish) {
			val wave = playable(tournamentId)
			if (wave.isEmpty()) return
			wave.forEach { playToEnd(it, creatorNickname) }
		}
		playable(tournamentId).firstOrNull()?.let { startAndScore(it, creatorNickname) }
	}

	private fun playable(tournamentId: UUID): List<Match> =
		matchRepository.findByTournamentId(tournamentId)
			.filter { it.state == EventState.NOT_STARTED }
			.filter { matchParticipantRepository.findByMatchId(it.id!!).size == 2 }

	private fun playToEnd(
		match: Match,
		creatorNickname: String,
	) {
		val matchId = match.id!!
		matchController.startMatch(authAs(creatorNickname), matchId)

		val (mp1, mp2) = matchParticipantRepository.findByMatchId(matchId)
		val (winnerMp, loserMp) = if (seedRandom.nextBoolean()) mp1 to mp2 else mp2 to mp1
		val winnerScore = seedRandom.nextInt(2, 6)
		val loserScore = seedRandom.nextInt(0, winnerScore)

		scorePoints(matchId, winnerMp.participant, winnerScore, creatorNickname)
		scorePoints(matchId, loserMp.participant, loserScore, creatorNickname)

		matchController.endMatch(authAs(creatorNickname), matchId)
		backdate(matchId, finished = true)
	}

	private fun startAndScore(
		match: Match,
		creatorNickname: String,
	) {
		val matchId = match.id!!
		matchController.startMatch(authAs(creatorNickname), matchId)
		backdate(matchId, finished = false)
		val mp = matchParticipantRepository.findByMatchId(matchId).first()
		scorePoints(matchId, mp.participant, seedRandom.nextInt(1, 4), creatorNickname)
	}

	/** Moves `startDate` of match [matchId] to random past time and sets `endDate` after it if [finished] */
	private fun backdate(
		matchId: UUID,
		finished: Boolean,
	) {
		val match = matchRepository.findById(matchId).get()
		val start = LocalDateTime.now().minusMinutes(seedRandom.nextLong(100, 4320))
		match.startDate = start
		if (finished) match.endDate = start.plusMinutes(seedRandom.nextLong(15, 90))
		matchRepository.save(match)
	}

	private fun scorePoints(
		matchId: UUID,
		participant: Participant,
		total: Int,
		creatorNickname: String,
	) {
		var remaining = total
		while (remaining > 0) {
			val value = if (remaining == 1) 1 else seedRandom.nextInt(1, remaining + 1)
			pointController.create(
				authAs(creatorNickname),
				matchId,
				CreatePointRequest(
					participantId = participant.id!!,
					value = value,
					scorerId = scorerOf(participant).id!!,
				),
			)
			remaining -= value
		}
	}

	/** Solo participant's user or random member of participant's team */
	private fun scorerOf(participant: Participant) =
		participant.user ?: teamMemberRepository.findByTeamId(participant.team!!.id!!)
			.random(seedRandom).user
}
