import { teamApi } from '../sections/team/teamApi'
import { userApi } from '../sections/user/userApi'
import type { TeamResponse } from '../sections/team/bodyClasses'
import { PAGE_SIZE } from '../helpers/useStatePaging'
import { formatDate } from './filters'
import type { SortParams } from './sortCycle'
import { getTournamentTitles } from './tournaments'

export interface TeamRow {
	id: string
	name: string
	// title of the tournament the team plays in, '-' if none
	tournament: string
	logo: number
	captain: string
	createdAt: string
	creationDate: string
	isActive: boolean
	// tournament the team plays in, null until it joins one
	tournamentId: string | null
}

export interface TeamPage {
	rows: TeamRow[]
	hasMore: boolean
}

function toRow(t: TeamResponse, titles: Map<string, string>): TeamRow {
	return {
		id: t.id,
		name: t.name,
		tournament: (t.tournamentId && titles.get(t.tournamentId)) || '-',
		logo: t.logo,
		captain: t.users.find((m) => m.isLeader)?.nickname ?? '-',
		createdAt: formatDate(t.creationDate),
		creationDate: t.creationDate,
		isActive: t.isActive,
		tournamentId: t.tournamentId,
	}
}

/**
 * Loads one backend page of teams as list rows
 * @param page 0-based page index
 * @param wantActive omit/`undefined` = all, `true` = only active, `false` = only inactive
 * @param nameQuery substring against team name, searched across the whole backend dataset (not just
 * loaded pages)
 * @param sort backend `sortDate` and `sortName`, omit = unsorted
 * @returns `TeamPage` - 200
 *
 * Errors: rejects when request fails (no codes expected, endpoint is public)
 */
export async function getTeamsPage(
	page: number,
	wantActive?: boolean,
	nameQuery?: string,
	sort?: SortParams,
): Promise<TeamPage> {
	const [result, titles] = await Promise.all([
		teamApi.getAll({
			page,
			size: PAGE_SIZE,
			wantActive,
			wantedNameQuery: nameQuery,
			...sort,
		}),
		getTournamentTitles(),
	])

	return { rows: result.content.map((t) => toRow(t, titles)), hasMore: result.number + 1 < result.totalPages }
}

/**
 * Loads every team the given user is leader or member of (`GET
 * /user/{id}/teams`), for "My Teams" mode. Unlike `getTeamsPage` this
 * endpoint is NOT paginated and has no name-search param - it returns the
 * whole list in one call, which TeamsPage then paginates/searches locally
 * (same "load the small full list once, page/filter it client-side" pattern
 * used by AdminPage's tournament review queues).
 * @param userId current user's id
 * @param wantActive omit/`undefined` = all, `true` = only active, `false` = only inactive
 * @returns `TeamRow[]`
 */
export async function getMyTeams(userId: string, wantActive?: boolean): Promise<TeamRow[]> {
	const [teams, titles] = await Promise.all([userApi.teams(userId, wantActive), getTournamentTitles()])
	return teams.map((t) => toRow(t, titles))
}
