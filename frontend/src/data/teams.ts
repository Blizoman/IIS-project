/**
 * @description Converts backend team data into display rows and loads paginated teams.
 */
import { teamApi } from '../sections/team/teamApi'
import type { TeamResponse } from '../sections/team/bodyClasses'
import { PAGE_SIZE } from '../helpers/useStatePaging'
import { formatDate } from './filters'
import type { SortParams } from './sortCycle'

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

function toRow(t: TeamResponse): TeamRow {
	return {
		id: t.id,
		name: t.name,
		tournament: t.tournamentTitle ?? '-',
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
 * @param showMine `true` = only teams of logged-in user (requires login)
 * @param sort backend `sortDate` and `sortName`, omit = unsorted
 * @returns `TeamPage` - 200
 *
 * Errors: rejects when request fails (no codes expected, endpoint is public)
 */
export async function getTeamsPage(
	page: number,
	wantActive?: boolean,
	nameQuery?: string,
	showMine?: boolean,
	sort?: SortParams,
): Promise<TeamPage> {
	const result = await teamApi.getAll({
		page,
		size: PAGE_SIZE,
		wantActive,
		wantedNameQuery: nameQuery,
		showMine,
		...sort,
	})

	return { rows: result.content.map(toRow), hasMore: result.number + 1 < result.totalPages }
}
