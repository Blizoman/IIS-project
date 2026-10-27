/**
 * @description Converts backend tournament data into display rows and loads paginated tournaments.
 */
import type { TournamentResponse } from '../sections/tournament/bodyClasses'
import type { ParticipantType } from '../sections/tournament/participantType'
import { tournamentApi } from '../sections/tournament/tournamentApi'
import { PAGE_SIZE, type StatePage } from '../helpers/useStatePaging'
import type { EventState } from '../states/eventState'
import type { ListFilter } from './filters'
import { FILTER_BY_STATE, formatDateMeet, formatDate } from './filters'
import type { SortParams } from './sortCycle'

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

// Convert a backend tournament response into a row displayed by ListPanel.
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


// Select public, created or participating tournaments.
// maps 1:1 onto BE mineCreated / mineParticipated endpoints
export type TournamentScope = 'all' | 'created' | 'participating'

/**
 * Loads one backend page of tournaments for the selected event state.
 * Supports search, scope, sorting and participant type filtering.
 */
export async function getTournamentsPage(
	state: EventState,
	page: number,
	titleQuery?: string,
	scope: TournamentScope = 'all',
	sort?: SortParams,
	participantType?: ParticipantType,
): Promise<StatePage<TournamentRow>> {
	const params = {
		wantedState: state,
		wantedTitleQuery: titleQuery,
		wantedParticipantType: participantType,
		// Show pending/rejected tournaments only when viewing tournaments created by the user.
		wantedApprovedState: scope === 'created' ? undefined : ('APPROVED' as const),
		...sort,
		page,
		size: PAGE_SIZE,
	}
	let result
	if (scope === 'created') {
		result = await tournamentApi.mineCreated(params)
	} 
	else if (scope === 'participating') {
		result = await tournamentApi.mineParticipated(params)
	} 
	else {
		result = await tournamentApi.getAll(params)
	}

	return {
		rows: result.content.map(toRow),
		hasMore: result.number + 1 < result.totalPages,
	}
}
