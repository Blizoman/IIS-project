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
}
