import type { TournamentResponse } from '../sections/tournament/bodyClasses'
import type { ParticipantType } from '../sections/tournament/participantType'
import { tournamentApi } from '../sections/tournament/tournamentApi'
import { PAGE_SIZE, type StatePage } from '../helpers/useStatePaging'
import type { EventState } from '../states/eventState'
import type { ListFilter } from './filters'
import { FILTER_BY_STATE, formatDateMeet, formatDate } from './filters'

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
		dateRange: `${formatDateMeet(t.startDate)} - ${formatDate(t.endDate)}`,
		prize: t.prize,
		startDate: t.startDate,
		endDate: t.endDate,
		state: t.state,
		filter: FILTER_BY_STATE[t.state],
	}
}

/**
 * Loads one real backend page of approved tournaments for a given LIVE/FINISHED/
 * UPCOMING tab (`EventState`) - used by TournamentsPage and HomePage's preview
 * panel alike via `useStatePaging`, one real request per tab instead of one
 * flat batch filtered client-side
 * @param titleQuery substring against tournament title, searched across the whole backend dataset
 * (not just loaded pages)
 * @returns `StatePage<TournamentRow>` - 200
 *
 * Errors: rejects when request fails (no codes expected, endpoint is public)
 */
export async function getTournamentsPage(
	state: EventState,
	page: number,
	titleQuery?: string,
): Promise<StatePage<TournamentRow>> {
	const result = await tournamentApi.getAll({
		wantedState: state,
		wantedTitleQuery: titleQuery,
		page,
		size: PAGE_SIZE,
	})

	return {
		rows: result.content.filter((t) => t.approvedState === 'APPROVED').map(toRow),
		hasMore: result.number + 1 < result.totalPages,
	}
}
