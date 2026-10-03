<script setup lang="ts">
import { computed } from 'vue'
import HomePage from './screens/HomePage.vue'
import TournamentsPage from './screens/TournamentsPage.vue'
import MatchesPage from './screens/MatchesPage.vue'
import TeamsPage from './screens/TeamsPage.vue'
import ProfilePage from './screens/ProfilePage.vue'
import { currentTab } from './helpers/navigation'

// TEMPORARY: see helpers/navigation.ts - swap for vue-router <RouterView/> later.
const pages = {
  home: HomePage,
  tournaments: TournamentsPage,
  matches: MatchesPage,
  teams: TeamsPage,
  profile: ProfilePage,
}

const activePage = computed(() => pages[currentTab.value])
</script>

<template>
  <component :is="activePage" />
</template>
