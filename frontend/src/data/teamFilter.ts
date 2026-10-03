import type { SortDir, SortState } from './sortCycle'

export type TeamSortField = 'date' | 'name'

export type TeamFilterState = SortState<TeamSortField>

// first click on a sort button starts in this direction, a second click on the
// same button flips it, a third click turns sorting off again
export const SORT_DEFAULT_DIR: Record<TeamSortField, SortDir> = {
	date: 'desc',
	name: 'asc',
}

export function defaultTeamFilter(): TeamFilterState {
	return { sortBy: null, sortDir: 'desc' }
}
