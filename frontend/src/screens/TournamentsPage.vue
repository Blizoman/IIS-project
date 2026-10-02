<script setup lang="ts">
import NavBar from '../components/NavBar.vue'
import ListPanel from '../components/ListPanel.vue'
import SearchBar from '../components/SearchBar.vue'
import PillButton from '../components/PillButton.vue'
import SortButton from '../components/SortButton.vue'
import AddButton from '../components/AddButton.vue'
import { computed, onMounted, reactive, ref } from 'vue'
import { getTournaments, type TournamentRow } from '../data/tournaments'
import { compareByStartDate, type ListFilter } from '../data/filters'
import type { NavTab } from '../data/nav'
import { matchesQuery } from '../helpers/search'
import {
  SORT_DEFAULT_DIR,
  defaultTournamentFilter,
  parsePrizeValue,
  type TournamentSortField,
} from '../data/tournamentFilter'
import type { ParticipantType } from '../sections/tournament/participantType'

const activeTab: NavTab = 'tournaments'

const tournaments = ref<TournamentRow[]>([])
const visibleRows = ref(20)
const searchQuery = ref('')

// reactive, not staged behind an "Apply" button - every click below updates the
// list immediately through the filteredTournaments/compareTournaments computeds
const filter = reactive(defaultTournamentFilter())

const SORT_OPTIONS: { field: TournamentSortField; label: string }[] = [
  { field: 'date', label: 'Date' },
  { field: 'name', label: 'Name' },
  { field: 'prize', label: 'Prize' },
]

// cycle: off -> default direction -> flipped direction -> off
function toggleSort(field: TournamentSortField) {
  if (filter.sortBy !== field) {
    filter.sortBy = field
    filter.sortDir = SORT_DEFAULT_DIR[field]
  } else if (filter.sortDir === SORT_DEFAULT_DIR[field]) {
    filter.sortDir = filter.sortDir === 'asc' ? 'desc' : 'asc'
  } else {
    filter.sortBy = null
  }
}

function toggleType(type: ParticipantType) {
  if (filter.types.includes(type)) {
    // keep at least one active - turning both off would just show nothing
    if (filter.types.length > 1) filter.types = filter.types.filter((t) => t !== type)
  } else {
    filter.types = [...filter.types, type]
  }
}

onMounted(async () => {
  try {
    tournaments.value = await getTournaments()
  } catch (e) {
    console.error('failed to load tournaments', e)
  }
})

function classify(tournament: TournamentRow): ListFilter {
  return tournament.filter
}

function seeMore() {
  visibleRows.value = Math.min(visibleRows.value + 20, Math.max(tournaments.value.length, 20))
}

const participantTypeLabel: Record<TournamentRow['participantType'], string> = {
  SOLO: 'Solo',
  TEAM: 'Team',
}

const stateLabel: Record<TournamentRow['state'], string> = {
  NOT_STARTED: 'Upcoming',
  ONGOING: 'Live',
  FINISHED: 'Finished',
}

// search by name, sport, type (Solo/Team) or state - any field containing the query matches,
// further narrowed by the Solo/Team toggle buttons
const filteredTournaments = computed(() =>
  tournaments.value.filter(
    (t) =>
      filter.types.includes(t.participantType) &&
      matchesQuery(
        searchQuery.value,
        t.title,
        t.sport,
        participantTypeLabel[t.participantType],
        stateLabel[t.state],
      ),
  ),
)

// Date/Name/Prize sort buttons override the default LIVE/RECENT/FUTURE date order
function compareTournaments(a: TournamentRow, b: TournamentRow, listFilter: ListFilter): number {
  const dir = filter.sortDir === 'asc' ? 1 : -1

  if (filter.sortBy === 'date') return dir * a.startDate.localeCompare(b.startDate)
  if (filter.sortBy === 'name') return dir * a.title.localeCompare(b.title)
  if (filter.sortBy === 'prize') return dir * (parsePrizeValue(a.prize) - parsePrizeValue(b.prize))

  return compareByStartDate(a, b, listFilter)
}
</script>

<template>
  <div class="tournaments">
    <NavBar :active="activeTab" />

    <main class="tournaments__body">
      <div class="tournaments__toolbar">
        <SearchBar v-model="searchQuery" placeholder="Search tournaments" :grow="2" />

        <SortButton
          v-for="opt in SORT_OPTIONS"
          :key="opt.field"
          :label="opt.label"
          :active="filter.sortBy === opt.field"
          :dir="filter.sortDir"
          style="flex: 0.5 1 0; min-width: 160px"
          @click="toggleSort(opt.field)"
        />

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

        <PillButton
          label="My Tournaments"
          active
          disabled
          style="flex: 0.5 1 0; min-width: 160px"
        />
        <AddButton />
      </div>

      <ListPanel
        title="Tournaments"
        :items="filteredTournaments"
        :classify="classify"
        :compare="compareTournaments"
        :max-rows="visibleRows"
        :col-widths="['12%', '27%', '12%', '22%', '15%', '12%']"
        default-filter="LIVE"
        @see-more="seeMore"
      >
        <template #head>
          <th>Sport</th>
          <th>Name</th>
          <th>Type</th>
          <th>Dates</th>
          <th>Prize</th>
          <th>State</th>
        </template>
        <template #row="{ item }">
          <template v-if="item">
            <td>{{ item.sport }}</td>
            <td>{{ item.title }}</td>
            <td>{{ participantTypeLabel[item.participantType] }}</td>
            <td>{{ item.dateRange }}</td>
            <td>{{ item.prize }}</td>
            <td>{{ stateLabel[item.state] }}</td>
          </template>
          <template v-else>
            <td>&nbsp;</td>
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

@media (max-width: 900px) {
  .tournaments__body {
    padding: 24px;
  }
}
</style>
