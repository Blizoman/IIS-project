/**
 * @description Defines tournament sorting options and default participant filters.
 */
import type { ParticipantType } from '../sections/tournament/participantType'
import type { SortDir } from './sortCycle'

export type { SortDir }
export type TournamentSortField = 'date' | 'name'

export interface TournamentFilterState {
	sortBy: TournamentSortField | null
	sortDir: SortDir
	types: ParticipantType[]
}

// Default sorting direction for the first click on each sort button.
export const SORT_DEFAULT_DIR: Record<TournamentSortField, SortDir> = {
	date: 'desc',
	name: 'asc',
}

// Start with no sorting and both SOLO and TEAM tournaments selected.
export function defaultTournamentFilter(): TournamentFilterState {
	return { sortBy: null, sortDir: 'desc', types: ['SOLO', 'TEAM'] }
}
