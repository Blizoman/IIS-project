import type { EventState } from '../states/eventState'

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

export const FILTER_BY_STATE: Record<EventState, ListFilter> = {
  ONGOING: 'LIVE',
  FINISHED: 'RECENT',
  NOT_STARTED: 'FUTURE',
}

function pad(n: number): string {
  return n.toString().padStart(2, '0')
}

export function formatDate(iso: string): string {
  const d = new Date(iso)
  return `${pad(d.getDate())}.${pad(d.getMonth() + 1)}.${d.getFullYear()}`
}

export function formatTime(iso: string): string {
  const d = new Date(iso)
  return `${pad(d.getHours())}:${pad(d.getMinutes())}`
}
