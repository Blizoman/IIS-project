import { ApiUrls } from '../../config/apiUrls'
import { api, type Page } from '../../helpers/apiClient'
import type { EventState } from '../../states/eventState'
import type { MatchResponse } from '../match/bodyClasses'
import type { TeamResponse } from '../team/bodyClasses'
import type { TournamentResponse } from '../tournament/bodyClasses'
import type {
  RegisterUserRequest,
  UpdateNicknameRequest,
  UpdatePasswordRequest,
  UserResponse,
} from './bodyClasses'

export interface UserListFilters {
  wantedState?: EventState
  page?: number
  size?: number
}

export const userApi = {
  register: (body: RegisterUserRequest) =>
    api.post<UserResponse>(ApiUrls.User.REGISTER, body).then((r) => r.data),

  me: () => api.get<UserResponse>(ApiUrls.User.ME).then((r) => r.data),

  getById: (id: string) => api.get<UserResponse>(ApiUrls.User.getById(id)).then((r) => r.data),

  teams: (id: string, wantActive?: boolean) =>
    api
      .get<TeamResponse[]>(ApiUrls.User.teams(id), { params: { wantActive } })
      .then((r) => r.data),

  tournamentsAsPlayer: (id: string, params?: UserListFilters) =>
    api
      .get<Page<TournamentResponse>>(ApiUrls.User.tournamentsAsPlayer(id), { params })
      .then((r) => r.data),

  tournamentsCreated: (id: string, params?: UserListFilters) =>
    api
      .get<Page<TournamentResponse>>(ApiUrls.User.tournamentsCreated(id), { params })
      .then((r) => r.data),

  matches: (id: string, params?: { state?: EventState; page?: number; size?: number }) =>
    api.get<Page<MatchResponse>>(ApiUrls.User.matches(id), { params }).then((r) => r.data),

  updateNickname: (body: UpdateNicknameRequest) => api.put(ApiUrls.User.NICKNAME, body),

  updatePassword: (body: UpdatePasswordRequest) => api.put(ApiUrls.User.PASSWORD, body),
}
