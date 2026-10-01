import { ALL_PAGE_SIZE } from '../helpers/apiClient'
import { matchApi } from '../sections/match/matchApi'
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
	filter: ListFilter
	startDate: string
	endDate: string | null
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
	const titles = new Map(tournaments.map((t) => [t.id, t.description]))

	return Promise.all(
		matches.content.map(async (m) => {
			const [p1, p2] = await matchApi.participants(m.id)

			return {
				id: m.id,
				tournament: titles.get(m.tournamentId) ?? '',
				team1: p1?.displayName ?? '?',
				team2: p2?.displayName ?? '?',
				time: m.startDate ? formatTime(m.startDate) : '-',
				date: m.startDate ? formatDate(m.startDate) : '-',
				filter: FILTER_BY_STATE[m.state],
				startDate: m.startDate ?? '',
				endDate: m.endDate,
			}
		}),
	)
}
