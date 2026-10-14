import type { TeamMemberResponse } from '../teammember/bodyClasses'

export interface UpdateNameRequest {
	name: string
}

export interface TeamResponse {
	id: string
	name: string
	logo: number
	isActive: boolean
	creationDate: string
	users: TeamMemberResponse[]
	tournamentId: string | null
	tournamentTitle: string | null
}
