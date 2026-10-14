<!--
  @author Andrej Bližnák (xblizna00)
  @description Displays home page previews of matches and tournaments.
-->
<script setup lang="ts">
import NavBar from '../components/NavBar.vue'
import ListPanel from '../components/ListPanel.vue'
import { onMounted, ref } from 'vue'
import { getMatchesPage, type MatchRow } from '../data/matches'
import { getTournamentsPage, type TournamentRow } from '../data/tournaments'
import { compareByStartDate, type ListFilter } from '../data/filters'
import type { NavTab } from '../data/nav'
import { useRouter } from 'vue-router'
import { useStatePaging } from '../helpers/useStatePaging'

const activeTab: NavTab = 'home'
const router = useRouter()

// Load separate backend pages for each event state to avoid missing results.
const { items: matches, loadInitial: loadMatches } = useStatePaging<MatchRow>(getMatchesPage)
const { items: tournaments, loadInitial: loadTournaments } = useStatePaging<TournamentRow>(getTournamentsPage)

// shown above the panels when loading fails
const error = ref<string | null>(null)

onMounted(async () => {
  try {
    await Promise.all([loadMatches(), loadTournaments()])
  } 
  catch (e) {
    console.error('failed to load home page data', e)
    error.value = 'Failed to load matches and tournaments'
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

    <p v-if="error" class="home__error">{{ error }}</p>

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

.home__error {
  margin: 16px 100px 0;
  color: var(--color-live);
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
  .home__error {
    margin: 16px 24px 0;
  }

  .home__panels {
    grid-template-columns: 1fr;
    padding: 24px;
  }
}
</style>
