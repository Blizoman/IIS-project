import { ApiUrls } from '../../config/apiUrls'
import { api } from '../../helpers/apiClient'
import type { LoginRequest } from './bodyClasses'

export const authApi = {
	/**
	 * Logs user in
	 * @param body `LoginRequest` with `nickname` and `password`
	 * @returns empty - 200
	 *
	 * Errors: 401 bad credentials, 403 account deactivated
	 */
	login: (body: LoginRequest) => api.post(ApiUrls.User.LOGIN, body),

	/**
	 * Logs user out
	 * @private logged in
	 * @returns empty - 200
	 */
	logout: () => api.post(ApiUrls.User.LOGOUT),
}
