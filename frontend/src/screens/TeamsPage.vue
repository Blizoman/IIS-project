<!--
  @author Andrej Bližnák (xblizna00)
  @description Displays paginated teams with search, sorting, status and user-specific filters.
-->
<script setup lang="ts">
import NavBar from '../components/NavBar.vue'
import SearchBar from '../components/SearchBar.vue'
import AddButton from '../buttons/AddButton.vue'
import SortButton from '../buttons/SortButton.vue'
import PillButton from '../buttons/PillButton.vue'
import ListPanelGeneric from '../components/ListPanelGeneric.vue'
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { getTeamsPage, type TeamRow } from '../data/teams'
import type { NavTab } from '../data/nav'
import { useDebounced } from '../helpers/debouncedRef'
import { PAGE_SIZE } from '../helpers/useStatePaging'
import { isAuthenticated } from '../data/session'
import {
  SORT_DEFAULT_DIR,
  defaultTeamFilter,
  type TeamSortField,
  type TeamStatus,
} from '../data/teamFilter'
import { persistedReactive, persistedRef } from '../helpers/persistedState'
import { toSortParams, toggleSortField } from '../data/sortCycle'
import { useMineToggle } from '../helpers/useMineToggle'
import { teamLogoSrc } from '../helpers/teamIcons'

const activeTab: NavTab = 'teams'
const router = useRouter()

// Apply search only after 300 ms without typing to avoid excessive API requests.
const searchQuery = persistedRef('teams.search', '')
const appliedQuery = useDebounced(searchQuery, 300)

// Shared URL-aware filter for matches involving the authenticated user.
const { mineOnly, toggleMineOnly } = useMineToggle('teams')

// Persist sorting preferences and convert them to backend query parameters.
const filter = persistedReactive('teams.filter', defaultTeamFilter())

// SORTING
const SORT_OPTIONS: { field: TeamSortField; label: string }[] = [
  { field: 'date', label: 'Date' },
  { field: 'name', label: 'Name' },
]

function toggleSort(field: TeamSortField) {
  toggleSortField(filter, field, SORT_DEFAULT_DIR)
}

// backend `sortDate`/`sortName` of the selected sort button
const sortParams = computed(() => toSortParams(filter, 'date', 'name'))

// callback for Active / Inactive buttons
function toggleStatus(status: TeamStatus) {
  if (filter.statuses.includes(status)) {
    // Keep at least one status selected
    if (filter.statuses.length > 1) filter.statuses = filter.statuses.filter((s) => s !== status)
  } 
  else {
    filter.statuses = [...filter.statuses, status]
  }
}

// Map Active/Inactive selection to the backend filter (undefined = both).
const wantActiveParam = computed<boolean | undefined>(() => {
  const active = filter.statuses.includes('ACTIVE')
  const inactive = filter.statuses.includes('INACTIVE')
  return active === inactive ? undefined : active
})

// (Same as MatchesPage but extracted into this component - teams has only one list)
// Track the next backend page for the current filters.
const teams = ref<TeamRow[]>([])
const nextPage = ref(0)
const hasMore = ref(true)
let loadingPage = false
// Ignore responses from requests started before the latest reset.
let generation = 0

// Load the next backend page and ignore outdated responses.
async function loadNext() {
  if (!hasMore.value || loadingPage) return
  loadingPage = true
  const current = generation
  try {
    const result = await getTeamsPage(
      nextPage.value,
      wantActiveParam.value,
      appliedQuery.value,
      mineOnly.value,
      sortParams.value,
    )
    // Discard results if filters changed during the request.
    if (current !== generation) return

    teams.value.push(...result.rows)
    hasMore.value = result.hasMore
    nextPage.value++
  } 
  catch (e) {
    console.error('failed to load teams', e)
  } 
  finally {
    // a newer request owns the flag now, don't unlock it
    if (current === generation) loadingPage = false
  }
}

// Reset pagination and load page 0 after filters change.
async function resetAndLoad() {
  generation++
  loadingPage = false
  teams.value = []
  nextPage.value = 0
  hasMore.value = true
  await loadNext()
}

onMounted(resetAndLoad) // Reload when first moutned
watch([wantActiveParam, mineOnly, appliedQuery, sortParams], resetAndLoad) // reload when val changes

// clicking a row opens the team detail
function openTeam(team: TeamRow) {
  router.push({
    name: 'teamInfo',
    params: { teamId: team.id },
    query: { tournamentId: team.tournamentId ?? undefined },
  })
}
</script>

<template>
  <div class="teams">
    <!-- NAVBAR -->
    <NavBar :active="activeTab" />

    <!-- SITE BODY -->
    <main class="teams__body">
      <!-- TOOLBAR -->
      <div class="teams__toolbar">
        <!-- SEARCH -->
        <SearchBar v-model="searchQuery" placeholder="Search teams" :grow="2" />

        <!-- SORTING -->
        <SortButton
          v-for="opt in SORT_OPTIONS"
          :key="opt.field"
          :label="opt.label"
          :active="filter.sortBy === opt.field"
          :dir="filter.sortDir"
          class="teams__filter-btn"
          @click="toggleSort(opt.field)"
        />

        <!-- ACTIVE / INACTIVE FILTER -->
        <PillButton
          label="Active"
          :active="filter.statuses.includes('ACTIVE')"
          class="teams__filter-btn"
          @click="toggleStatus('ACTIVE')"
        />
        <PillButton
          label="Inactive"
          :active="filter.statuses.includes('INACTIVE')"
          class="teams__filter-btn"
          @click="toggleStatus('INACTIVE')"
        />

        <!-- MY TEAMS FILTER, (only for logged-in users) -->
        <PillButton
          v-if="isAuthenticated"
          label="My Teams"
          :active="mineOnly"
          class="teams__filter-btn"
          @click="toggleMineOnly"
        />

        <!-- CREATE TEAM -->
        <AddButton v-if="isAuthenticated" @click="router.push({ name: 'teamCreate' })" />
      </div>

      <!-- LIST OF TEAMS -->
      <ListPanelGeneric
        :key="`${wantActiveParam}-${appliedQuery}-${mineOnly}-${sortParams.sortDate}-${sortParams.sortName}`"
        title="Teams"
        class="teams__panel"
        pager
        :items="teams"
        :max-rows="PAGE_SIZE"
        :col-widths="['96px', '', '', '', '', '160px']"
        :has-more="hasMore"
        @see-more="loadNext"
        @row-click="openTeam"
      >
        <template #head>
          <th>Logo</th>
          <th>Name</th>
          <th>Tournament</th>
          <th>Captain</th>
          <th>Created</th>
          <th>Status</th>
        </template>
        <template #row="{ item }">
          <template v-if="item">
            <td><img :src="teamLogoSrc(item.logo, item.id)" alt="" class="teams__logo" /></td>
            <td>{{ item.name }}</td>
            <td>{{ item.tournament }}</td>
            <td>{{ item.captain }}</td>
            <td>{{ item.createdAt }}</td>
            <td
              class="teams__status"
              :class="item.isActive ? 'teams__status--active' : 'teams__status--inactive'"
            >
              {{ item.isActive ? 'Active' : 'Inactive' }}
            </td>
          </template>
          
          <!-- empty filler row, keeps the panel height fixed -->
          <template v-else>
            <td>&nbsp;</td>
            <td>&nbsp;</td>
            <td>&nbsp;</td>
            <td>&nbsp;</td>
            <td>&nbsp;</td>
            <td>&nbsp;</td>
          </template>
        </template>
      </ListPanelGeneric>
    </main>
  </div>
</template>

<style scoped>
.teams__filter-btn {
  flex: 0.5 1 0;
  min-width: 160px;
}

.teams :deep(.panel__row:not(.panel__row--empty)) {
  cursor: pointer;
}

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
  flex-wrap: wrap;
  gap: 12px;
}

.teams__status--active,
.teams__status--inactive {
  white-space: nowrap;
  font-weight: 700;
}

.teams__status--active {
  color: var(--color-text);
}

.teams__status--inactive {
  color: var(--color-live);
}

.teams__logo {
  width: 1lh;
  height: 1lh;
  border-radius: 50%;
  object-fit: cover;
  display: block;
  margin: 0 auto;
}
</style>
