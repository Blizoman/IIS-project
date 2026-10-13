<script setup lang="ts">
import { persistedReactive, persistedRef } from '../helpers/persistedState'
import NavBar from '../components/NavBar.vue'
import ListPanel from '../components/ListPanel.vue'
import SearchBar from '../components/SearchBar.vue'
import PillButton from '../components/PillButton.vue'
import SortButton from '../components/SortButton.vue'
import AddButton from '../components/AddButton.vue'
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

// mark tournaments as active tab on navbar
const activeTab: NavTab = 'tournaments'

// router for navigation, route for reading/writing ?scope in the URL
const router = useRouter()
const route = useRoute()

// bound to the input immediately; the backend call uses the debounced value
// below so a fast typist doesn't fire a request per keystroke
const searchQuery = persistedRef('tournaments.search', '')
const appliedQuery = useDebounced(searchQuery, 300)

// read scope from the URL, anything unknown falls back to 'all'
function scopeFromQuery(q: unknown): TournamentScope {
  return q === 'created' || q === 'participating' ? q : 'all'
}

// 'all' (default) / 'created' / 'participating' - maps 1:1 onto getAll/
// mineCreated/mineParticipated, see data/tournaments.ts. Click the active one
// again to go back to 'all' (exclusive, not additive like the Solo/Team pills).
// Router-addressable (?scope=created|participating), so ProfilePage's "My
// Tournaments" can link straight into it - same pattern as TeamsPage's
// ?mine=true.
const scope = ref<TournamentScope>(isAuthenticated.value ? scopeFromQuery(route.query.scope) : 'all')

// callback for Created by me / Participating buttons
function toggleScope(value: TournamentScope) {
  scope.value = scope.value === value ? 'all' : value
}

// keeps the URL in sync so the current scope survives a refresh/share,
// without polluting browser history on every toggle click
watch(scope, (s) => {
  router.replace({ query: { ...route.query, scope: s === 'all' ? undefined : s } })
})

// logging out while a "mine" scope is active would otherwise keep firing
// now-unauthorized requests. The other direction matters too: a hard
// navigation straight to e.g. `?scope=created` mounts this page before
// `refreshSession()` (fire-and-forget, see main.ts) has resolved, so
// `isAuthenticated` is still false when `scope`'s initial value is computed
// above - re-check the URL once the session actually comes back.
watch(isAuthenticated, (authenticated) => {
  if (!authenticated) scope.value = 'all'
  else scope.value = scopeFromQuery(route.query.scope)
})

// reactive, not staged behind an "Apply" button - every click below updates the
// list immediately (filters/sort are sent to the backend)
const filter = persistedReactive('tournaments.filter', defaultTournamentFilter())

// backend `sortDate`/`sortName` of the selected sort button
const sortParams = computed(() => toSortParams(filter, 'date', 'name'))

// backend `wantedParticipantType`: set when only one of the Solo/Team buttons is on, both = all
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

// sort buttons shown in the toolbar
const SORT_OPTIONS: { field: TournamentSortField; label: string }[] = [
  { field: 'date', label: 'Date' },
  { field: 'name', label: 'Name' },
]

// callback for sort buttons, clicking the same one again flips the direction
function toggleSort(field: TournamentSortField) {
  toggleSortField(filter, field, SORT_DEFAULT_DIR)
}

// callback for Solo / Team buttons
function toggleType(type: ParticipantType) {
  if (filter.types.includes(type)) {
    // keep at least one active - turning both off would just show nothing
    if (filter.types.length > 1) filter.types = filter.types.filter((t) => t !== type)
  } else {
    filter.types = [...filter.types, type]
  }
}

// load first page of tournaments
onMounted(async () => {
  try {
    await loadInitial()
  } catch (e) {
    console.error('failed to load tournaments', e)
  }
})

// search runs server-side (`wantedTitleQuery`) so it covers every tournament,
// not just the pages already loaded - a new query OR a new scope restarts
// paging from page 0, but (via :reset-page-token on ListPanel, not a :key
// remount) leaves the currently selected LIVE/FINISHED/UPCOMING tab alone
watch([appliedQuery, scope, sortParams, participantTypeParam], async () => {
  tournaments.value = []
  try {
    await loadInitial()
  } catch (e) {
    console.error('failed to load tournaments', e)
  }
})

// which tab (LIVE/FINISHED/UPCOMING) the tournament belongs to
function classify(tournament: TournamentRow): ListFilter {
  return tournament.filter
}

// labels for the Type column
const participantTypeLabel: Record<TournamentRow['participantType'], string> = {
  SOLO: 'Solo',
  TEAM: 'Team',
}

// Date/Name sort buttons are sorted by backend, keeps its order then, otherwise
// default LIVE/FINISHED/UPCOMING date order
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
          style="flex: 0.5 1 0; min-width: 160px"
          @click="toggleSort(opt.field)"
        />

        <!-- SOLO / TEAM FILTER -->
        <PillButton
          label="Solo"
          :active="filter.types.includes('SOLO')"
          style="flex: 0.5 1 0; min-width: 160px"
          @click="toggleType('SOLO')"
        />
        <PillButton
          label="Team"
          :active="filter.types.includes('TEAM')"
          style="flex: 0.5 1 0; min-width: 160px"
          @click="toggleType('TEAM')"
        />

        <!-- SCOPE FILTER, only for logged-in users -->
        <template v-if="isAuthenticated">
          <PillButton
            label="Created by me"
            :active="scope === 'created'"
            style="flex: 0.5 1 0; min-width: 160px"
            @click="toggleScope('created')"
          />
          <PillButton
            label="Participating"
            :active="scope === 'participating'"
            style="flex: 0.5 1 0; min-width: 160px"
            @click="toggleScope('participating')"
          />
        </template>
        <!-- CREATE TOURNAMENT -->
        <AddButton v-if="isAuthenticated" @click="router.push({ name: 'tournamentCreate' })" />
      </div>

      <!-- LIST OF TOURNAMENTS -->
      <ListPanel
        :reset-page-token="`${appliedQuery}-${scope}-${sortParams.sortDate}-${sortParams.sortName}-${participantTypeParam}`"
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

.tournaments :deep(.panel__row:not(.panel__row--empty)) {
  cursor: pointer;
}
</style>
