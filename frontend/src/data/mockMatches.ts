// Mock data standing in for the real `/tournament/{id}/matches` and `/match/mine`
// endpoints (see docs/ENDPOINTS.md) until the API is wired up.
import type { ListFilter } from './filters'

// Mirrors the backend's MatchState enum.
export type MatchState = 'NOT_STARTED' | 'PLAYING' | 'FINISHED'

export const FILTER_BY_STATE: Record<MatchState, ListFilter> = {
  PLAYING: 'LIVE',
  FINISHED: 'RECENT',
  NOT_STARTED: 'FUTURE',
}

export interface MatchRow {
  id: string
  tournament: string
  team1: string
  team2: string
  time: string
  date: string
  state: MatchState
  startDate: string
  endDate: string | null
}

function pad(n: number): string {
  return n.toString().padStart(2, '0')
}

function buildMatch(index: number, state: MatchState, dayOffset: number): MatchRow {
  const day = new Date(2027, 7, 26) // 26.08.2027 - same date as in the mockup
  day.setDate(day.getDate() + dayOffset)
  const hour = 10 + (index % 8)

  return {
    id: `${state}-${index}`,
    tournament: index % 2 === 0 ? 'TOL / RM' : 'CHESS CUP',
    team1: `Team ${index + 1}`,
    team2: `Team ${index + 2}`,
    time: `${pad(hour)}:00`,
    date: `${pad(day.getDate())}.${pad(day.getMonth() + 1)}.${day.getFullYear()}`,
    state,
    startDate: day.toISOString(),
    endDate: state === 'FINISHED' ? day.toISOString() : null,
  }
}

export const mockMatches: MatchRow[] = [
  // 4 live matches
  ...Array.from({ length: 4 }, (_, i) => buildMatch(i, 'PLAYING', 0)),
  // 20 finished matches on purpose - proves the panel only ever shows the top 15
  ...Array.from({ length: 20 }, (_, i) => buildMatch(i, 'FINISHED', -1 - i)),
  // only 2 upcoming matches on purpose - proves empty rows pad the rest of the panel
  ...Array.from({ length: 2 }, (_, i) => buildMatch(i, 'NOT_STARTED', i + 1)),
]
