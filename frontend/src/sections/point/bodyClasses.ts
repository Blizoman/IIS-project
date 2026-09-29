export interface CreatePointRequest {
  participantId: string
  value: number
  scorerId: string
}

export interface PointResponse {
  id: string
  dateTime: string
  value: number
  participantId: string
  scoredByUserId: string
  scoredByNickname: string
}
