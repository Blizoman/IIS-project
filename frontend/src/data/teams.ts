import { teamApi } from '../sections/team/teamApi'
import type { TeamResponse } from '../sections/team/bodyClasses'
import { PAGE_SIZE } from '../helpers/useStatePaging'
import { formatDate } from './filters'

export interface TeamRow {
	id: string
	name: string
	logo: number
	captain: string
	createdAt: string
	creationDate: string
	isActive: boolean
}

export interface TeamPage {
	rows: TeamRow[]
	hasMore: boolean
}

function toRow(t: TeamResponse): TeamRow {
	return {
		id: t.id,
		name: t.name,
		logo: t.logo,
		captain: t.users.find((m) => m.isLeader)?.nickname ?? '-',
		createdAt: formatDate(t.creationDate),
		creationDate: t.creationDate,
		isActive: t.isActive,
	}
}

/**
 * Loads one backend page of teams as list rows, active teams first
 * @param page 0-based page index
 * @param wantActive omit/`undefined` = all, `true` = only active, `false` = only inactive
 * @param nameQuery substring against team name, searched across the whole backend dataset (not just
 * loaded pages)
 * @returns `TeamPage` - 200
 *
 * Errors: rejects when request fails (no codes expected, endpoint is public)
 */
export async function getTeamsPage(
	page: number,
	wantActive?: boolean,
	nameQuery?: string,
): Promise<TeamPage> {
	const result = await teamApi.getAll({
		page,
		size: PAGE_SIZE,
		wantActive,
		wantedNameQuery: nameQuery,
	})

	return { rows: result.content.map(toRow), hasMore: result.number + 1 < result.totalPages }
}
