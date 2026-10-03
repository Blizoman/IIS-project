import { teamApi } from '../sections/team/teamApi'
import { teamMemberApi } from '../sections/teammember/teamMemberApi'
import type { TeamResponse } from '../sections/team/bodyClasses'

export interface TeamRow {
	id: string
	name: string
	logo: string | null
	captain: string
	// TODO: always '-' for now - `TeamResponse` doesn't expose `creationDate` yet
	// (it's on the `Team` entity in the DB already, just missing from the DTO).
	// Once backend adds it, read it here instead of hardcoding - no other file
	// needs to change, the column is already wired up in TeamsPage.vue.
	createdAt: string
}

// backend doesn't expose the captain (roster leader) on the bulk GET /team list -
// costs one extra request per team to find the member with isLeader
async function toRow(t: TeamResponse): Promise<TeamRow> {
	const members = await teamMemberApi.getAll(t.id)
	const captain = members.find((m) => m.isLeader)

	return {
		id: t.id,
		name: t.name,
		logo: t.logo,
		captain: captain?.nickname ?? '-',
		createdAt: '-',
	}
}

/**
 * Loads all teams as list rows, with each team's captain nickname filled in
 * @returns `TeamRow[]` - 200
 *
 * Errors: rejects when any request fails (no codes expected, endpoints are public)
 */
export async function getTeams(): Promise<TeamRow[]> {
	const teams = await teamApi.getAll()
	return Promise.all(teams.map(toRow))
}
