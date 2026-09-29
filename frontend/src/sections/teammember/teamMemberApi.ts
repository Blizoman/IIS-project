import { ApiUrls } from '../../config/apiUrls'
import { api } from '../../helpers/apiClient'
import type { AddTeamMemberRequest, TeamMemberResponse } from './bodyClasses'

export const teamMemberApi = {
  getAll: (teamId: string) =>
    api.get<TeamMemberResponse[]>(ApiUrls.TeamMember.getAll(teamId)).then((r) => r.data),

  add: (teamId: string, body: AddTeamMemberRequest) =>
    api.post(ApiUrls.TeamMember.add(teamId), body),

  remove: (teamId: string, userId: string) =>
    api.delete(ApiUrls.TeamMember.remove(teamId, userId)),
}
