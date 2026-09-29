// Shared config for the top navbar so every page can reuse the exact same tabs.
export type NavTab = 'home' | 'tournaments' | 'matches' | 'teams' | 'profile'

export const navTabs: { id: NavTab; label: string }[] = [
  { id: 'home', label: 'Home' },
  { id: 'tournaments', label: 'Tournaments' },
  { id: 'matches', label: 'Matches' },
  { id: 'teams', label: 'Teams' },
]
