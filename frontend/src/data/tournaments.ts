import type { TournamentResponse } from '../sections/tournament/bodyClasses'
import { tournamentApi } from '../sections/tournament/tournamentApi'
import { ALL_PAGE_SIZE } from '../helpers/apiClient'
import type { ListFilter } from './filters'
import { FILTER_BY_STATE, formatDate } from './filters'

export interface TournamentRow {
	id: string
	sport: string
	description: string
	dateRange: string
	prize: string
	startDate: string
	endDate: string
	filter: ListFilter
}

/**
 * Converts backend tournament to list row
 * @param t `TournamentResponse` from backend
 * @returns `TournamentRow` with formatted `dateRange`
 */
function toRow(t: TournamentResponse): TournamentRow {
	return {
		id: t.id,
		sport: t.sport,
		description: t.title,
		dateRange: `${formatDate(t.startDate)} - ${formatDate(t.endDate)}`,
		prize: t.prize,
		startDate: t.startDate,
		endDate: t.endDate,
		filter: FILTER_BY_STATE[t.state],
	}
}

/**
 * Loads all approved tournaments as list rows
 * @returns `TournamentRow[]` - 200
 *
 * Errors: rejects when request fails (no codes expected, endpoint is public)
 */
export async function getTournaments(): Promise<TournamentRow[]> {
	const page = await tournamentApi.getAll({ size: ALL_PAGE_SIZE })

	return page.content.filter((t) => t.approvedState === 'APPROVED').map(toRow)
}
