import { ApiUrls } from "../../config/apiUrls";
import { api, type Page } from "../../helpers/apiClient";
import type { EventState } from "../../states/eventState";
import type { MatchResponse } from "../match/bodyClasses";
import type { TeamResponse } from "../team/bodyClasses";
import type { TournamentResponse } from "../tournament/bodyClasses";
import type {
	RegisterUserRequest,
	UpdateNicknameRequest,
	UpdatePasswordRequest,
	UserResponse,
} from "./bodyClasses";

export interface UserListFilters {
	wantedState?: EventState;
	page?: number;
	size?: number;
}

export interface UserSearchFilters {
	wantedNicknameQuery?: string;
	ignoreMembersOfTeam?: string;
	page?: number;
	size?: number;
}

export const userApi = {
	/**
	 * Registers user and logs them in
	 * @param body `RegisterUserRequest` with `nickname` (4-16), `password` (8-128), `dateOfBirth` in
	 * past
	 * @returns empty - 200
	 *
	 * Errors: 400 validation failed, 409 duplicate nickname
	 */
	register: (body: RegisterUserRequest) => api.post(ApiUrls.User.REGISTER, body),

	/**
	 * Loads own profile
	 * @private logged in
	 * @returns `UserResponse` - 200
	 */
	me: () => api.get<UserResponse>(ApiUrls.User.ME).then((r) => r.data),

	/**
	 * Lists all users sorted by nickname
	 * @private logged in
	 * @param params optional `wantedNicknameQuery` (substring, case/diacritic-insensitive),
	 * `ignoreMembersOfTeam` (team id, leaves out its members), `page`, `size`
	 * @returns `Page<UserResponse>` - 200
	 */
	getAll: (params?: UserSearchFilters) =>
		api.get<Page<UserResponse>>(ApiUrls.User.GET_ALL, { params }).then((r) => r.data),

	/**
	 * Loads public profile
	 * @param id user id
	 * @returns `UserResponse` - 200
	 *
	 * Errors: 404 not found
	 */
	getById: (id: string) => api.get<UserResponse>(ApiUrls.User.getById(id)).then((r) => r.data),

	/**
	 * Lists teams user has ever been member of
	 * @param id user id
	 * @param wantActive `true` = only active, `false` = only inactive, omit = both
	 * @returns `TeamResponse[]` - 200
	 */
	teams: (id: string, wantActive?: boolean) =>
		api
			.get<TeamResponse[]>(ApiUrls.User.teams(id), { params: { wantActive } })
			.then((r) => r.data),

	/**
	 * Lists tournaments where user plays directly or via team
	 * @param id user id
	 * @param params optional `wantedState` (omitting returns all), `page`, `size`
	 * @returns `Page<TournamentResponse>` - 200
	 */
	tournamentsAsPlayer: (id: string, params?: UserListFilters) =>
		api
			.get<Page<TournamentResponse>>(ApiUrls.User.tournamentsAsPlayer(id), { params })
			.then((r) => r.data),

	/**
	 * Lists tournaments created by user
	 * @param id user id
	 * @param params optional `wantedState` (omitting returns all), `page`, `size`
	 * @returns `Page<TournamentResponse>` - 200
	 */
	tournamentsCreated: (id: string, params?: UserListFilters) =>
		api
			.get<Page<TournamentResponse>>(ApiUrls.User.tournamentsCreated(id), { params })
			.then((r) => r.data),

	/**
	 * Lists matches of tournaments where user plays directly or via team
	 * @param id user id
	 * @param params optional `state` (omitting returns all), `page`, `size`
	 * @returns `Page<MatchResponse>` - 200
	 */
	matches: (id: string, params?: { state?: EventState; page?: number; size?: number }) =>
		api.get<Page<MatchResponse>>(ApiUrls.User.matches(id), { params }).then((r) => r.data),

	/**
	 * Changes own nickname
	 * @private logged in
	 * @param body `UpdateNicknameRequest` with new `nickname` (4-16) and CURRENT `password`
	 * @returns empty - 200
	 *
	 * Errors: 400 validation failed, 403 wrong current password, 409 nickname taken
	 */
	updateNickname: (body: UpdateNicknameRequest) => api.put(ApiUrls.User.NICKNAME, body),

	/**
	 * Changes own password
	 * @private logged in
	 * @param body `UpdatePasswordRequest` with `oldPassword` and new `password` (both 8-128)
	 * @returns empty - 200
	 *
	 * Errors: 400 validation failed, 403 wrong old password
	 */
	updatePassword: (body: UpdatePasswordRequest) => api.put(ApiUrls.User.PASSWORD, body),
};
