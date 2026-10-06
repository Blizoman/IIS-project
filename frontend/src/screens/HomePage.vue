<script setup lang="ts">
import NavBar from '../components/NavBar.vue'
import ListPanel from '../components/ListPanel.vue'
import { onMounted } from 'vue'
import { getMatchesPage, type MatchRow } from '../data/matches'
import { getTournamentsPage, type TournamentRow } from '../data/tournaments'
import { compareByStartDate, type ListFilter } from '../data/filters'
import type { NavTab } from '../data/nav'
import { useRouter } from 'vue-router'
import { useStatePaging } from '../helpers/useStatePaging'

const activeTab: NavTab = 'home'
const router = useRouter()

// real per-tab backend pages (one request per LIVE/FINISHED/UPCOMING, via
// `state`/`wantedState`) instead of one flat `ALL_PAGE_SIZE` batch filtered
// client-side - that silently hid an entire tab once there were more rows of
// another state than fit in one batch (e.g. FINISHED missing from the first
// 40 once enough LIVE/UPCOMING rows existed)
const { items: matches, loadInitial: loadMatches } = useStatePaging<MatchRow>(getMatchesPage)
const { items: tournaments, loadInitial: loadTournaments } =
  useStatePaging<TournamentRow>(getTournamentsPage)

onMounted(async () => {
  try {
    await Promise.all([loadMatches(), loadTournaments()])
  } catch (e) {
    console.error('failed to load home page data', e)
    //TODO: show some error or something (from TeslaRam, idk what you are doing on FE)
  }
})

function classifyMatch(match: MatchRow): ListFilter {
  return match.filter
}

function classifyTournament(tournament: TournamentRow): ListFilter {
  return tournament.filter
}

function seeMoreMatches(_filter: ListFilter) {
  router.push({ name: 'matches' })
}

function seeMoreTournaments(_filter: ListFilter) {
  router.push({ name: 'tournaments' })
}
</script>

<template>
  <div class="home">
    <NavBar :active="activeTab" />

    <main class="home__panels">
      <ListPanel
        title="Hot Matches"
        :items="matches"
        :classify="classifyMatch"
        :compare="compareByStartDate"
        :col-widths="['30%','30%','15%', '25%']"
        default-filter="LIVE"
        @see-more="seeMoreMatches"
      >
        <template #head>
          <th>Match</th>
          <th>Tournament</th>
          <th>Time</th>
          <th>Date</th>
        </template>
        <template #row="{ item }">
          <template v-if="item">
            <td>{{ item.team1 }} - {{ item.team2 }}</td>
            <td>{{ item.tournament }}</td>
            <td>{{ item.time }}</td>
            <td>{{ item.date }}</td>
          </template>
          <template v-else>
            <td>&nbsp;</td>
            <td>&nbsp;</td>
            <td>&nbsp;</td>
            <td>&nbsp;</td>
          </template>
        </template>
      </ListPanel>

      <ListPanel
        title="Hot Tournaments"
        :items="tournaments"
        :classify="classifyTournament"
        :compare="compareByStartDate"
        :col-widths="['26%', '19%', '30%', '25%']"
        default-filter="LIVE"
        @see-more="seeMoreTournaments"
      >
        <template #head>
          <th>Name</th>
          <th>Sport</th>
          <th>Dates</th>
          <th>Prize</th>
        </template>
        <template #row="{ item }">
          <template v-if="item">
            <td>{{ item.title }}</td>
            <td>{{ item.sport }}</td>
            <td>{{ item.dateRange }}</td>
            <td>{{ item.prize }}</td>
          </template>
          <template v-else>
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
.home {
  height: 100vh;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.home__panels {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 1fr 1fr;
  grid-template-rows: 1fr;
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
