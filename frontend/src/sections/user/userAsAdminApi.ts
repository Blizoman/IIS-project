import { ApiUrls } from '../../config/apiUrls'
import { api } from '../../helpers/apiClient'
import type { UserResponse } from './bodyClasses'

export const userAsAdminApi = {
  getAll: () => api.get<UserResponse[]>(ApiUrls.UserAsAdmin.GET_ALL).then((r) => r.data),

  activate: (id: string) => api.put(ApiUrls.UserAsAdmin.activate(id)),

  deactivate: (id: string) => api.put(ApiUrls.UserAsAdmin.deactivate(id)),

  makeAdmin: (id: string) => api.put(ApiUrls.UserAsAdmin.makeAdmin(id)),

  removeAdmin: (id: string) => api.put(ApiUrls.UserAsAdmin.removeAdmin(id)),
}
