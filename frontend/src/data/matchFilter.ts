import type { SortDir, SortState } from './sortCycle'

export type MatchSortField = 'date' | 'tournament'

export type MatchFilterState = SortState<MatchSortField>

// first click on a sort button starts in this direction, a second click on the
// same button flips it, a third click turns sorting off again
export const SORT_DEFAULT_DIR: Record<MatchSortField, SortDir> = {
	date: 'desc',
	tournament: 'asc',
}

export function defaultMatchFilter(): MatchFilterState {
	return { sortBy: null, sortDir: 'desc' }
}
