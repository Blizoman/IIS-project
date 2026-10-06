import type { EventState } from '../states/eventState'

// The LIVE / FINISHED / UPCOMING three-way toggle, shared by every list panel
// (matches, tournaments, ...) - not tied to any one entity.
export type ListFilter = 'LIVE' | 'FINISHED' | 'UPCOMING'

export const LIST_FILTERS: ListFilter[] = ['LIVE', 'FINISHED', 'UPCOMING']

// Shared sort for every list panel: always order by startDate.
// LIVE/UPCOMING -> soonest start first. FINISHED -> most recently started first.
export function compareByStartDate<T extends { startDate: string }>(
  a: T,
  b: T,
  filter: ListFilter,
): number {
  return filter === 'FINISHED'
    ? b.startDate.localeCompare(a.startDate)
    : a.startDate.localeCompare(b.startDate)
}

/** Maps backend `EventState` to list toggle `ListFilter` */
export const FILTER_BY_STATE: Record<EventState, ListFilter> = {
  ONGOING: 'LIVE',
  FINISHED: 'FINISHED',
  NOT_STARTED: 'UPCOMING',
}

/**
 * Left-pads number to 2 digits
 * @param n number to pad
 * @returns padded string
 */
function pad(n: number): string {
  return n.toString().padStart(2, '0')
}

/**
 * Formats ISO date-time as `DD.MM.YYYY`
 * @param iso ISO date-time string
 * @returns formatted date in local time
 */
export function formatDate(iso: string): string {
  const d = new Date(iso)
  return `${pad(d.getDate())}.${pad(d.getMonth() + 1)}.${d.getFullYear()}`
}

/**
 * Formats ISO date-time as `DD.MM.YYYY`
 * @param iso ISO date-time string
 * @returns formatted date in local time
 */
export function formatDateMeet(iso: string): string {
  const d = new Date(iso)
  return `${pad(d.getDate())}.${pad(d.getMonth() + 1)}`
}

/**
 * Formats ISO date-time as `HH:MM`
 * @param iso ISO date-time string
 * @returns formatted time in local time
 */
export function formatTime(iso: string): string {
  const d = new Date(iso)
  return `${pad(d.getHours())}:${pad(d.getMinutes())}`
}
