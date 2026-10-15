import type { EventState } from '../../states/eventState'

export interface UpdateMatchScheduleRequest {
	startDate: string | null
	endDate: string | null
}

export interface MatchResponse {
	id: string
	state: EventState
	round: number
	orderInRound: number
	startDate: string | null
	endDate: string | null
	tournamentId: string
	tournamentTitle: string
	participants: MatchParticipantResponse[]
}

export interface MatchParticipantResponse {
	participantId: string
	displayName: string
	logo: number | null
	teamId: string | null
	userId: string | null
	score: number
}
