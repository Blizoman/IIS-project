import { ApiUrls } from "../../config/apiUrls";
import { api, type Page } from "../../helpers/apiClient";
import type { EventState } from "../../states/eventState";
import type {
	MatchParticipantResponse,
	MatchResponse,
	UpdateMatchScheduleRequest,
} from "./bodyClasses";

export interface MatchFilters {
	state?: EventState;
	page?: number;
	size?: number;
}

export const matchApi = {
	getAll: (params?: MatchFilters) =>
		api.get<Page<MatchResponse>>(ApiUrls.Match.GET_ALL, { params }).then((r) => r.data),

	getById: (id: string) => api.get<MatchResponse>(ApiUrls.Match.getById(id)).then((r) => r.data),

	participants: (id: string) =>
		api.get<MatchParticipantResponse[]>(ApiUrls.Match.participants(id)).then((r) => r.data),

	mine: (params?: MatchFilters) =>
		api.get<Page<MatchResponse>>(ApiUrls.Match.MINE, { params }).then((r) => r.data),

	start: (id: string) => api.put(ApiUrls.Match.start(id)),

	end: (id: string) => api.put(ApiUrls.Match.end(id)),

	schedule: (id: string, body: UpdateMatchScheduleRequest) =>
		api.put(ApiUrls.Match.schedule(id), body),
};
