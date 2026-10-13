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

/**
 * Converts `state` to backend sort params
 * @param dateField field sorted by date on backend
 * @param nameField field sorted by name on backend
 * @returns `SortParams` with selected field in its direction, others `NONE`
 */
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

/**
 * Click cycle for a sort button: off -> field's default direction -> flipped
 * direction -> off. Picking a different field always restarts at its own default
 * direction. Shared by every screen with Date/Name/... sort buttons (Tournaments,
 * Matches, ...) so the click behavior stays identical everywhere.
 */
export function toggleSortField<F extends string>(
	state: SortState<F>,
	field: F,
	defaultDir: Record<F, SortDir>,
): void {
	if (state.sortBy !== field) {
		state.sortBy = field
		state.sortDir = defaultDir[field]
	} else if (state.sortDir === defaultDir[field]) {
		state.sortDir = state.sortDir === 'asc' ? 'desc' : 'asc'
	} else {
		state.sortBy = null
	}
}
