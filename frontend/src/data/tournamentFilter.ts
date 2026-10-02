import type { ParticipantType } from '../sections/tournament/participantType'
import type { SortDir } from './sortCycle'

export type { SortDir }
export type TournamentSortField = 'date' | 'name' | 'prize'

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
	prize: 'desc',
}

export function defaultTournamentFilter(): TournamentFilterState {
	return { sortBy: null, sortDir: 'desc', types: ['SOLO', 'TEAM'] }
}

/**
 * Prize is free text ("100 EUR", "Medaila", "Pohar a diplom", "Trofej", ...) - only
 * amounts written as "<number> EUR" are sortable as money. Everything else returns
 * -1, so non-monetary prizes consistently land at one end regardless of direction
 * instead of being ordered randomly against each other.
 */
export function parsePrizeValue(prize: string): number {
	const match = /([\d]+(?:[.,]\d+)?)\s*eur/i.exec(prize)
	return match ? parseFloat(match[1].replace(',', '.')) : -1
}
