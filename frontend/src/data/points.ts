/**
 * @description Loads the points a team scored in a tournament for the team statistics.
 */
import type { PointResponse } from '../sections/point/bodyClasses'
import { pointApi } from '../sections/point/pointApi'

/**
 * Loads all points scored by team in one tournament
 * @param teamId team id
 * @param tournamentId tournament id
 * @returns `PointResponse[]` oldest first, empty when team scored nothing
 *
 * Errors: rejects when request fails
 */
export function getTeamPoints(teamId: string, tournamentId: string): Promise<PointResponse[]> {
	return pointApi.teamPoints(teamId, tournamentId)
}
