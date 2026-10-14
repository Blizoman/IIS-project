import { ApiUrls } from '../../config/apiUrls'
import { api, type Page } from '../../helpers/apiClient'
import type { ApprovedState } from '../../states/approvedState'
import type { EventState } from '../../states/eventState'
import type { ApprovedState } from '../../states/approvedState'
import type { SortingType } from '../../states/sortingType'
import type { MatchResponse } from '../match/bodyClasses'
import type {
	CreateTournamentRequest,
	TournamentResponse,
	UpdateDescriptionRequest,
	UpdatePrizeRequest,
	UpdateScheduleRequest,
} from './bodyClasses'
import type { ParticipantType } from './participantType'

export interface TournamentFilters {
	wantedState?: EventState
	wantedApprovedState?: ApprovedState
	wantedParticipantType?: ParticipantType
	wantedPeopleInTeam?: number
	wantedSportQuery?: string
	wantedTitleQuery?: string
	sortDate?: SortingType
	sortName?: SortingType
	page?: number
	size?: number
}

export const tournamentApi = {
	/**
	 * Gets all tournaments, all filters combine with AND
	 * @param params optional `TournamentFilters` - state, approved state, participant type, exact
	 * `wantedPeopleInTeam` (this endpoint only), sport/title substring,
	 * `sortDate` (by start date), `sortName` (by title), `page`, `size`
	 * @returns `Page<TournamentResponse>` - 200
	 */
	getAll: (params?: TournamentFilters) =>
		api.get<Page<TournamentResponse>>(ApiUrls.Tournament.GET_ALL, { params }).then((r) => r.data),

	/**
	 * Gets tournaments where logged-in user plays directly or via team, same filters as `getAll`
	 * @private logged in
	 * @param params optional `TournamentFilters`
	 * @returns `Page<TournamentResponse>` - 200
	 */
	mineParticipated: (params?: TournamentFilters) =>
		api
			.get<Page<TournamentResponse>>(ApiUrls.Tournament.MINE_PARTICIPATED, { params })
			.then((r) => r.data),

	/**
	 * Gets tournaments created by logged-in user, same filters as `getAll`
	 * @private logged in
	 * @param params optional `TournamentFilters`
	 * @returns `Page<TournamentResponse>` - 200
	 */
	mineCreated: (params?: TournamentFilters) =>
		api
			.get<Page<TournamentResponse>>(ApiUrls.Tournament.MINE_CREATED, { params })
			.then((r) => r.data),

	/**
	 * Loads one tournament
	 * @param id tournament id
	 * @returns `TournamentResponse` - 200
	 *
	 * Errors: 404 not found
	 */
	getById: (id: string) =>
		api.get<TournamentResponse>(ApiUrls.Tournament.getById(id)).then((r) => r.data),

	/**
	 * Lists matches of tournament (bracket)
	 * @param id tournament id
	 * @returns `MatchResponse[]` - 200
	 */
	matches: (id: string) =>
		api.get<MatchResponse[]>(ApiUrls.Tournament.matches(id)).then((r) => r.data),

	/**
	 * Creates tournament, creator becomes tournament admin
	 * @private logged in
	 * @param body `CreateTournamentRequest`
	 * @returns created `TournamentResponse` - 200
	 *
	 * Errors: 400 validation failed
	 */
	create: (body: CreateTournamentRequest) =>
		api.post<TournamentResponse>(ApiUrls.Tournament.CREATE, body).then((r) => r.data),

	/**
	 * Starts tournament and generates bracket
	 * @private creator only
	 * @param id tournament id
	 * @returns empty - 200
	 *
	 * Errors: 404 not found, 403 not creator, 400 not approved or already started or past end date
	 *         or odd/zero approved participants
	 */
	start: (id: string) => api.put(ApiUrls.Tournament.start(id)),

	/**
	 * Edits description
	 * @private creator only
	 * @param id tournament id
	 * @param body `UpdateDescriptionRequest` with `description` (max 512, nullable)
	 * @returns empty - 200
	 *
	 * Errors: 400 validation failed, 404 not found, 403 not creator
	 */
	changeDescription: (id: string, body: UpdateDescriptionRequest) =>
		api.put(ApiUrls.Tournament.changeDescription(id), body),

	/**
	 * Edits prize
	 * @private creator only
	 * @param id tournament id
	 * @param body `UpdatePrizeRequest` with `prize` (4-64)
	 * @returns empty - 200
	 *
	 * Errors: 400 validation failed, 404 not found, 403 not creator
	 */
	changePrize: (id: string, body: UpdatePrizeRequest) =>
		api.put(ApiUrls.Tournament.changePrize(id), body),

	/**
	 * Edits start/end date
	 * @private creator only
	 * @param id tournament id
	 * @param body `UpdateScheduleRequest` with `startDate` before `endDate`
	 * @returns empty - 200
	 *
	 * Errors: 400 validation failed, 404 not found, 403 not creator
	 */
	changeSchedule: (id: string, body: UpdateScheduleRequest) =>
		api.put(ApiUrls.Tournament.changeSchedule(id), body),

	/**
	 * Approves tournament
	 * @private admin only
	 * @param id tournament id
	 * @returns empty - 200
	 *
	 * Errors: 404 not found
	 */
	approve: (id: string) => api.put(ApiUrls.Tournament.approve(id)),

	/**
	 * Rejects tournament
	 * @private admin only
	 * @param id tournament id
	 * @returns empty - 200
	 *
	 * Errors: 404 not found
	 */
	reject: (id: string) => api.put(ApiUrls.Tournament.reject(id)),

	/**
	 * Cancels tournament (cascades matches, points, participants)
	 * @private creator only
	 * @param id tournament id
	 * @returns empty - 200
	 *
	 * Errors: 404 not found, 403 not creator
	 */
	delete: (id: string) => api.delete(ApiUrls.Tournament.delete(id)),
}
