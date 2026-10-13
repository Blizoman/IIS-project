import { ApiUrls } from "../../config/apiUrls";
import { api } from "../../helpers/apiClient";
import type { CreatePointRequest, PointResponse } from "./bodyClasses";

export interface PointScope {
	tournamentId?: string;
	matchId?: string;
}

export const pointApi = {
	/**
	 * Lists score entries of match
	 * @param matchId match id
	 * @returns `PointResponse[]` - 200
	 */
	allPoints: (matchId: string) =>
		api.get<PointResponse[]>(ApiUrls.Point.allPoints(matchId)).then((r) => r.data),

	/**
	 * Submits one score entry
	 * @private tournament creator only
	 * @param matchId match id
	 * @param body `CreatePointRequest` with `participantId`, `value` (0-2048), `scorerId`
	 * @returns `PointResponse` - 200
	 *
	 * Errors: 400 validation failed or match not ongoing, 404 match/participant/scorer not found,
	 *         403 not creator
	 */
	create: (matchId: string, body: CreatePointRequest) =>
		api.post<PointResponse>(ApiUrls.Point.create(matchId), body).then((r) => r.data),

	/**
	 * Removes score entry
	 * @private tournament creator only
	 * @param id point id
	 * @returns empty - 200
	 *
	 * Errors: 404 not found, 403 not creator
	 */
	delete: (id: string) => api.delete(ApiUrls.Point.delete(id)),

	/**
	 * Sums all points of team participants
	 * @param teamId team id
	 * @param params optional `tournamentId` and `matchId` filters (AND) - omit both for all-time
	 * total
	 * @returns total as `number` - 200
	 */
	teamScore: (teamId: string, params?: PointScope) =>
		api.get<number>(ApiUrls.Point.teamScore(teamId), { params }).then((r) => r.data),

	/**
	 * Lists score entries of team, oldest first
	 * @param teamId team id
	 * @param tournamentId optional, keep only points from matches in this tournament
	 * @returns `PointResponse[]` - 200
	 */
	teamPoints: (teamId: string, tournamentId?: string) =>
		api
			.get<PointResponse[]>(ApiUrls.Point.teamPoints(teamId), { params: { tournamentId } })
			.then((r) => r.data),

	/**
	 * Sums all points recorded by user as scorer
	 * @param userId user id
	 * @param params optional `tournamentId` and `matchId` filters (AND) - omit both for all-time
	 * total
	 * @returns total as `number` - 200
	 */
	userScore: (userId: string, params?: PointScope) =>
		api.get<number>(ApiUrls.Point.userRecorded(userId), { params }).then((r) => r.data),
};
