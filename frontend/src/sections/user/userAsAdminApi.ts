import { ApiUrls } from '../../config/apiUrls'
import { api } from '../../helpers/apiClient'
import type { UserResponse } from './bodyClasses'

export const userAsAdminApi = {
	/**
	 * Lists all users
	 * @private admin only
	 * @returns `UserResponse[]` - 200
	 */
	getAll: () => api.get<UserResponse[]>(ApiUrls.UserAsAdmin.GET_ALL).then((r) => r.data),

	/**
	 * Activates user
	 * @private admin only
	 * @param id user id
	 * @returns empty - 200
	 *
	 * Errors: 404 not found
	 */
	activate: (id: string) => api.put(ApiUrls.UserAsAdmin.activate(id)),

	/**
	 * Deactivates user
	 * @private admin only
	 * @param id user id
	 * @returns empty - 200
	 *
	 * Errors: 404 not found
	 */
	deactivate: (id: string) => api.put(ApiUrls.UserAsAdmin.deactivate(id)),

	/**
	 * Grants admin role
	 * @private admin only
	 * @param id user id
	 * @returns empty - 200
	 *
	 * Errors: 404 not found, 403 cannot change own admin status
	 */
	makeAdmin: (id: string) => api.put(ApiUrls.UserAsAdmin.makeAdmin(id)),

	/**
	 * Removes admin role
	 * @private admin only
	 * @param id user id
	 * @returns empty - 200
	 *
	 * Errors: 404 not found, 403 cannot change own admin status
	 */
	removeAdmin: (id: string) => api.put(ApiUrls.UserAsAdmin.removeAdmin(id)),
}
