// Shared config for the top navbar so every page can reuse the exact same tabs.
// - NavBar.vue appends it when user is presented as Admin
export type NavTab = 'home' | 'tournaments' | 'matches' | 'teams' | 'profile' | 'admin'

export const navTabs: { id: NavTab; label: string }[] = [
  { id: 'home', label: 'Home' },
  { id: 'tournaments', label: 'Tournaments' },
  { id: 'matches', label: 'Matches' },
  { id: 'teams', label: 'Teams' },
]
