import { ApiUrls } from '../../config/apiUrls'
import { api, type Page } from '../../helpers/apiClient'
import type { SortingType } from '../../states/sortingType'
import type { TeamResponse, UpdateNameRequest } from './bodyClasses'

export interface TeamFilters {
	wantActive?: boolean
	wantedNameQuery?: string
	showMine?: boolean
	sortDate?: SortingType
	sortName?: SortingType
	page?: number
	size?: number
}

export const teamApi = {
	/**
	 * Lists teams, by id if not sorted
	 * @param params optional `TeamFilters` - `wantActive` (`true` = only active, `false` = only inactive, omit = all), `wantedNameQuery`,
	 * `showMine` (only teams of logged-in user, requires login), `sortDate` (by creation date),
	 * `sortName`, `page`, `size`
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
	 * Creates team with generated name (`Team <n>`) and random logo (0-9), creator becomes team admin
	 * @private logged in
	 * @returns created `TeamResponse` - 200
	 */
	create: () => api.post<TeamResponse>(ApiUrls.Team.CREATE).then((r) => r.data),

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
	 * @param logo logo number (0-9), sent as query param
	 * @returns empty - 200
	 *
	 * Errors: 400 logo out of range, 404 not found, 403 not team admin
	 */
	updateLogo: (id: string, logo: number) =>
		api.put(ApiUrls.Team.logo(id), null, { params: { logo } }),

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
