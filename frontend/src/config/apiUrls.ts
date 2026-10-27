/**
 * @description Backend paths - `UPPER_CASE` are fixed paths, camelCase are functions taking ids and returning path				
 */
export const ApiUrls = {
	Tournament: {
		GET_ALL: '/tournament/getAll',
		MINE_PARTICIPATED: '/tournament/mineParticipated',
		MINE_CREATED: '/tournament/mineCreated',
		getById: (id: string) => `/tournament/${id}`,
		matches: (id: string) => `/tournament/${id}/matches`,
		CREATE: '/tournament/create',
		start: (id: string) => `/tournament/${id}/start`,
		changeDescription: (id: string) => `/tournament/${id}/description`,
		changePrize: (id: string) => `/tournament/${id}/prize`,
		changeSchedule: (id: string) => `/tournament/${id}/schedule`,
		approve: (id: string) => `/tournament/${id}/approve`,
		reject: (id: string) => `/tournament/${id}/reject`,
		delete: (id: string) => `/tournament/${id}`,
	},

	Participant: {
		getAll: (tournamentId: string) => `/tournament/${tournamentId}/getAllParticipants`,
		add: (tournamentId: string) => `/tournament/${tournamentId}/addParticipant`,
		approve: (id: string) => `/participant/${id}/approve`,
		reject: (id: string) => `/participant/${id}/reject`,
		delete: (id: string) => `/participant/${id}`,
		disqualify: (id: string) => `/participant/${id}/disqualify`,
	},

	User: {
		PING_LOGGED_IN: '/user/ping-logged-in',
		LOGIN: '/user/login',
		LOGOUT: '/user/logout',
		REGISTER: '/user/register',
		ME: '/user/me',
		GET_ALL: '/user/getAll',
		getById: (id: string) => `/user/${id}`,
		NICKNAME: '/user/me/nickname',
		PASSWORD: '/user/me/password',
		teams: (id: string) => `/user/${id}/teams`,
		tournamentsAsPlayer: (id: string) => `/user/${id}/tournaments/as-player`,
		tournamentsCreated: (id: string) => `/user/${id}/tournaments/created`,
		matches: (id: string) => `/user/${id}/matches`,
	},

	UserAsAdmin: {
		activate: (id: string) => `/userAsAdmin/${id}/activate`,
		deactivate: (id: string) => `/userAsAdmin/${id}/deactivate`,
		makeAdmin: (id: string) => `/userAsAdmin/${id}/make-admin`,
		removeAdmin: (id: string) => `/userAsAdmin/${id}/remove-admin`,
	},

	Team: {
		GET_ALL: '/team/getAll',
		getById: (id: string) => `/team/${id}`,
		CREATE: '/team/create',
		name: (id: string) => `/team/${id}/name`,
		logo: (id: string) => `/team/${id}/logo`,
		delete: (id: string) => `/team/${id}`,
	},

	TeamMember: {
		getAll: (teamId: string) => `/team/${teamId}/members`,
		add: (teamId: string) => `/team/${teamId}/members`,
		remove: (teamId: string, userId: string) => `/team/${teamId}/members/${userId}`,
	},

	Match: {
		GET_ALL: '/match/getAll',
		getById: (id: string) => `/match/${id}`,
		participants: (id: string) => `/match/${id}/participants`,
		MINE: '/match/mine',
		start: (id: string) => `/match/${id}/start`,
		end: (id: string) => `/match/${id}/end`,
		schedule: (id: string) => `/match/${id}/schedule`,
	},

	Point: {
		allPoints: (matchId: string) => `/match/${matchId}/allPoints`,
		create: (matchId: string) => `/match/${matchId}/point`,
		delete: (id: string) => `/point/${id}`,
		teamScore: (teamId: string) => `/team/${teamId}/points`,
		teamPoints: (teamId: string) => `/team/${teamId}/points/list`,
		userRecorded: (userId: string) => `/user/${userId}/pointsScored`,
	},
}
