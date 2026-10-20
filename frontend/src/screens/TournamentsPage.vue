<!--
  @author Andrej Bližnák (xblizna00)
  @description Displays paginated tournaments with search, sorting, participant type and user-specific filters.
-->
<script setup lang="ts">
import { persistedReactive, persistedRef } from '../helpers/persistedState'
import NavBar from '../components/NavBar.vue'
import ListPanel from '../components/ListPanel.vue'
import SearchBar from '../components/SearchBar.vue'
import PillButton from '../buttons/PillButton.vue'
import SortButton from '../buttons/SortButton.vue'
import AddButton from '../buttons/AddButton.vue'
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getTournamentsPage, type TournamentRow, type TournamentScope } from '../data/tournaments'
import { compareByStartDate, type ListFilter } from '../data/filters'
import type { NavTab } from '../data/nav'
import { useDebounced } from '../helpers/debouncedRef'
import { isAuthenticated } from '../data/session'
import {
  SORT_DEFAULT_DIR,
  defaultTournamentFilter,
  type TournamentSortField,
} from '../data/tournamentFilter'
import { toSortParams, toggleSortField } from '../data/sortCycle'
import { useStatePaging } from '../helpers/useStatePaging'
import type { ParticipantType } from '../sections/tournament/participantType'

const activeTab: NavTab = 'tournaments'

const router = useRouter()
const route = useRoute()

// Apply search only after 300 ms without typing to avoid excessive API requests.
const searchQuery = persistedRef('tournaments.search', '')
const appliedQuery = useDebounced(searchQuery, 300)

// read scope from the URL, anything unknown falls back to 'all'
function scopeFromQuery(q: unknown): TournamentScope {
  return q === 'created' || q === 'participating' ? q : 'all'
}

// Select all, created or participating tournaments using a URL-aware filter.
const scope = ref<TournamentScope>(isAuthenticated.value ? scopeFromQuery(route.query.scope) : 'all')

// click the active scope again to go back to 'all'
function toggleScope(value: TournamentScope) {
  scope.value = scope.value === value ? 'all' : value
}

// keep the URL in sync (replace = no browser history entry per click)
watch(scope, (s) => {
  router.replace({ query: { ...route.query, scope: s === 'all' ? undefined : s } })
})

// Restore the URL scope after login and reset it on logout.
watch(isAuthenticated, (authenticated) => {
  if (!authenticated) scope.value = 'all'
  else scope.value = scopeFromQuery(route.query.scope)
})

// reactive, every click updates the list immediately (no "Apply" button)
const filter = persistedReactive('tournaments.filter', defaultTournamentFilter())

// Convert sorting preferences to backend query parameters
const sortParams = computed(() => toSortParams(filter, 'date', 'name'))

// Send a participant type only when exactly one type is selected.
const participantTypeParam = computed<ParticipantType | undefined>(() =>
  filter.types.length === 1 ? filter.types[0] : undefined,
)

// paged loading of tournaments from backend, separately for LIVE/FINISHED/UPCOMING
const {
  items: tournaments,
  visibleRows,
  hasMore,
  loadInitial,
  seeMore,
} = useStatePaging((state, page) =>
  getTournamentsPage(
    state,
    page,
    appliedQuery.value,
    scope.value,
    sortParams.value,
    participantTypeParam.value,
  ),
)

// SORTING
const SORT_OPTIONS: { field: TournamentSortField; label: string }[] = [
  { field: 'date', label: 'Date' },
  { field: 'name', label: 'Name' },
]

function toggleSort(field: TournamentSortField) {
  toggleSortField(filter, field, SORT_DEFAULT_DIR)
}

// Solo / Team pills
function toggleType(type: ParticipantType) {
  if (filter.types.includes(type)) {
    // Keep at least one participant type selected.
    if (filter.types.length > 1) filter.types = filter.types.filter((t) => t !== type)
  } 
  else {
    filter.types = [...filter.types, type]
  }
}

// changes whenever the list restarts from page 0, ListPanel then resets its pager
const resetPageToken = computed(
  () =>
    `${appliedQuery.value}-${scope.value}-${sortParams.value.sortDate}-${sortParams.value.sortName}-${participantTypeParam.value}`,
)

// Reload tournaments from page 0 when search, scope, type or sorting changes.
async function reload() {
  tournaments.value = []
  try {
    await loadInitial()
  } catch (e) {
    console.error('failed to load tournaments', e)
  }
}

onMounted(reload) // Reload when first loaded
watch([appliedQuery, scope, sortParams, participantTypeParam], reload) // reload when val changes

// which tab (LIVE/FINISHED/UPCOMING) the tournament belongs to
function classify(tournament: TournamentRow): ListFilter {
  return tournament.filter
}

// SOLO / TEAM
const participantTypeLabel: Record<TournamentRow['participantType'], string> = {
  SOLO: 'Solo',
  TEAM: 'Team',
}

// Preserve backend sorting when selected; otherwise sort by start date.
function compareTournaments(a: TournamentRow, b: TournamentRow, listFilter: ListFilter): number {
  // date/name are sorted by backend
  if (filter.sortBy === 'date' || filter.sortBy === 'name') return 0

  return compareByStartDate(a, b, listFilter)
}

// clicking a row opens the tournament detail
function openTournament(tournament: TournamentRow) {
  router.push({ name: 'tournamentInfo', params: { tournamentId: tournament.id } })
}
</script>

<template>
  <div class="tournaments">
    <!-- NAVBAR -->
    <NavBar :active="activeTab" />

    <!-- SITE BODY -->
    <main class="tournaments__body">
      <!-- TOOLBAR -->
      <div class="tournaments__toolbar">
        <!-- SEARCH -->
        <SearchBar v-model="searchQuery" placeholder="Search tournaments" :grow="2" />

        <!-- SORTING -->
        <SortButton
          v-for="opt in SORT_OPTIONS"
          :key="opt.field"
          :label="opt.label"
          :active="filter.sortBy === opt.field"
          :dir="filter.sortDir"
          class="tournaments__filter-btn"
          @click="toggleSort(opt.field)"
        />

        <!-- SOLO / TEAM FILTER -->
        <PillButton
          label="Solo"
          :active="filter.types.includes('SOLO')"
          class="tournaments__filter-btn"
          @click="toggleType('SOLO')"
        />
        <PillButton
          label="Team"
          :active="filter.types.includes('TEAM')"
          class="tournaments__filter-btn"
          @click="toggleType('TEAM')"
        />

        <!-- SCOPE FILTER, only for logged-in users -->
        <template v-if="isAuthenticated">
          <PillButton
            label="Created by me"
            :active="scope === 'created'"
            class="tournaments__filter-btn"
            @click="toggleScope('created')"
          />
          <PillButton
            label="Participating"
            :active="scope === 'participating'"
            class="tournaments__filter-btn"
            @click="toggleScope('participating')"
          />
        </template>
        <!-- CREATE TOURNAMENT -->
        <AddButton v-if="isAuthenticated" @click="router.push({ name: 'tournamentCreate' })" />
      </div>

      <!-- LIST OF TOURNAMENTS -->
      <ListPanel
        :reset-page-token="resetPageToken"
        title="Tournaments"
        :items="tournaments"
        :classify="classify"
        :compare="compareTournaments"
        :max-rows="visibleRows"
        :has-more="hasMore"
        pager
        :col-widths="['30%', '14%', '14%', '25%', '17%']"
        default-filter="LIVE"
        persist-key="tournaments"
        @see-more="seeMore"
        @row-click="openTournament"
      >
        <template #head>
          <th>Name</th>
          <th>Sport</th>
          <th>Type</th>
          <th>Dates</th>
          <th>Prize</th>
        </template>

        <template #row="{ item }">
          <template v-if="item">
            <td>{{ item.title }}</td>
            <td>{{ item.sport }}</td>
            <td>{{ participantTypeLabel[item.participantType] }}</td>
            <td>{{ item.dateRange }}</td>
            <td>{{ item.prize }}</td>
          </template>
          <!-- empty filler row, keeps the panel height fixed -->
          <template v-else>
            <td>&nbsp;</td>
            <td>&nbsp;</td>
            <td>&nbsp;</td>
            <td>&nbsp;</td>
            <td>&nbsp;</td>
          </template>
        </template>
      </ListPanel>
    </main>
  </div>
</template>

<style scoped>
.tournaments {
  height: 100vh;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.tournaments__body {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 32px 100px;
}

.tournaments__toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.tournaments__filter-btn {
  flex: 0.5 1 0;
  min-width: 160px;
}

.tournaments :deep(.panel__row:not(.panel__row--empty)) {
  cursor: pointer;
}
</style>
