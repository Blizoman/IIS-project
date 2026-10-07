// Shared config for the top navbar so every page can reuse the exact same tabs.
// 'admin' deliberately isn't in `navTabs` below - NavBar.vue appends it itself,
// conditionally, only for currentUser.isAdmin (see data/session.ts)
export type NavTab = 'home' | 'tournaments' | 'matches' | 'teams' | 'profile' | 'admin'

export const navTabs: { id: NavTab; label: string }[] = [
  { id: 'home', label: 'Home' },
  { id: 'tournaments', label: 'Tournaments' },
  { id: 'matches', label: 'Matches' },
  { id: 'teams', label: 'Teams' },
]
