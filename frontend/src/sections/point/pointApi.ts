import { ApiUrls } from '../../config/apiUrls'
import { api } from '../../helpers/apiClient'
import type { CreatePointRequest, PointResponse } from './bodyClasses'

export interface PointScope {
  tournamentId?: string
  matchId?: string
}

export const pointApi = {
  allPoints: (matchId: string) =>
    api.get<PointResponse[]>(ApiUrls.Point.allPoints(matchId)).then((r) => r.data),

  create: (matchId: string, body: CreatePointRequest) =>
    api.post<PointResponse>(ApiUrls.Point.create(matchId), body).then((r) => r.data),

  delete: (id: string) => api.delete(ApiUrls.Point.delete(id)),

  teamScore: (teamId: string, params?: PointScope) =>
    api.get<number>(ApiUrls.Point.teamScore(teamId), { params }).then((r) => r.data),

  userRecorded: (userId: string, params?: PointScope) =>
    api.get<number>(ApiUrls.Point.userRecorded(userId), { params }).then((r) => r.data),
}
