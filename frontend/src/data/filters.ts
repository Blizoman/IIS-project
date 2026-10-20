/**
 * @description Defines list filters, date sorting and date/time formatting utilities.
 */
import type { EventState } from '../states/eventState'

// The LIVE / FINISHED / UPCOMING three-way toggle, shared by every list panel
// (matches, tournaments, ...) - not tied to any one entity.
export type ListFilter = 'LIVE' | 'FINISHED' | 'UPCOMING'

export const LIST_FILTERS: ListFilter[] = ['LIVE', 'FINISHED', 'UPCOMING']

// Sort finished events newest first, other events by earliest start date.
export function compareByStartDate<T extends { startDate: string }>(
  a: T,
  b: T,
  filter: ListFilter,
): number {
  return filter === 'FINISHED'
    ? b.startDate.localeCompare(a.startDate)
    : a.startDate.localeCompare(b.startDate)
}

// Map backend event states to frontend list filters.
export const FILTER_BY_STATE: Record<EventState, ListFilter> = {
  ONGOING: 'LIVE',
  FINISHED: 'FINISHED',
  NOT_STARTED: 'UPCOMING',
}

// Pad single-digit numbers with a leading zero.
function pad(n: number): string {
  return n.toString().padStart(2, '0')
}

/** Format an ISO date as DD.MM.YYYY. */
export function formatDate(iso: string): string {
  const d = new Date(iso)
  return `${pad(d.getDate())}.${pad(d.getMonth() + 1)}.${d.getFullYear()}`
}

/** Format an ISO date as DD.MM. */
export function formatDateMeet(iso: string): string {
  const d = new Date(iso)
  return `${pad(d.getDate())}.${pad(d.getMonth() + 1)}`
}

/** Format an ISO date-time as HH:MM. */
export function formatTime(iso: string): string {
  const d = new Date(iso)
  return `${pad(d.getHours())}:${pad(d.getMinutes())}`
}
