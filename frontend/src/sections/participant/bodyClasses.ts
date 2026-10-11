import type { ApprovedState } from '../../states/approvedState'

export interface AddParticipantRequest {
	teamId: string
}

export interface ParticipantResponse {
	id: string
	userId: string | null
	userNickname: string | null
	teamId: string | null
	teamName: string | null
	approvedState: ApprovedState
	disqualified: boolean
	joinedDate: string
}
