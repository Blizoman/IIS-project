/**
 * @description Defines match sorting options and their default directions.
 */
import type { SortDir, SortState } from './sortCycle'

export type MatchSortField = 'date' | 'tournament'

export type MatchFilterState = SortState<MatchSortField>

// Default sorting direction for the first click on each sort button.
export const SORT_DEFAULT_DIR: Record<MatchSortField, SortDir> = {
	date: 'desc',
	tournament: 'asc',
}

// Start with no explicit sorting.
export function defaultMatchFilter(): MatchFilterState {
	return { sortBy: null, sortDir: 'desc' }
}
