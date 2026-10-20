/**
 * @description Provides HTTP API methods for retrieving and managing matches.
 */
import { ApiUrls } from "../../config/apiUrls";
import { api, type Page } from "../../helpers/apiClient";
import type { EventState } from "../../states/eventState";
import type { SortingType } from "../../states/sortingType";
import type {
	MatchParticipantResponse,
	MatchResponse,
	UpdateMatchScheduleRequest,
} from "./bodyClasses";

export interface MatchFilters {
	state?: EventState;
	wantedTournamentTitleQuery?: string;
	sortDate?: SortingType;
	sortName?: SortingType;
	page?: number;
	size?: number;
}

export const matchApi = {
	/**
	 * Lists matches
	 * @param params optional `state` (omitting returns all), `wantedTournamentTitleQuery` (substring
	 * against the match's tournament title), `sortDate` (by start date), `sortName` (by tournament
	 * title), `page`, `size`
	 * @returns `Page<MatchResponse>` - 200
	 */
	getAll: (params?: MatchFilters) =>
		api.get<Page<MatchResponse>>(ApiUrls.Match.GET_ALL, { params }).then((r) => r.data),

	/**
	 * Loads one match
	 * @param id match id
	 * @returns `MatchResponse` - 200
	 *
	 * Errors: 404 match not found
	 */
	getById: (id: string) => api.get<MatchResponse>(ApiUrls.Match.getById(id)).then((r) => r.data),

	/**
	 * Loads two competing sides of match
	 * @param id match id
	 * @returns `MatchParticipantResponse[]` - 200
	 */
	participants: (id: string) =>
		api.get<MatchParticipantResponse[]>(ApiUrls.Match.participants(id)).then((r) => r.data),

	/**
	 * Lists matches of logged-in user (direct or via team)
	 * @param params optional `state` (omitting returns all), `wantedTournamentTitleQuery`, `sortDate`,
	 * `sortName`, `page`, `size`
	 * @returns `Page<MatchResponse>` - 200
	 */
	mine: (params?: MatchFilters) =>
		api.get<Page<MatchResponse>>(ApiUrls.Match.MINE, { params }).then((r) => r.data),

	/**
	 * Starts match
	 * @private tournament creator only
	 * @param id match id
	 * @returns empty - 200
	 *
	 * Errors: 404 not found, 403 not creator, 400 already started or not exactly 2 participants
	 */
	start: (id: string) => api.put(ApiUrls.Match.start(id)),

	/**
	 * Finishes match by current points, also checks and ends (if possible) tournament
	 * @private tournament creator only
	 * @param id match id
	 * @returns empty - 200
	 *
	 * Errors: 404 not found, 403 not creator, 400 already finished or scores tied
	 */
	end: (id: string) => api.put(ApiUrls.Match.end(id)),

	/**
	 * Sets match start/end date
	 * @private tournament creator only
	 * @param id match id
	 * @param body `UpdateMatchScheduleRequest` with `startDate` and `endDate` (both optional)
	 * @returns empty - 200
	 *
	 * Errors: 400 dates are bad, 404 not found, 403 not creator
	 */
	schedule: (id: string, body: UpdateMatchScheduleRequest) =>
		api.put(ApiUrls.Match.schedule(id), body),
};
