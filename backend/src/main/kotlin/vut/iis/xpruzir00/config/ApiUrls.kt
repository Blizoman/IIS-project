package vut.iis.xpruzir00.config

object ApiUrls {
	object Tournament {
		
	}
	
	object Participant {
		
	}
	
	object User {
		private const val BASE = "/user"
		
		const val LOGIN = "$BASE/login"
		const val LOGOUT = "$BASE/logout"
		const val REGISTER = "$BASE/register"
	}
	
	object Team {
		
	}
	
	object TeamMember {
		
	}
	
	object Match {
		
	}
	
	object MatchParticipant {
		
	}
	
	object Point {
		
	}
	
	object Miscs {
		const val PING = "/ping"
	}
}
