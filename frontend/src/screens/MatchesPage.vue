<script setup lang="ts">
import NavBar from '../components/NavBar.vue'
import ListPanel from '../components/ListPanel.vue'
import SearchBar from '../components/SearchBar.vue'
import PillButton from '../components/PillButton.vue'
import { computed, onMounted, ref } from 'vue'
import { getMatches, type MatchRow } from '../data/matches'
import { compareByStartDate, type ListFilter } from '../data/filters'
import type { NavTab } from '../data/nav'
import { matchesQuery } from '../helpers/search'

const activeTab: NavTab = 'matches'

const matches = ref<MatchRow[]>([])
const visibleRows = ref(20)
const searchQuery = ref('')

// search by either team's name or the tournament name
const filteredMatches = computed(() =>
  matches.value.filter((m) => matchesQuery(searchQuery.value, m.team1, m.team2, m.tournament)),
)

onMounted(async () => {
  try {
    matches.value = await getMatches()
  } catch (e) {
    console.error('failed to load matches', e)
  }
})

function classify(match: MatchRow): ListFilter {
  return match.filter
}

function seeMore() {
  visibleRows.value = Math.min(visibleRows.value + 20, Math.max(matches.value.length, 20))
}
</script>

<template>
  <div class="matches">
    <NavBar :active="activeTab" />

    <main class="matches__body">
      <div class="matches__toolbar">
        <SearchBar v-model="searchQuery" placeholder="Search matches" />
        <PillButton label="My Matches" active disabled />
      </div>

      <ListPanel
        title="Matches"
        :items="filteredMatches"
        :classify="classify"
        :compare="compareByStartDate"
        :max-rows="visibleRows"
        :col-widths="['110px', '140px', '', '']"
        default-filter="LIVE"
        @see-more="seeMore"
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
  gap: 12px;
}

@media (max-width: 900px) {
  .matches__body {
    padding: 24px;
  }
}
</style>
