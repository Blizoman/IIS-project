<!--
  @author Andrej Bližnák (xblizna00)  
  @description Displays paginated matches with search, sorting and user-specific filtering.
-->
<script setup lang="ts">
import { persistedReactive, persistedRef } from '../helpers/persistedState'
import NavBar from '../components/NavBar.vue'
import ListPanel from '../components/ListPanel.vue'
import SearchBar from '../components/SearchBar.vue'
import PillButton from '../buttons/PillButton.vue'
import SortButton from '../buttons/SortButton.vue'
import { computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { getMatchesPage, type MatchRow } from '../data/matches'
import { compareByStartDate, type ListFilter } from '../data/filters'
import type { NavTab } from '../data/nav'
import { useDebounced } from '../helpers/debouncedRef'
import { SORT_DEFAULT_DIR, defaultMatchFilter, type MatchSortField } from '../data/matchFilter'
import { toSortParams, toggleSortField } from '../data/sortCycle'
import { useStatePaging } from '../helpers/useStatePaging'
import { useMineToggle } from '../helpers/useMineToggle'
import { isAuthenticated } from '../data/session'

const activeTab: NavTab = 'matches'
const router = useRouter()

// Apply search only after 300 ms without typing to avoid excessive API requests.
const searchQuery = persistedRef('matches.search', '')
const appliedQuery = useDebounced(searchQuery, 300)

// Shared URL-aware filter for matches involving the authenticated user.
const { mineOnly, toggleMineOnly } = useMineToggle('matches')

// Persist sorting preferences and convert them to backend query parameters.
const filter = persistedReactive('matches.filter', defaultMatchFilter())
const sortParams = computed(() => toSortParams(filter, 'date', 'tournament'))

// Maintain independent backend pagination for LIVE, UPCOMING and FINISHED.
const { items: matches, visibleRows, hasMore, loadInitial, seeMore } = useStatePaging((state, page) =>
  getMatchesPage(state, page, appliedQuery.value, mineOnly.value, sortParams.value),
)

// SORTING
const SORT_OPTIONS: { field: MatchSortField; label: string }[] = [
  { field: 'date', label: 'Date' },
  { field: 'tournament', label: 'Name' },
]

function toggleSort(field: MatchSortField) {
  toggleSortField(filter, field, SORT_DEFAULT_DIR)
}

// Keep backend order when sorting is selected; otherwise sort by start date.
function compareMatches(a: MatchRow, b: MatchRow, listFilter: ListFilter): number {
  if (filter.sortBy) return 0

  return compareByStartDate(a, b, listFilter)
}

// (re)load from page 0; search, "My Matches" and sorting are all done by the backend.
// ListPanel keeps its selected tab because it gets :reset-page-token, not a new :key
async function reload() {
  matches.value = []
  try {
    await loadInitial()
  } 
  catch (e) {
    console.error('failed to load matches', e)
  }
}

onMounted(reload)
watch([appliedQuery, mineOnly, sortParams], reload)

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
