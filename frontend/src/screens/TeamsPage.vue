<script setup lang="ts">
import NavBar from '../components/NavBar.vue'
import SearchBar from '../components/SearchBar.vue'
import AddButton from '../components/AddButton.vue'
import { computed, onMounted, ref } from 'vue'
import { teamApi } from '../sections/team/teamApi'
import type { TeamResponse } from '../sections/team/bodyClasses'
import type { NavTab } from '../data/nav'

const activeTab: NavTab = 'teams'

const MAX_ROWS = 20

const teams = ref<TeamResponse[]>([])

onMounted(async () => {
  try {
    teams.value = await teamApi.getAll()
  } catch (e) {
    console.error('failed to load teams', e)
  }
})

// backend currently returns bare base64 (no `data:` prefix) for seeded logos -
// wrap it so <img> can actually render it; real uploads that already include
// the prefix are left untouched
function logoSrc(logo: string): string {
  return logo.startsWith('data:') ? logo : `data:image/png;base64,${logo}`
}

// always render MAX_ROWS slots so the panel height stays stable - same trick as
// ListPanel - real paging (not just a 20-row cap) is a later step
const rows = computed<(TeamResponse | null)[]>(() => {
  const list = teams.value.slice(0, MAX_ROWS)
  return Array.from({ length: MAX_ROWS }, (_, i) => list[i] ?? null)
})
</script>

<template>
  <div class="teams">
    <NavBar :active="activeTab" />

    <main class="teams__body">
      <div class="teams__toolbar">
        <SearchBar placeholder="Search teams" />
        <AddButton />
      </div>

      <section class="teams__panel">
        <table class="teams__table">
          <thead>
            <tr>
              <th>Logo</th>
              <th>Name</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(team, i) in rows" :key="team?.id ?? i" class="teams__row">
              <template v-if="team">
                <td>
                  <img v-if="team.logo" :src="logoSrc(team.logo)" alt="" class="teams__logo" />
                  <span v-else class="teams__logo teams__logo--placeholder" />
                </td>
                <td>{{ team.name }}</td>
              </template>
              <template v-else>
                <td colspan="2">&nbsp;</td>
              </template>
            </tr>
          </tbody>
        </table>
      </section>
    </main>
  </div>
</template>

<style scoped>
.teams {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.teams__body {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 32px 100px;
}

.teams__toolbar {
  display: flex;
  gap: 12px;
}

.teams__panel {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  overflow: hidden;
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.teams__table {
  width: 100%;
  border-collapse: collapse;
  font-size: 16px;
  flex: 1;
}

.teams__table th {
  text-align: left;
  padding: 8px 16px;
  color: var(--color-text-muted);
  border-bottom: 1px solid var(--color-border);
  height: 20px;
}

.teams__row td {
  /* no explicit height: same trick as ListPanel, rows divide the flex-grown
     table height evenly across all MAX_ROWS of them */
  padding: 12px 16px;
  border-bottom: 1px solid var(--color-border);
}

.teams__logo {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  object-fit: cover;
  display: block;
}

.teams__logo--placeholder {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: var(--color-border);
  display: block;
}

@media (max-width: 900px) {
  .teams__body {
    padding: 24px;
  }
}
</style>
