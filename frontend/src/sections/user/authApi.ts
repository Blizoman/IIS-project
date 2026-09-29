import { ApiUrls } from '../../config/apiUrls'
import { api } from '../../helpers/apiClient'
import type { LoginRequest } from './bodyClasses'

export const authApi = {
  login: (body: LoginRequest) => api.post(ApiUrls.User.LOGIN, body),

  logout: () => api.post(ApiUrls.User.LOGOUT),
}
