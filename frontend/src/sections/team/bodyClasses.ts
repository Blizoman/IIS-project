import type { TeamMemberResponse } from '../teammember/bodyClasses'

export interface CreateTeamRequest {
	name: string
	logo: string | null
}

export interface UpdateNameRequest {
	name: string
}

export interface UpdateLogoRequest {
	logo: string | null
}

export interface TeamResponse {
	id: string
	name: string
	logo: string | null
	isActive: boolean
	creationDate: string
	users: TeamMemberResponse[]
}
