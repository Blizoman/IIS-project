import type { ParticipantType } from '../sections/tournament/participantType'
import type { SortDir } from './sortCycle'

export type { SortDir }
export type TournamentSortField = 'date' | 'name'

export interface TournamentFilterState {
	sortBy: TournamentSortField | null
	sortDir: SortDir
	types: ParticipantType[]
}

// first click on a sort button starts in this direction, a second click on the
// same button flips it, a third click turns sorting off again
export const SORT_DEFAULT_DIR: Record<TournamentSortField, SortDir> = {
	date: 'desc',
	name: 'asc',
}

export function defaultTournamentFilter(): TournamentFilterState {
	return { sortBy: null, sortDir: 'desc', types: ['SOLO', 'TEAM'] }
}
