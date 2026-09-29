import { ApiUrls } from '../../config/apiUrls'
import { api, type Page } from '../../helpers/apiClient'
import type { EventState } from '../../states/eventState'
import type { MatchResponse } from '../match/bodyClasses'
import type {
  CreateTournamentRequest,
  TournamentResponse,
  UpdateDescriptionRequest,
  UpdatePrizeRequest,
  UpdateScheduleRequest,
} from './bodyClasses'
import type { ParticipantType } from './participantType'

export interface TournamentFilters {
  wantedState?: EventState
  wantedParticipantType?: ParticipantType
  wantedSportQuery?: string
  wantedTitleQuery?: string
  page?: number
  size?: number
}

export const tournamentApi = {
  getAll: (params?: TournamentFilters) =>
    api.get<Page<TournamentResponse>>(ApiUrls.Tournament.GET_ALL, { params }).then((r) => r.data),

  getById: (id: string) =>
    api.get<TournamentResponse>(ApiUrls.Tournament.getById(id)).then((r) => r.data),

  matches: (id: string) =>
    api.get<MatchResponse[]>(ApiUrls.Tournament.matches(id)).then((r) => r.data),

  create: (body: CreateTournamentRequest) =>
    api.post<TournamentResponse>(ApiUrls.Tournament.CREATE, body).then((r) => r.data),

  start: (id: string) => api.put(ApiUrls.Tournament.start(id)),

  changeDescription: (id: string, body: UpdateDescriptionRequest) =>
    api.put(ApiUrls.Tournament.changeDescription(id), body),

  changePrize: (id: string, body: UpdatePrizeRequest) =>
    api.put(ApiUrls.Tournament.changePrize(id), body),

  changeSchedule: (id: string, body: UpdateScheduleRequest) =>
    api.put(ApiUrls.Tournament.changeSchedule(id), body),

  approve: (id: string) => api.put(ApiUrls.Tournament.approve(id)),

  reject: (id: string) => api.put(ApiUrls.Tournament.reject(id)),

  delete: (id: string) => api.delete(ApiUrls.Tournament.delete(id)),
}
