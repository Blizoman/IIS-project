// Mock data standing in for the real `/tournament/getAll` endpoint (see
// docs/ENDPOINTS.md) until the API is wired up.
//
// Real TournamentResponse has no explicit LIVE/RECENT/FUTURE state - that
// will need to be derived from `startDate`/`endDate` vs "now" once we read
// from the API. The mock rows below bake the `filter` in directly instead,
// same as mockMatches.ts does with `state`, so the demo doesn't depend on
// the machine's current date.
import type { ListFilter } from './filters'

export interface TournamentRow {
  id: string
  sport: string
  description: string
  dateRange: string
  prize: string
  startDate: string
  endDate: string
  filter: ListFilter
}

function pad(n: number): string {
  return n.toString().padStart(2, '0')
}

function fmt(d: Date): string {
  return `${pad(d.getDate())}.${pad(d.getMonth() + 1)}.${d.getFullYear()}`
}

function buildTournament(index: number, filter: ListFilter, dayOffset: number): TournamentRow {
  const start = new Date(2027, 7, 26)
  start.setDate(start.getDate() + dayOffset)
  const end = new Date(start)
  end.setDate(end.getDate() + 2)

  const sports = ['Chess', 'Darts', 'FIFA', 'Table tennis']

  return {
    id: `${filter}-${index}`,
    sport: sports[index % sports.length],
    description: `${sports[index % sports.length]} Cup #${index + 1}`,
    dateRange: `${fmt(start)} - ${fmt(end)}`,
    prize: `${(index + 1) * 50} EUR`,
    startDate: start.toISOString(),
    endDate: end.toISOString(),
    filter,
  }
}

export const mockTournaments: TournamentRow[] = [
  // 3 currently running
  ...Array.from({ length: 3 }, (_, i) => buildTournament(i, 'LIVE', -1)),
  // 18 already finished on purpose - proves the panel only ever shows the top 15
  ...Array.from({ length: 18 }, (_, i) => buildTournament(i, 'RECENT', -5 - i)),
  // only 4 upcoming on purpose - proves empty rows pad the rest of the panel
  ...Array.from({ length: 4 }, (_, i) => buildTournament(i, 'FUTURE', 3 + i * 2)),
]
