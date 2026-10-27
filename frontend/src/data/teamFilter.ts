/**
 * @description Defines team sorting options and the default Active/Inactive status filter.
 */
import type { SortDir, SortState } from './sortCycle'

export type TeamSortField = 'date' | 'name'

export type TeamStatus = 'ACTIVE' | 'INACTIVE'

export interface TeamFilterState extends SortState<TeamSortField> {
	// which statuses are shown - toggled independently via the Active/Inactive pills
	statuses: TeamStatus[]
}

// first click on a sort button starts in this direction, a second click on the
// same button flips it, a third click turns sorting off again
export const SORT_DEFAULT_DIR: Record<TeamSortField, SortDir> = {
	date: 'desc',
	name: 'asc',
}

export function defaultTeamFilter(): TeamFilterState {
	return { sortBy: null, sortDir: 'desc', statuses: ['ACTIVE'] }
}
