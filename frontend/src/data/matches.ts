/**
 * @description Converts backend match data into display rows and loads paginated matches.
 */
import { matchApi } from '../sections/match/matchApi'
import type { MatchResponse } from '../sections/match/bodyClasses'
import { PAGE_SIZE, type StatePage } from '../helpers/useStatePaging'
import type { EventState } from '../states/eventState'
import type { ListFilter } from './filters'
import { FILTER_BY_STATE, formatDate, formatTime } from './filters'
import type { SortParams } from './sortCycle'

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

// Sum all points belonging to the selected participant
export function scoreFor(
	points: { participantId: string; value: number }[],
	participantId?: string,
): number {
	if (!participantId) return 0
	return points
		.filter((p) => p.participantId === participantId) // choose which participant
		.reduce((sum, p) => sum + p.value, 0) // then sum his score
}

// Convert a backend match response into a row displayed by ListPanel
function toRow(m: MatchResponse): MatchRow {
	const [p1, p2] = m.participants

	return {
		id: m.id,
		tournament: m.tournamentTitle,
		team1: p1?.displayName ?? '?',
		team2: p2?.displayName ?? '?',
		time: m.startDate ? formatTime(m.startDate) : '-',
		date: m.startDate ? formatDate(m.startDate) : '-',
		// no score to show before the match has actually started
		score: m.state === 'NOT_STARTED' ? '-' : `${p1?.score ?? 0} - ${p2?.score ?? 0}`,
		filter: FILTER_BY_STATE[m.state],
		startDate: m.startDate ?? '',
		endDate: m.endDate,
	}
}

/**
 * Loads and formats one backend page of matches for the selected state.
 * Supports tournament search, user-specific matches and backend sorting.
 */
export async function getMatchesPage(
	state: EventState,
	page: number,
	tournamentTitleQuery?: string,
	mineOnly = false,
	sort?: SortParams,
): Promise<StatePage<MatchRow>> {
	const params = {
		state,
		wantedTournamentTitleQuery: tournamentTitleQuery,
		...sort,
		page,
		size: PAGE_SIZE,
	}
	const result = mineOnly ? await matchApi.mine(params) : await matchApi.getAll(params)
	const rows = result.content.map(toRow) // Edits all matches from BE response into MatchRow

	return { rows, hasMore: result.number + 1 < result.totalPages }
}
