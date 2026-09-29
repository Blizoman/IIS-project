import { ApiUrls } from "../../config/apiUrls";
import { api } from "../../helpers/apiClient";
import type { AddParticipantRequest, ParticipantResponse } from "./bodyClasses";

export const participantApi = {
	getAll: (tournamentId: string) =>
		api.get<ParticipantResponse[]>(ApiUrls.Participant.getAll(tournamentId)).then((r) => r.data),

	add: (tournamentId: string, body?: AddParticipantRequest) =>
		api
			.post<ParticipantResponse>(ApiUrls.Participant.add(tournamentId), body)
			.then((r) => r.data),

	approve: (id: string) => api.put(ApiUrls.Participant.approve(id)),

	reject: (id: string) => api.put(ApiUrls.Participant.reject(id)),

	delete: (id: string) => api.delete(ApiUrls.Participant.delete(id)),

	disqualify: (id: string) => api.put(ApiUrls.Participant.disqualify(id)),
};
