package vut.iis.xpruzir00.endpointsConfig

/** How many chars are allowed to be in specific column */
object ColumnMaxSize {
	object Tournament {
		const val TITLE = 32
		const val SPORT = 32
		const val DESCRIPTION = 512
		const val PRIZE = 64
		const val PEOPLE_IN_TEAM_MAX = 16
	}
	
	object User {
		const val NICKNAME = 16
		const val PASSWORD = 128
	}
	
	object Team {
		const val NAME = 16
		const val LOGO = 9
	}

	object Point {
		const val VALUE = 2048
	}
}

/** How many chars are required at least in specific column */
object ColumnMinSize {
	object User {
		const val NICKNAME = 4
		const val PASSWORD = 8
	}

	object Team {
		const val NAME = 4
		const val LOGO = 0
	}

	object Tournament {
		const val TITLE = 8
		const val SPORT = 4
		const val PRIZE = 4
		const val PEOPLE_IN_TEAM_MIN = 1
	}

	object Point {
		const val VALUE = 0
	}
}
