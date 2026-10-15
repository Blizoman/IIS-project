<script setup lang="ts">
import NavBar from '../components/NavBar.vue'
import SearchBar from '../components/SearchBar.vue'
import AddButton from '../components/AddButton.vue'
import SortButton from '../components/SortButton.vue'
import PillButton from '../components/PillButton.vue'
import ListPanelGeneric from '../components/ListPanelGeneric.vue'
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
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
import { teamLogoSrc } from '../helpers/teamIcons'

// mark teams as active tab on navbar
const activeTab: NavTab = 'teams'

// router for navigation, route for reading/writing ?mine in the URL
const router = useRouter()
const route = useRoute()

// one backend page at a time, per the current Active/Inactive selection -
// real lazy paging now that the backend supports a real tristate filter
// (`wantActive`: omit = all, true = only active, false = only inactive)
const teams = ref<TeamRow[]>([])
const nextPage = ref(0)
const hasMore = ref(true)
let loadingPage = false
// bound to the input, reflects every keystroke immediately
const searchQuery = persistedRef('teams.search', '')
// the query actually sent to the backend - updates 300ms after typing stops,
// so a fast typist doesn't fire a request per keystroke
const appliedQuery = useDebounced(searchQuery, 300)

// "My Teams" - router-addressable (?mine=true) so ProfilePage can later link
// straight into it. Only meaningful while logged in.
const mineOnly = persistedRef('teams.mine', false)
// link with ?mine=true wins over the remembered value; logged out can't have "mine"
if (route.query.mine === 'true') mineOnly.value = true
if (!isAuthenticated.value) mineOnly.value = false

// callback for My Teams button
function toggleMine() {
  if (!isAuthenticated.value) return
  mineOnly.value = !mineOnly.value
}

// keeps the URL in sync so the current mode survives a refresh/share, without
// polluting browser history on every toggle click
watch(mineOnly, (mine) => {
  router.replace({ query: { ...route.query, mine: mine ? 'true' : undefined } })
})

// logging out while "My Teams" is active would otherwise keep showing a now-
// unauthorized endpoint's stale result. The other direction matters too: a
// hard navigation straight to `?mine=true` mounts this page before
// `refreshSession()` (fire-and-forget, see main.ts) has resolved, so
// `isAuthenticated` is still false when `mineOnly`'s initial value is
// computed above - re-check the URL once the session actually comes back.
watch(isAuthenticated, (authenticated) => {
  if (!authenticated) mineOnly.value = false
  else if (route.query.mine === 'true') mineOnly.value = true
})

// reactive, not staged behind an "Apply" button - same pattern as Tournaments/Matches
const filter = persistedReactive('teams.filter', defaultTeamFilter())

// sort buttons shown in the toolbar
const SORT_OPTIONS: { field: TeamSortField; label: string }[] = [
  { field: 'date', label: 'Date' },
  { field: 'name', label: 'Name' },
]

// callback for sort buttons, clicking the same one again flips the direction
function toggleSort(field: TeamSortField) {
  toggleSortField(filter, field, SORT_DEFAULT_DIR)
}

// backend `sortDate`/`sortName` of the selected sort button
const sortParams = computed(() => toSortParams(filter, 'date', 'name'))

// callback for Active / Inactive buttons
function toggleStatus(status: TeamStatus) {
  if (filter.statuses.includes(status)) {
    // keep at least one active - turning both off would just show nothing
    if (filter.statuses.length > 1) filter.statuses = filter.statuses.filter((s) => s !== status)
  } else {
    filter.statuses = [...filter.statuses, status]
  }
}

// derives the backend `wantActive` param from the two toggle pills - both (or
// neither, which can't actually happen, see toggleStatus) on means "all"
const wantActiveParam = computed<boolean | undefined>(() => {
  const active = filter.statuses.includes('ACTIVE')
  const inactive = filter.statuses.includes('INACTIVE')
  return active === inactive ? undefined : active
})

// fetches the next backend page for the current filters - called by the
// pager's "Next" once it reaches the loaded frontier
async function loadNext() {
  if (!hasMore.value || loadingPage) return
  loadingPage = true
  try {
    const result = await getTeamsPage(
      nextPage.value,
      wantActiveParam.value,
      appliedQuery.value,
      mineOnly.value,
      sortParams.value,
    )
    teams.value.push(...result.rows)
    hasMore.value = result.hasMore
    nextPage.value++
  } catch (e) {
    console.error('failed to load teams', e)
  } finally {
    loadingPage = false
  }
}

// starts over from page 0 for (new) filters
async function resetAndLoad() {
  teams.value = []
  nextPage.value = 0
  hasMore.value = true
  await loadNext()
}

// load first page of teams
onMounted(resetAndLoad)

// search, status, "My Teams" and sorting all run server-side, so changing any
// of them restarts paging from page 0
watch([wantActiveParam, mineOnly, appliedQuery, sortParams], resetAndLoad)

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
          style="flex: 0.5 1 0; min-width: 160px"
          @click="toggleSort(opt.field)"
        />

        <!-- ACTIVE / INACTIVE FILTER -->
        <PillButton
          label="Active"
          :active="filter.statuses.includes('ACTIVE')"
          style="flex: 0.5 1 0; min-width: 160px"
          @click="toggleStatus('ACTIVE')"
        />
        <PillButton
          label="Inactive"
          :active="filter.statuses.includes('INACTIVE')"
          style="flex: 0.5 1 0; min-width: 160px"
          @click="toggleStatus('INACTIVE')"
        />

        <!-- MY TEAMS FILTER, only for logged-in users -->
        <PillButton
          v-if="isAuthenticated"
          label="My Teams"
          :active="mineOnly"
          style="flex: 0.5 1 0; min-width: 160px"
          @click="toggleMine"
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
