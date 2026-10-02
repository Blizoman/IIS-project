<script setup lang="ts">
import NavBar from '../components/NavBar.vue'
import ListPanel from '../components/ListPanel.vue'
import FilterPanel from '../components/FilterPanel.vue'
import SearchBar from '../components/SearchBar.vue'
import PillButton from '../components/PillButton.vue'
import AddButton from '../components/AddButton.vue'
import { computed, onMounted, ref } from 'vue'
import { getTournaments, type TournamentRow } from '../data/tournaments'
import { compareByStartDate, type ListFilter } from '../data/filters'
import type { NavTab } from '../data/nav'
import { matchesQuery } from '../helpers/search'

const activeTab: NavTab = 'tournaments'

const tournaments = ref<TournamentRow[]>([])
const visibleRows = ref(20)
const searchQuery = ref('')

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

// search by name, sport, type (Solo/Team) or state - any field containing the query matches
const filteredTournaments = computed(() =>
  tournaments.value.filter((t) =>
    matchesQuery(
      searchQuery.value,
      t.title,
      t.sport,
      participantTypeLabel[t.participantType],
      stateLabel[t.state],
    ),
  ),
)
</script>

<template>
  <div class="tournaments">
    <NavBar :active="activeTab" />

    <main class="tournaments__body">
      <FilterPanel />

      <section class="tournaments__list">
        <div class="tournaments__toolbar">
          <SearchBar v-model="searchQuery" placeholder="Search tournaments" />
          <PillButton label="My Tournaments" />
          <AddButton />
        </div>

        <ListPanel
          title="Tournaments"
          :items="filteredTournaments"
          :classify="classify"
          :compare="compareByStartDate"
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
      </section>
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
  display: grid;
  grid-template-columns: 220px 1fr;
  grid-template-rows: 1fr;
  gap: 24px;
  padding: 32px 100px;
}

.tournaments__list {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 0;
  min-height: 0;
}

.tournaments__toolbar {
  display: flex;
  gap: 12px;
}

@media (max-width: 900px) {
  .tournaments__body {
    grid-template-columns: 1fr;
    padding: 24px;
  }
}
</style>
