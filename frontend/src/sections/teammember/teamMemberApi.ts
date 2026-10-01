import { ApiUrls } from '../../config/apiUrls'
import { api } from '../../helpers/apiClient'
import type { AddTeamMemberRequest, TeamMemberResponse } from './bodyClasses'

export const teamMemberApi = {
	/**
	 * Lists team roster
	 * @param teamId team id
	 * @returns `TeamMemberResponse[]` - 200
	 */
	getAll: (teamId: string) =>
		api.get<TeamMemberResponse[]>(ApiUrls.TeamMember.getAll(teamId)).then((r) => r.data),

	/**
	 * Adds member to team
	 * @private team admin only
	 * @param teamId team id
	 * @param body `AddTeamMemberRequest` with `userId`
	 * @returns added `TeamMemberResponse` - 200
	 *
	 * Errors: 403 not team admin, 404 team or user not found, 409 already member, 400 team
	 *         registered to tournament
	 */
	add: (teamId: string, body: AddTeamMemberRequest) =>
		api.post<TeamMemberResponse>(ApiUrls.TeamMember.add(teamId), body).then((r) => r.data),

	/**
	 * Removes member from team
	 * @private team admin only
	 * @param teamId team id
	 * @param userId user id of member
	 * @returns empty - 200
	 *
	 * Errors: 403 not team admin, 404 no such membership, 400 team registered to tournament
	 */
	remove: (teamId: string, userId: string) =>
		api.delete(ApiUrls.TeamMember.remove(teamId, userId)),
}
