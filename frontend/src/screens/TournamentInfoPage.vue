<script setup lang="ts">
import NavBar from '../components/NavBar.vue'
import type { NavTab } from '../data/nav'

// placeholder only - someone else is building the real TournamentInfoPage,
// this just gives TournamentCreatePage somewhere valid to navigate to
defineProps<{
  tournamentId: string
}>()

const activeTab: NavTab = 'tournaments'
</script>

<template>
  <div class="placeholder">
    <NavBar :active="activeTab" />
    <main class="placeholder__body">
      <p>Tournament {{ tournamentId }} - info page coming soon.</p>
    </main>
  </div>
</template>

<style scoped>
.placeholder {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.placeholder__body {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-text-muted);
}
</style>
