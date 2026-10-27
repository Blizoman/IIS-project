/**
 * @description Converts sorting preferences to API parameters and manages sort button cycles.
 */
import type { SortingType } from '../states/sortingType'

export type SortDir = 'asc' | 'desc'

export interface SortState<F extends string> {
	sortBy: F | null
	sortDir: SortDir
}

/** Backend `sortDate` and `sortName` query params */
export interface SortParams {
	sortDate: SortingType
	sortName: SortingType
}

// Convert the selected frontend sort field and direction to backend parameters.
export function toSortParams<F extends string>(
	state: SortState<F>,
	dateField: F,
	nameField: F,
): SortParams {
	const dir: SortingType = state.sortDir === 'asc' ? 'ASC' : 'DESC'
	return {
		sortDate: state.sortBy === dateField ? dir : 'NONE',
		sortName: state.sortBy === nameField ? dir : 'NONE',
	}
}

// Cycle sorting: off -> default direction -> reversed direction -> off.
export function toggleSortField<F extends string>(
	state: SortState<F>,
	field: F,
	defaultDir: Record<F, SortDir>,
): void {
	if (state.sortBy !== field) {
		state.sortBy = field
		state.sortDir = defaultDir[field]
	} 
	else if (state.sortDir === defaultDir[field]) {
		state.sortDir = state.sortDir === 'asc' ? 'desc' : 'asc'
	} 
	else {
		state.sortBy = null
	}
}
