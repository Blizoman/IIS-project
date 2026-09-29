import type { ApprovedState } from '../../states/approvedState'
import type { EventState } from '../../states/eventState'
import type { ParticipantType } from './participantType'

export interface CreateTournamentRequest {
  title: string
  sport: string
  description: string | null
  participantType: ParticipantType
  peopleInTeam: number | null
  startDate: string
  endDate: string
  prize: string
}

export interface UpdateDescriptionRequest {
  description: string | null
}

export interface UpdatePrizeRequest {
  prize: string
}

export interface UpdateScheduleRequest {
  startDate: string
  endDate: string
}

export interface TournamentResponse {
  id: string
  title: string
  sport: string
  description: string | null
  participantType: ParticipantType
  peopleInTeam: number | null
  startDate: string
  endDate: string
  prize: string
  creatorId: string
  creatorNickname: string
  approvedState: ApprovedState
  state: EventState
}
