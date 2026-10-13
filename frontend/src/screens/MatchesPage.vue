<script setup lang="ts">
import { persistedReactive, persistedRef } from '../helpers/persistedState'
import NavBar from '../components/NavBar.vue'
import ListPanel from '../components/ListPanel.vue'
import SearchBar from '../components/SearchBar.vue'
import PillButton from '../components/PillButton.vue'
import SortButton from '../components/SortButton.vue'
import { computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getMatchesPage, type MatchRow } from '../data/matches'
import { compareByStartDate, type ListFilter } from '../data/filters'
import type { NavTab } from '../data/nav'
import { useDebounced } from '../helpers/debouncedRef'
import { SORT_DEFAULT_DIR, defaultMatchFilter, type MatchSortField } from '../data/matchFilter'
import { toSortParams, toggleSortField } from '../data/sortCycle'
import { useStatePaging } from '../helpers/useStatePaging'
import { isAuthenticated } from '../data/session'

// mark matches as active tab on navbar
const activeTab: NavTab = 'matches'

// router for navigation, route for reading/writing ?mine in the URL
const router = useRouter()
const route = useRoute()

// bound to the input immediately; the backend call uses the debounced value
// below so a fast typist doesn't fire a request per keystroke
const searchQuery = persistedRef('matches.search', '')
const appliedQuery = useDebounced(searchQuery, 300)

// `/match/mine` (matches the user plays, directly or via a team) vs the
// public `/match/getAll` - unlike tournaments there's only the one "mine"
// relationship, no separate created/participating split. Router-addressable
// (?mine=true), so ProfilePage's "My Matches" can link straight into it -
// same pattern as TeamsPage/TournamentsPage.
const mineOnly = persistedRef('matches.mine', false)
// link with ?mine=true wins over the remembered value; logged out can't have "mine"
if (route.query.mine === 'true') mineOnly.value = true
if (!isAuthenticated.value) mineOnly.value = false

// callback for My Matches button
function toggleMineOnly() {
  mineOnly.value = !mineOnly.value
}

// keeps the URL in sync so the current mode survives a refresh/share,
// without polluting browser history on every toggle click
watch(mineOnly, (mine) => {
  router.replace({ query: { ...route.query, mine: mine ? 'true' : undefined } })
})

// logging out while "My Matches" is active would otherwise keep firing a
// now-unauthorized request. The other direction matters too: a hard
// navigation straight to `?mine=true` mounts this page before
// `refreshSession()` (fire-and-forget, see main.ts) has resolved, so
// `isAuthenticated` is still false when `mineOnly`'s initial value is
// computed above - re-check the URL once the session actually comes back.
watch(isAuthenticated, (authenticated) => {
  if (!authenticated) mineOnly.value = false
  else if (route.query.mine === 'true') mineOnly.value = true
})

// reactive, not staged behind an "Apply" button - same pattern as TournamentsPage
const filter = persistedReactive('matches.filter', defaultMatchFilter())

// backend `sortDate`/`sortName` of the selected sort button
const sortParams = computed(() => toSortParams(filter, 'date', 'tournament'))

// paged loading of matches from backend, separately for LIVE/FINISHED/UPCOMING
const { items: matches, visibleRows, hasMore, loadInitial, seeMore } = useStatePaging((state, page) =>
  getMatchesPage(state, page, appliedQuery.value, mineOnly.value, sortParams.value),
)

// sort buttons shown in the toolbar
const SORT_OPTIONS: { field: MatchSortField; label: string }[] = [
  { field: 'date', label: 'Date' },
  { field: 'tournament', label: 'Name' },
]

// callback for sort buttons, clicking the same one again flips the direction
function toggleSort(field: MatchSortField) {
  toggleSortField(filter, field, SORT_DEFAULT_DIR)
}

// Date/Name sort buttons are sorted by backend, keeps its order then. Otherwise
// default LIVE/FINISHED/UPCOMING date order. "Name" sorts by tournament, since a
// match has no single name of its own (Team1 vs Team2 is two names, not one).
function compareMatches(a: MatchRow, b: MatchRow, listFilter: ListFilter): number {
  if (filter.sortBy) return 0

  return compareByStartDate(a, b, listFilter)
}

// load first page of matches
onMounted(async () => {
  try {
    await loadInitial()
  } catch (e) {
    console.error('failed to load matches', e)
  }
})

// search runs server-side (`wantedTournamentTitleQuery`) so it covers every
// match, not just the pages already loaded - a new query OR toggling "My
// Matches" restarts paging from page 0, but (via :reset-page-token on
// ListPanel, not a :key remount) leaves the selected LIVE/FINISHED/UPCOMING
// tab alone
watch([appliedQuery, mineOnly, sortParams], async () => {
  matches.value = []
  try {
    await loadInitial()
  } catch (e) {
    console.error('failed to load matches', e)
  }
})

// which tab (LIVE/FINISHED/UPCOMING) the match belongs to
function classify(match: MatchRow): ListFilter {
  return match.filter
}

// clicking a row opens the match detail
function openMatch(match: MatchRow) {
  router.push({ name: 'matchInfo', params: { matchId: match.id } })
}
</script>

<template>
  <div class="matches">
    <!-- NAVBAR -->
    <NavBar :active="activeTab" />

    <!-- SITE BODY -->
    <main class="matches__body">
      <!-- TOOLBAR -->
      <div class="matches__toolbar">
        <!-- SEARCH -->
        <SearchBar v-model="searchQuery" placeholder="Search matches" :grow="2" />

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

        <!-- MY MATCHES FILTER, only for logged-in users -->
        <PillButton
          v-if="isAuthenticated"
          label="My Matches"
          :active="mineOnly"
          style="flex: 0.5 1 0; min-width: 160px"
          @click="toggleMineOnly"
        />
      </div>

      <!-- LIST OF MATCHES -->
      <ListPanel
        :reset-page-token="`${appliedQuery}-${mineOnly}-${sortParams.sortDate}-${sortParams.sortName}`"
        title="Matches"
        :items="matches"
        :classify="classify"
        :compare="compareMatches"
        :max-rows="visibleRows"
        :has-more="hasMore"
        pager
        :col-widths="['30%', '28%', '15%', '15%', '12%']"
        default-filter="LIVE"
        persist-key="matches"
        @see-more="seeMore"
        @row-click="openMatch"
      >
        <template #head>
          <th>Match</th>
          <th>Tournament</th>
          <th>Time</th>
          <th>Date</th>
          <th>Score</th>
        </template>
        <template #row="{ item }">
          <template v-if="item">
            <td>{{ item.team1 }} - {{ item.team2 }}</td>
            <td>{{ item.tournament }}</td>
            <td>{{ item.time }}</td>
            <td>{{ item.date }}</td>
            <td>{{ item.score }}</td>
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
.matches :deep(.panel__row:not(.panel__row--empty)) {
  cursor: pointer;
}

.matches {
  height: 100vh;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.matches__body {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 32px 100px;
}

.matches__toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
</style>
