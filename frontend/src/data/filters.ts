// The LIVE / RECENT / FUTURE three-way toggle, shared by every list panel
// (matches, tournaments, ...) - not tied to any one entity.
export type ListFilter = 'LIVE' | 'RECENT' | 'FUTURE'

export const LIST_FILTERS: ListFilter[] = ['LIVE', 'RECENT', 'FUTURE']

// Shared sort for every list panel: always order by startDate.
// LIVE/FUTURE -> soonest start first. RECENT -> most recently started first.
export function compareByStartDate<T extends { startDate: string }>(
  a: T,
  b: T,
  filter: ListFilter,
): number {
  return filter === 'RECENT'
    ? b.startDate.localeCompare(a.startDate)
    : a.startDate.localeCompare(b.startDate)
}
