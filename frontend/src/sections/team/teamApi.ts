import { ApiUrls } from '../../config/apiUrls'
import { api, type Page } from '../../helpers/apiClient'
import type {
	CreateTeamRequest,
	TeamResponse,
	UpdateLogoRequest,
	UpdateNameRequest,
} from './bodyClasses'

export interface TeamFilters {
	getOnlyActive?: boolean
	page?: number
	size?: number
}

export const teamApi = {
	/**
	 * Lists teams, active first, then by name
	 * @param params optional `TeamFilters` - `getOnlyActive` (`true` = only active, omit = all),
	 * `page`, `size`
	 * @returns `Page<TeamResponse>` - 200
	 */
	getAll: (params?: TeamFilters) =>
		api.get<Page<TeamResponse>>(ApiUrls.Team.GET_ALL, { params }).then((r) => r.data),

	/**
	 * Loads one team
	 * @param id team id
	 * @returns `TeamResponse` - 200
	 *
	 * Errors: 404 not found
	 */
	getById: (id: string) => api.get<TeamResponse>(ApiUrls.Team.getById(id)).then((r) => r.data),

	/**
	 * Creates team, creator becomes team admin
	 * @private logged in
	 * @param body `CreateTeamRequest` with `name` (4-16) and `logo` (base64, max 2 MB, optional)
	 * @returns created `TeamResponse` - 200
	 *
	 * Errors: 400 validation failed
	 */
	create: (body: CreateTeamRequest) =>
		api.post<TeamResponse>(ApiUrls.Team.CREATE, body).then((r) => r.data),

	/**
	 * Renames team
	 * @private team admin only
	 * @param id team id
	 * @param body `UpdateNameRequest` with `name` (4-16)
	 * @returns empty - 200
	 *
	 * Errors: 400 validation failed, 404 not found, 403 not team admin
	 */
	updateName: (id: string, body: UpdateNameRequest) => api.put(ApiUrls.Team.name(id), body),

	/**
	 * Changes team logo
	 * @private team admin only
	 * @param id team id
	 * @param body `UpdateLogoRequest` with `logo` (base64, max 2 MB, nullable)
	 * @returns empty - 200
	 *
	 * Errors: 400 validation failed, 404 not found, 403 not team admin
	 */
	updateLogo: (id: string, body: UpdateLogoRequest) => api.put(ApiUrls.Team.logo(id), body),

	/**
	 * Deletes team and its memberships
	 * @private team admin only
	 * @param id team id
	 * @returns empty - 200
	 *
	 * Errors: 404 not found, 403 not team admin, 400 team registered to tournament
	 */
	delete: (id: string) => api.delete(ApiUrls.Team.delete(id)),
}
