/**
 * @description Defines minimal and maximal values for each column.
 */
/** How many chars are allowed to be in specific column */
export const ColumnMaxSize = {
	Tournament: {
		TITLE: 32,
		SPORT: 32,
		DESCRIPTION: 512,
		PRIZE: 64,
		PEOPLE_IN_TEAM_MAX: 16,
	},
	User: {
		NICKNAME: 16,
		PASSWORD: 128,
	},
	Team: {
		NAME: 16,
		LOGO: 9,
	},
	Point: {
		VALUE: 2048,
	},
}

/** How many chars are required at least in specific column */
export const ColumnMinSize = {
	User: {
		NICKNAME: 4,
		PASSWORD: 8,
	},
	Team: {
		NAME: 4,
		LOGO: 0,
	},
	Tournament: {
		TITLE: 8,
		SPORT: 4,
		PRIZE: 4,
		PEOPLE_IN_TEAM_MIN: 1,
	},
	Point: {
		VALUE: 1,
	},
}
