import type { TournamentResponse } from '../sections/tournament/bodyClasses'
import type { ParticipantType } from '../sections/tournament/participantType'
import { tournamentApi } from '../sections/tournament/tournamentApi'
import { ALL_PAGE_SIZE } from '../helpers/apiClient'
import type { EventState } from '../states/eventState'
import type { ListFilter } from './filters'
import { FILTER_BY_STATE, formatDate } from './filters'

export interface TournamentRow {
	id: string
	title: string
	sport: string
	participantType: ParticipantType
	dateRange: string
	prize: string
	startDate: string
	endDate: string
	state: EventState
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
		title: t.title,
		sport: t.sport,
		participantType: t.participantType,
		dateRange: `${formatDate(t.startDate)} - ${formatDate(t.endDate)}`,
		prize: t.prize,
		startDate: t.startDate,
		endDate: t.endDate,
		state: t.state,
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
