import { ApiUrls } from "../../config/apiUrls";
import { api } from "../../helpers/apiClient";
import type { AddParticipantRequest, ParticipantResponse } from "./bodyClasses";

export const participantApi = {
	/**
	 * Lists participants of tournament
	 * @param tournamentId tournament id
	 * @returns `ParticipantResponse[]` - 200
	 */
	getAll: (tournamentId: string) =>
		api.get<ParticipantResponse[]>(ApiUrls.Participant.getAll(tournamentId)).then((r) => r.data),

	/**
	 * Registers entrant to tournament
	 * @param tournamentId tournament id
	 * @param body `AddParticipantRequest` with `teamId` to register team - omit to register self
	 * @returns `ParticipantResponse` - 200
	 *
	 * Errors: 404 tournament not found, 403 not team member or leader, 409 duplicate participant,
	 *         400 solo/team mismatch or after start or team already registered or team inactive or
	 *         member count mismatch
	 */
	add: (tournamentId: string, body?: AddParticipantRequest) =>
		api
			.post<ParticipantResponse>(ApiUrls.Participant.add(tournamentId), body)
			.then((r) => r.data),

	/**
	 * Approves entrant
	 * @private tournament creator only
	 * @param id participant id
	 * @returns empty - 200
	 *
	 * Errors: 404 not found, 403 not creator, 400 tournament already started
	 */
	approve: (id: string) => api.put(ApiUrls.Participant.approve(id)),

	/**
	 * Rejects entrant
	 * @private tournament creator only
	 * @param id participant id
	 * @returns empty - 200
	 *
	 * Errors: 404 not found, 403 not creator, 400 tournament already started
	 */
	reject: (id: string) => api.put(ApiUrls.Participant.reject(id)),

	/**
	 * Withdraws entrant
	 * @private tournament creator only
	 * @param id participant id
	 * @returns empty - 200
	 *
	 * Errors: 404 not found, 403 not creator, 400 tournament already started
	 */
	delete: (id: string) => api.delete(ApiUrls.Participant.delete(id)),

	/**
	 * Disqualifies entrant mid-tournament (3-0 for opponent)
	 * @private tournament creator only
	 * @param id participant id
	 * @returns empty - 200
	 *
	 * Errors: 404 not found, 403 not creator, 400 participant has no matches yet
	 */
	disqualify: (id: string) => api.put(ApiUrls.Participant.disqualify(id)),
};
