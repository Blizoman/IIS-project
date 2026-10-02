import { ALL_PAGE_SIZE } from '../helpers/apiClient'
import { matchApi } from '../sections/match/matchApi'
import { pointApi } from '../sections/point/pointApi'
import { getTournaments } from './tournaments'
import type { ListFilter } from './filters'
import { FILTER_BY_STATE, formatDate, formatTime } from './filters'

export interface MatchRow {
	id: string
	tournament: string
	team1: string
	team2: string
	time: string
	date: string
	score: string
	filter: ListFilter
	startDate: string
	endDate: string | null
}

// sums a participant's point values from a match's score entries
function scoreFor(points: { participantId: string; value: number }[], participantId?: string): number {
	if (!participantId) return 0
	return points
		.filter((p) => p.participantId === participantId)
		.reduce((sum, p) => sum + p.value, 0)
}

/**
 * Loads all matches as list rows with tournament title and participant names filled in
 * @returns `MatchRow[]` - 200
 *
 * Errors: rejects when any request fails (no codes expected, endpoints are public)
 */
export async function getMatches(): Promise<MatchRow[]> {
	const [matches, tournaments] = await Promise.all([
		matchApi.getAll({ size: ALL_PAGE_SIZE }),
		getTournaments(),
	])
	const titles = new Map(tournaments.map((t) => [t.id, t.title]))

	return Promise.all(
		matches.content.map(async (m) => {
			const [[p1, p2], points] = await Promise.all([
				matchApi.participants(m.id),
				pointApi.allPoints(m.id),
			])

			return {
				id: m.id,
				tournament: titles.get(m.tournamentId) ?? '',
				team1: p1?.displayName ?? '?',
				team2: p2?.displayName ?? '?',
				time: m.startDate ? formatTime(m.startDate) : '-',
				date: m.startDate ? formatDate(m.startDate) : '-',
				// no score to show before the match has actually started
				score:
					m.state === 'NOT_STARTED'
						? '-'
						: `${scoreFor(points, p1?.participantId)} - ${scoreFor(points, p2?.participantId)}`,
				filter: FILTER_BY_STATE[m.state],
				startDate: m.startDate ?? '',
				endDate: m.endDate,
			}
		}),
	)
}
