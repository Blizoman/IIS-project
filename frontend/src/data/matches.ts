import { matchApi } from '../sections/match/matchApi'
import type { MatchResponse } from '../sections/match/bodyClasses'
import { pointApi } from '../sections/point/pointApi'
import { getTournamentTitles } from './tournaments'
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

// sums a participant's point values from a match's score entries
export function scoreFor(points: { participantId: string; value: number }[], participantId?: string): number {
	if (!participantId) return 0
	return points
		.filter((p) => p.participantId === participantId)
		.reduce((sum, p) => sum + p.value, 0)
}

async function toRow(m: MatchResponse, titles: Map<string, string>): Promise<MatchRow> {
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
}

/**
 * Loads one real backend page of matches for a given LIVE/FINISHED/UPCOMING tab
 * (`EventState`) - used by MatchesPage and HomePage's preview panel alike via
 * `useStatePaging`, one real request per tab instead of one flat batch
 * filtered client-side
 * @param tournamentTitleQuery substring against the match's tournament title, searched across the
 * whole backend dataset (not just loaded pages)
 * @param mineOnly false (default) = public `/match/getAll`; true = `/match/mine`
 * (matches where the logged-in user plays, directly or via a team) - auth-only
 * @param sort backend `sortDate` and `sortName`, omit = unsorted
 * @returns `StatePage<MatchRow>` - 200
 *
 * Errors: rejects when request fails (no codes expected for public; `mineOnly` requires login)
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
	const [result, titles] = await Promise.all([
		mineOnly ? matchApi.mine(params) : matchApi.getAll(params),
		getTournamentTitles(),
	])
	const rows = await Promise.all(result.content.map((m) => toRow(m, titles)))

	return { rows, hasMore: result.number + 1 < result.totalPages }
}
