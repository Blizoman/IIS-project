/**
 * @description Request and response types for the user and auth endpoints.
 */
export interface LoginRequest {
	nickname: string
	password: string
}

export interface RegisterUserRequest {
	nickname: string
	password: string
	dateOfBirth: string
}

export interface UpdateNicknameRequest {
	nickname: string
	password: string
}

export interface UpdatePasswordRequest {
	oldPassword: string
	password: string
}

export interface UserResponse {
	id: string
	nickname: string
	dateOfBirth: string
	isAdmin: boolean
	isActive: boolean
	regDate: string
	totalGoalsScored: number
	tournamentsAttended: number
	winRate: number | null
}
