package vut.iis.xpruzir00.sections.match

import org.springframework.stereotype.Component
import vut.iis.xpruzir00.sections.matchparticipant.MatchParticipantRepository
import vut.iis.xpruzir00.sections.point.Point
import vut.iis.xpruzir00.sections.point.PointRepository
import java.util.UUID

/** Sums point values per (matchId, participantId) pair */
fun List<Point>.scoresByParticipant(): Map<Pair<UUID, UUID>, Int> = groupingBy {
	it.matchParticipant.match.id!! to it.matchParticipant.participant.id!!
}.fold(0) { sum, point -> sum + point.value }

@Component
class MatchResponseBuilder(
	private val matchParticipantRepository: MatchParticipantRepository,
	private val pointRepository: PointRepository,
) {
	/** Maps `matches` to responses with participants and scores */
	fun build(matches: List<Match>): List<MatchResponse> {
		val matchIds = matches.map { it.id!! }
		val participantsByMatch = matchParticipantRepository.findByMatchIdIn(matchIds)
			.groupBy { it.match.id!! }
		val scores = pointRepository.findByMatchParticipantMatchIdIn(matchIds).scoresByParticipant()
		
		return matches.map { match ->
			match.toResponse(
				participantsByMatch[match.id].orEmpty().map {
					it.toResponse(scores[match.id!! to it.participant.id!!] ?: 0)
				},
			)
		}
	}
}
