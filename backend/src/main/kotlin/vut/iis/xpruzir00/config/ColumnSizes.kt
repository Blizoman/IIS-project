package vut.iis.xpruzir00.config

/** How many chars are allowed to be in specific column */
object ColumnMaxSize {
	object Tournament {
		const val SPORT = 32
		const val DESCRIPTION = 512
		const val PRIZE = 64
	}
	
	object User {
		const val NICKNAME = 16
		const val PASSWORD = 128
	}
	
	object Team {
		const val NAME = 16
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
	}

	object Tournament {
		const val SPORT = 4
		const val PRIZE = 4
	}

	object Point {
		const val VALUE = 0
	}
}
