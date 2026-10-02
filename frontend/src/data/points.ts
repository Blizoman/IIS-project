import type { PointResponse } from '../sections/point/bodyClasses'
import { pointApi } from '../sections/point/pointApi'
import { participantApi } from '../sections/participant/participantApi'
import { tournamentApi } from '../sections/tournament/tournamentApi'

/**
 * Loads all points scored by team in one tournament (no backend endpoint for this, so it is
 * collected from every started match of the tournament)
 * @param teamId team id
 * @param tournamentId tournament id
 * @returns `PointResponse[]` oldest first, empty when team is not a participant
 *
 * Errors: rejects when any request fails
 */
export async function getTeamPoints(teamId: string, tournamentId: string): Promise<PointResponse[]> {
	const [participants, matches] = await Promise.all([
		participantApi.getAll(tournamentId),
		tournamentApi.matches(tournamentId),
	])

	const participant = participants.find((p) => p.teamId === teamId)
	if (!participant) return []

	// not started matches can't have points, skip them to save requests
	const pointsPerMatch = await Promise.all(
		matches.filter((m) => m.state !== 'NOT_STARTED').map((m) => pointApi.allPoints(m.id)),
	)

	return pointsPerMatch
		.flat()
		.filter((p) => p.participantId === participant.id)
		.sort((a, b) => a.dateTime.localeCompare(b.dateTime))
}
