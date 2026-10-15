import { createRouter, createWebHistory } from 'vue-router'
import HomePage from './screens/HomePage.vue'
import TournamentsPage from './screens/TournamentsPage.vue'
import TournamentCreatePage from './screens/TournamentCreatePage.vue'
import TournamentInfoPage from './screens/TournamentInfoPage.vue'
import MatchesPage from './screens/MatchesPage.vue'
import TeamsPage from './screens/TeamsPage.vue'
import TeamCreatePage from './screens/TeamCreatePage.vue'
import ProfilePage from './screens/ProfilePage.vue'
import AdminPage from './screens/AdminPage.vue'
import TeamInfoPage from './screens/TeamInfoPage.vue'
import MatchInfoPage from './screens/MatchInfoPage.vue'

// router for web history and navigation
export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', name: 'home', component: HomePage },
    { path: '/tournaments', name: 'tournaments', component: TournamentsPage },
    { path: '/tournaments/create', name: 'tournamentCreate', component: TournamentCreatePage },
    {
      path: '/tournaments/:tournamentId/edit',
      name: 'tournamentEdit',
      component: TournamentCreatePage,
      props: true,
    },
    {
      path: '/tournaments/:tournamentId',
      name: 'tournamentInfo',
      component: TournamentInfoPage,
      props: true,
    },
    { path: '/matches', name: 'matches', component: MatchesPage },
    { path: '/matches/:matchId', name: 'matchInfo', component: MatchInfoPage, props: true },
    { path: '/teams', name: 'teams', component: TeamsPage },
    { path: '/teams/create', name: 'teamCreate', component: TeamCreatePage },
    {
      path: '/teams/:teamId/edit',
      name: 'teamEdit',
      component: TeamCreatePage,
      props: (route) => ({
        teamId: route.params.teamId,
        tournamentId: route.query.tournamentId,
      }),
    },
    {
      path: '/teams/:teamId',
      name: 'teamInfo',
      component: TeamInfoPage,
      props: (route) => ({
        teamId: route.params.teamId,
        tournamentId: route.query.tournamentId,
      }),
    },
    { path: '/profile', name: 'profile', component: ProfilePage },
    // profile of any user
    { path: '/profile/:userId', name: 'userProfile', component: ProfilePage, props: true },
    { path: '/admin', name: 'admin', component: AdminPage },
    // unknown url -> home
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
})
