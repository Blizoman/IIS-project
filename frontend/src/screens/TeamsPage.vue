<script setup lang="ts">
import NavBar from '../components/NavBar.vue'
import SearchBar from '../components/SearchBar.vue'
import AddButton from '../components/AddButton.vue'
import SortButton from '../components/SortButton.vue'
import { computed, onMounted, reactive, ref } from 'vue'
import { getTeams, type TeamRow } from '../data/teams'
import type { NavTab } from '../data/nav'
import { matchesQuery } from '../helpers/search'
import { SORT_DEFAULT_DIR, defaultTeamFilter, type TeamSortField } from '../data/teamFilter'
import { toggleSortField } from '../data/sortCycle'

const activeTab: NavTab = 'teams'

const MAX_ROWS = 20

const teams = ref<TeamRow[]>([])
const searchQuery = ref('')

// reactive, not staged behind an "Apply" button - same pattern as Tournaments/Matches
const filter = reactive(defaultTeamFilter())

const SORT_OPTIONS: { field: TeamSortField; label: string }[] = [
  { field: 'date', label: 'Date' },
  { field: 'name', label: 'Name' },
]

function toggleSort(field: TeamSortField) {
  toggleSortField(filter, field, SORT_DEFAULT_DIR)
}

const filteredTeams = computed(() => {
  const list = teams.value.filter((t) => matchesQuery(searchQuery.value, t.name, t.captain))
  if (!filter.sortBy) return list

  const dir = filter.sortDir === 'asc' ? 1 : -1
  const field = filter.sortBy

  // "date" sorts by createdAt, which is a placeholder '-' for every team until the
  // backend exposes Team.creationDate (see data/teams.ts) - harmless no-op until then
  return [...list].sort((a, b) =>
    field === 'name' ? dir * a.name.localeCompare(b.name) : dir * a.createdAt.localeCompare(b.createdAt),
  )
})

onMounted(async () => {
  try {
    teams.value = await getTeams()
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
const rows = computed<(TeamRow | null)[]>(() => {
  const list = filteredTeams.value.slice(0, MAX_ROWS)
  return Array.from({ length: MAX_ROWS }, (_, i) => list[i] ?? null)
})
</script>

<template>
  <div class="teams">
    <NavBar :active="activeTab" />

    <main class="teams__body">
      <div class="teams__toolbar">
        <SearchBar v-model="searchQuery" placeholder="Search teams" :grow="2" />

        <SortButton
          v-for="opt in SORT_OPTIONS"
          :key="opt.field"
          :label="opt.label"
          :active="filter.sortBy === opt.field"
          :dir="filter.sortDir"
          style="flex: 0.5 1 0; min-width: 160px"
          @click="toggleSort(opt.field)"
        />

        <AddButton />
      </div>

      <section class="teams__panel">
        <div class="teams__header">
          <span class="teams__header-accent" />
          <h2 class="teams__title">Teams</h2>
        </div>

        <table class="teams__table">
          <thead>
            <tr>
              <th>Logo</th>
              <th>Name</th>
              <th>Captain</th>
              <th>Created</th>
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
                <td>{{ team.captain }}</td>
                <td>{{ team.createdAt }}</td>
              </template>
              <template v-else>
                <td>&nbsp;</td>
                <td>&nbsp;</td>
                <td>&nbsp;</td>
                <td>&nbsp;</td>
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
  height: 100vh;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.teams__body {
  flex: 1;
  min-height: 0;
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

.teams__header {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 16px;
  background: var(--color-nav-bg);
  border-bottom: 1px solid var(--color-border);
}

.teams__header-accent {
  width: 4px;
  height: 16px;
  border-radius: 2px;
  background: var(--color-primary);
}

.teams__title {
  margin: 0;
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: var(--color-text);
}

.teams__table {
  /* overridden from table layout to flex so all MAX_ROWS rows get a truly
     equal, fixed share of the panel height - the browser's native table
     row-height algorithm doesn't guarantee that (rows ended up uneven and
     the panel scrolled instead of fitting exactly) */
  display: flex;
  flex-direction: column;
  width: 100%;
  flex: 1;
  min-height: 0;
  font-size: 18px;
}

.teams__table thead,
.teams__table tbody {
  display: flex;
  flex-direction: column;
  width: 100%;
}

.teams__table tbody {
  flex: 1;
  min-height: 0;
}

.teams__table tr {
  display: flex;
  align-items: center;
  width: 100%;
}

.teams__table th,
.teams__table td {
  display: flex;
  align-items: center;
  padding: 0 36px;
}

.teams__table th:first-child,
.teams__table td:first-child {
  flex: 0 0 96px;
}

.teams__table th:nth-child(2),
.teams__table td:nth-child(2) {
  flex: 1.4;
}

.teams__table th:nth-child(3),
.teams__table td:nth-child(3) {
  flex: 1;
}

.teams__table th:last-child,
.teams__table td:last-child {
  flex: 1;
}

.teams__table th {
  text-align: left;
  padding-top: 8px;
  padding-bottom: 8px;
  color: var(--color-text-muted);
  border-bottom: 1px solid var(--color-border);
}

.teams__row {
  /* equal share of the panel height, so exactly MAX_ROWS rows always fill it
     with no scroll and no row-to-row height drift */
  flex: 1 1 0;
  min-height: 0;
}

.teams__row td {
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
