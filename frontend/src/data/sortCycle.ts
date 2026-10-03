export type SortDir = 'asc' | 'desc'

export interface SortState<F extends string> {
	sortBy: F | null
	sortDir: SortDir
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
