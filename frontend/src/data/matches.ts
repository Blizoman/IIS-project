import { ALL_PAGE_SIZE } from '../helpers/apiClient'
import { matchApi } from '../sections/match/matchApi'
import type { MatchResponse } from '../sections/match/bodyClasses'
import { pointApi } from '../sections/point/pointApi'
import { tournamentApi } from '../sections/tournament/tournamentApi'
import { PAGE_SIZE, type StatePage } from '../helpers/useStatePaging'
import type { EventState } from '../states/eventState'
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
export function scoreFor(points: { participantId: string; value: number }[], participantId?: string): number {
	if (!participantId) return 0
	return points
		.filter((p) => p.participantId === participantId)
		.reduce((sum, p) => sum + p.value, 0)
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

// fetched once and reused by every match page (titles rarely change mid-session,
// not worth re-fetching on every "see more" click)
let titlesCache: Promise<Map<string, string>> | null = null
function getTitles(): Promise<Map<string, string>> {
	if (!titlesCache) titlesCache = fetchAllTournamentTitles()
	return titlesCache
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
 * Loads a batch of matches as list rows - used by HomePage's small preview
 * panel, which doesn't paginate itself
 * @returns `MatchRow[]` - 200
 *
 * Errors: rejects when any request fails (no codes expected, endpoints are public)
 */
export async function getMatches(): Promise<MatchRow[]> {
	const [matches, titles] = await Promise.all([matchApi.getAll({ size: ALL_PAGE_SIZE }), getTitles()])

	return Promise.all(matches.content.map((m) => toRow(m, titles)))
}

/**
 * Loads one real backend page of matches for a given LIVE/FINISHED/UPCOMING tab
 * (`EventState`) - used by MatchesPage for actual "see more" pagination instead
 * of `getMatches()`'s single all-up-front batch
 * @returns `StatePage<MatchRow>` - 200
 *
 * Errors: rejects when request fails (no codes expected, endpoint is public)
 */
export async function getMatchesPage(state: EventState, page: number): Promise<StatePage<MatchRow>> {
	const [result, titles] = await Promise.all([
		matchApi.getAll({ state, page, size: PAGE_SIZE }),
		getTitles(),
	])
	const rows = await Promise.all(result.content.map((m) => toRow(m, titles)))

	return { rows, hasMore: result.number + 1 < result.totalPages }
}
