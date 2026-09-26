<script setup lang="ts">
import NavBar from './NavBar.vue'
import ListPanel from './ListPanel.vue'
import { mockMatches, FILTER_BY_STATE, type MatchRow } from '../data/mockMatches'
import { mockTournaments, type TournamentRow } from '../data/mockTournaments'
import type { ListFilter } from '../data/filters'
import type { NavTab } from '../data/nav'

const activeTab: NavTab = 'home'

function classifyMatch(match: MatchRow): ListFilter {
  return FILTER_BY_STATE[match.state]
}

function compareMatch(a: MatchRow, b: MatchRow, filter: ListFilter): number {
  // RECENT: most recently finished first. LIVE/FUTURE: soonest start first.
  return filter === 'RECENT'
    ? (b.endDate ?? b.startDate).localeCompare(a.endDate ?? a.startDate)
    : a.startDate.localeCompare(b.startDate)
}

function classifyTournament(tournament: TournamentRow): ListFilter {
  return tournament.filter
}

function compareTournament(a: TournamentRow, b: TournamentRow, filter: ListFilter): number {
  return filter === 'RECENT'
    ? b.endDate.localeCompare(a.endDate)
    : a.startDate.localeCompare(b.startDate)
}

function handleSeeMore(filter: ListFilter) {
  // TODO: navigate to the full list page once that page/route exists
  console.log('see more clicked for', filter)
}
</script>

<template>
  <div class="home">
    <NavBar :active="activeTab" />

    <main class="home__panels">
      <ListPanel
        :items="mockMatches"
        :classify="classifyMatch"
        :compare="compareMatch"
        default-filter="LIVE"
        @see-more="handleSeeMore"
      >
        <template #head>
          <th>Time</th>
          <th>Date</th>
          <th>Match</th>
          <th>Tournament</th>
        </template>
        <template #row="{ item }">
          <template v-if="item">
            <td>{{ item.time }}</td>
            <td>{{ item.date }}</td>
            <td>{{ item.team1 }} - {{ item.team2 }}</td>
            <td>{{ item.tournament }}</td>
          </template>
          <template v-else>
            <td colspan="4">&nbsp;</td>
          </template>
        </template>
      </ListPanel>

      <ListPanel
        :items="mockTournaments"
        :classify="classifyTournament"
        :compare="compareTournament"
        default-filter="LIVE"
        @see-more="handleSeeMore"
      >
        <template #head>
          <th>Sport</th>
          <th>Name</th>
          <th>Dates</th>
          <th>Prize</th>
        </template>
        <template #row="{ item }">
          <template v-if="item">
            <td>{{ item.sport }}</td>
            <td>{{ item.description }}</td>
            <td>{{ item.dateRange }}</td>
            <td>{{ item.prize }}</td>
          </template>
          <template v-else>
            <td colspan="4">&nbsp;</td>
          </template>
        </template>
      </ListPanel>
    </main>
  </div>
</template>

<style scoped>
.home {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.home__panels {
  flex: 1;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 24px;
  padding: 32px 100px;
}

@media (max-width: 900px) {
  .home__panels {
    grid-template-columns: 1fr;
    padding: 24px;
  }
}
</style>
