import { ApiUrls } from '../../config/apiUrls'
import { api } from '../../helpers/apiClient'
import type {
  CreateTeamRequest,
  TeamResponse,
  UpdateLogoRequest,
  UpdateNameRequest,
} from './bodyClasses'

export const teamApi = {
  getAll: () => api.get<TeamResponse[]>(ApiUrls.Team.GET_ALL).then((r) => r.data),

  getById: (id: string) => api.get<TeamResponse>(ApiUrls.Team.getById(id)).then((r) => r.data),

  create: (body: CreateTeamRequest) =>
    api.post<TeamResponse>(ApiUrls.Team.CREATE, body).then((r) => r.data),

  updateName: (id: string, body: UpdateNameRequest) => api.put(ApiUrls.Team.name(id), body),

  updateLogo: (id: string, body: UpdateLogoRequest) => api.put(ApiUrls.Team.logo(id), body),

  delete: (id: string) => api.delete(ApiUrls.Team.delete(id)),
}
