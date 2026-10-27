/**
 * @description API calls for login, logout and checking if the user is logged in.
 */
import { ApiUrls } from '../../config/apiUrls'
import { api } from '../../helpers/apiClient'
import type { LoginRequest } from './bodyClasses'

export const authApi = {
	/**
	 * Tells if user is logged in
	 * @returns `boolean` - 200
	 */
	pingLoggedIn: () => api.get<boolean>(ApiUrls.User.PING_LOGGED_IN).then((r) => r.data),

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
