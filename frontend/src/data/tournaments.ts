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

// 'all' = public getAll (every caller, logged in or not). 'created'/
// 'participating' map 1:1 onto the backend's own `mineCreated`/
// `mineParticipated` endpoints (both auth-only, same filter shape as
// getAll) - no client-side merging of two paginated sources, so real
// server-side pagination stays correct for every scope
export type TournamentScope = 'all' | 'created' | 'participating'

/**
 * Loads one real backend page of tournaments for a given LIVE/FINISHED/
 * UPCOMING tab (`EventState`) - used by TournamentsPage and HomePage's preview
 * panel alike via `useStatePaging`, one real request per tab instead of one
 * flat batch filtered client-side
 * @param titleQuery substring against tournament title, searched across the whole backend dataset
 * (not just loaded pages)
 * @param scope 'all' (default), 'created' (mineCreated) or 'participating' (mineParticipated)
 * @param sort backend `sortDate` and `sortName`, omit = unsorted
 * @param participantType only SOLO or only TEAM tournaments, omit = both
 * @returns `StatePage<TournamentRow>` - 200
 *
 * Errors: rejects when request fails (no codes expected for 'all', which is public;
 * 'created'/'participating' require being logged in)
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
		// public browsing and 'participating' hide not-yet-approved tournaments, but "created by me"
		// still shows the creator their own pending/rejected submissions
		wantedApprovedState: scope === 'created' ? undefined : ('APPROVED' as const),
		...sort,
		page,
		size: PAGE_SIZE,
	}
	const result =
		scope === 'created'
			? await tournamentApi.mineCreated(params)
			: scope === 'participating'
				? await tournamentApi.mineParticipated(params)
				: await tournamentApi.getAll(params)

	return {
		rows: result.content.map(toRow),
		hasMore: result.number + 1 < result.totalPages,
	}
}

// every tournament id -> title, paged through fully (not a bounded ALL_PAGE_SIZE
// batch - that silently dropped titles once there were more tournaments than fit
// in one page, leaving some matches' Tournament column blank). A match can only
// exist under an approved tournament (see TournamentController.start()), so this
// intentionally doesn't filter by approvedState.
async function fetchAllTournamentTitles(): Promise<Map<string, string>> {
	const titles = new Map<string, string>()
	let page = 0
	let totalPages = 1
	while (page < totalPages) {
		const result = await tournamentApi.getAll({ page, size: 100 })
		result.content.forEach((t) => titles.set(t.id, t.title))
		totalPages = result.totalPages
		page++
	}
	return titles
}

// fetched once and reused by every match/team page (titles rarely change mid-session,
// not worth re-fetching on every "see more" click)
let titlesCache: Promise<Map<string, string>> | null = null
export function getTournamentTitles(): Promise<Map<string, string>> {
	if (!titlesCache) titlesCache = fetchAllTournamentTitles()
	return titlesCache
}
