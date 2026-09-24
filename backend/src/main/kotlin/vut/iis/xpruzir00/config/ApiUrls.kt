package vut.iis.xpruzir00.config

object ApiUrls {
	object Tournament {
		private const val BASE = "/tournament"
		
		const val GET_ALL = "$BASE/getAll"
		const val GET_BY_ID = "$BASE/{id}"
		const val MATCHES = "$BASE/{id}/matches"
		const val CREATE = "$BASE/create"
		const val GENERATE_MATCHES = "$BASE/{id}/generateMatches"
		const val CHANGE_DESCRIPTION = "$BASE/{id}/description"
		const val CHANGE_PRIZE = "$BASE/{id}/prize"
		const val CHANGE_SCHEDULE = "$BASE/{id}/schedule"
		const val APPROVE = "$BASE/{id}/approve"
		const val REJECT = "$BASE/{id}/reject"
		const val DELETE = "$BASE/{id}"
	}
	
	object Participant {
		const val GET_ALL = "/tournament/{id}/getAllParticipants"
		const val ADD = "/tournament/{id}/addParticipant"
		
		private const val BASE = "/participant"
		
		const val APPROVE = "$BASE/{id}/approve"
		const val REJECT = "$BASE/{id}/reject"
	}
	
	object User {
		private const val BASE = "/user"
		
		const val LOGIN = "$BASE/login"
		const val LOGOUT = "$BASE/logout"
		const val REGISTER = "$BASE/register"
		const val ME = "$BASE/me"
		const val GET_BY_ID = "$BASE/{id}"
		const val NICKNAME = "$BASE/me/nickname"
		const val PASSWORD = "$BASE/me/password"
	}
	
	object UserAsAdmin {
		const val BASE = "/userAsAdmin"

		const val GET_ALL = "$BASE/getAll"
		const val ACTIVATE = "$BASE/{id}/activate"
		const val DEACTIVATE = "$BASE/{id}/deactivate"
		const val MAKE_ADMIN = "$BASE/{id}/make-admin"
		const val REMOVE_ADMIN = "$BASE/{id}/remove-admin"
	}
	
	object Team {
		private const val BASE = "/team"
		
		const val GET_ALL = "$BASE/getAll"
		const val GET_BY_ID = "$BASE/{id}"
		const val CREATE = "$BASE/create"
		const val NAME = "$BASE/{id}/name"
		const val LOGO = "$BASE/{id}/logo"
		const val ACTIVATE = "$BASE/{id}/activate"
		const val DEACTIVATE = "$BASE/{id}/deactivate"
	}
	
	object TeamMember {
		private const val BASE = "/team/{id}/members"
		
		const val GET_ALL_TEAM_MEMBERS = BASE
		const val ADD = BASE
		const val DEACTIVATE = "$BASE/{userId}/deactivate"
	}
	
	object Match {
		private const val BASE = "/match"
		
		const val GET_BY_ID = "$BASE/{id}"
		const val PARTICIPANTS = "$BASE/{id}/participants"
		const val MINE = "$BASE/mine"
		const val STATE = "$BASE/{id}/state"
		const val SCHEDULE = "$BASE/{id}/schedule"
	}
	
	object Point {
		const val ALL_POINTS = "/match/{id}/allPoints"
		const val CREATE = "/match/{id}/point"
		const val DELETE = "/point/{id}"
	}
	
	object Miscs {
		const val PING = "/ping"
	}
}
