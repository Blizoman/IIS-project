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
		const val EMAIL = 64
		const val PASSWORD = 128
	}
	
	object Team {
		const val NAME = 16
	}
}
