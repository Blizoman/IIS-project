package vut.iis.xpruzir00.seed

import org.springframework.stereotype.Component
import vut.iis.xpruzir00.sections.match.Match
import vut.iis.xpruzir00.sections.match.MatchController
import vut.iis.xpruzir00.sections.match.MatchRepository
import vut.iis.xpruzir00.sections.matchparticipant.MatchParticipantRepository
import vut.iis.xpruzir00.sections.point.CreatePointRequest
import vut.iis.xpruzir00.sections.point.PointController
import vut.iis.xpruzir00.sections.user.User
import vut.iis.xpruzir00.states.EventState
import java.time.LocalDateTime
import java.util.UUID

@Component
class MatchSeeder(
	private val matchController: MatchController,
	private val pointController: PointController,
	private val matchRepository: MatchRepository,
	private val matchParticipantRepository: MatchParticipantRepository,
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
		scorers: List<User>,
	) {
		var wave = playable(tournamentId)
		while (wave.isNotEmpty()) {
			wave.forEach { playToEnd(it, creatorNickname, scorers) }
			wave = playable(tournamentId)
		}
	}

	/** Plays [wavesToFinish] rounds fully, then starts and scores one extra match without ending it */
	fun playPartially(
		tournamentId: UUID,
		creatorNickname: String,
		scorers: List<User>,
		wavesToFinish: Int,
	) {
		repeat(wavesToFinish) {
			val wave = playable(tournamentId)
			if (wave.isEmpty()) return
			wave.forEach { playToEnd(it, creatorNickname, scorers) }
		}
		playable(tournamentId).firstOrNull()?.let { startAndScore(it, creatorNickname, scorers) }
	}

	private fun playable(tournamentId: UUID): List<Match> =
		matchRepository.findByTournamentId(tournamentId)
			.filter { it.state == EventState.NOT_STARTED }
			.filter { matchParticipantRepository.findByMatchId(it.id!!).size == 2 }

	private fun playToEnd(
		match: Match,
		creatorNickname: String,
		scorers: List<User>,
	) {
		val matchId = match.id!!
		matchController.startMatch(authAs(creatorNickname), matchId)

		val (mp1, mp2) = matchParticipantRepository.findByMatchId(matchId)
		val (winnerMp, loserMp) = if (seedRandom.nextBoolean()) mp1 to mp2 else mp2 to mp1
		val winnerScore = seedRandom.nextInt(2, 6)
		val loserScore = seedRandom.nextInt(0, winnerScore)

		scorePoints(matchId, winnerMp.participant.id!!, winnerScore, scorers, creatorNickname)
		scorePoints(matchId, loserMp.participant.id!!, loserScore, scorers, creatorNickname)

		matchController.endMatch(authAs(creatorNickname), matchId)
		backdate(matchId, finished = true)
	}

	private fun startAndScore(
		match: Match,
		creatorNickname: String,
		scorers: List<User>,
	) {
		val matchId = match.id!!
		matchController.startMatch(authAs(creatorNickname), matchId)
		backdate(matchId, finished = false)
		val mp = matchParticipantRepository.findByMatchId(matchId).first()
		scorePoints(matchId, mp.participant.id!!, seedRandom.nextInt(1, 4), scorers, creatorNickname)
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
		participantId: UUID,
		total: Int,
		scorers: List<User>,
		creatorNickname: String,
	) {
		var remaining = total
		while (remaining > 0) {
			val value = if (remaining == 1) 1 else seedRandom.nextInt(1, remaining + 1)
			pointController.create(
				authAs(creatorNickname),
				matchId,
				CreatePointRequest(
					participantId = participantId,
					value = value,
					scorerId = scorers.random(seedRandom).id!!,
				),
			)
			remaining -= value
		}
	}
}
