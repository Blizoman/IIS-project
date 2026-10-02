export interface AddTeamMemberRequest {
	userId: string
}

export interface TeamMemberResponse {
	userId: string
	nickname: string
	isLeader: boolean
	joinedDate: string
}
