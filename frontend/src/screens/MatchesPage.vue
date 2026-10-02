<script setup lang="ts">
import NavBar from '../components/NavBar.vue'
import ListPanel from '../components/ListPanel.vue'
import { onMounted, ref } from 'vue'
import { getMatches, type MatchRow } from '../data/matches'
import { compareByStartDate, type ListFilter } from '../data/filters'
import type { NavTab } from '../data/nav'

const activeTab: NavTab = 'matches'

const matches = ref<MatchRow[]>([])
const visibleRows = ref(20)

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
      <!-- layout only for now, not wired to any filtering/auth yet -->
      <div class="matches__toolbar">
        <input class="matches__search" type="text" placeholder="Search matches" disabled />
        <button type="button" class="matches__btn" disabled>My Matches</button>
      </div>

      <ListPanel
        title="Matches"
        :items="matches"
        :classify="classify"
        :compare="compareByStartDate"
        :max-rows="visibleRows"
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
            <td colspan="4">&nbsp;</td>
          </template>
        </template>
      </ListPanel>
    </main>
  </div>
</template>

<style scoped>
.matches {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.matches__body {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 32px 100px;
}

.matches__toolbar {
  display: flex;
  gap: 12px;
}

.matches__search {
  flex: 1;
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  background: var(--color-surface);
  color: var(--color-text);
  padding: 10px 14px;
  font: inherit;
}

.matches__btn {
  border: none;
  border-radius: var(--radius);
  background: var(--color-primary);
  color: var(--color-primary-text);
  font-weight: 700;
  padding: 10px 18px;
  cursor: pointer;
}

@media (max-width: 900px) {
  .matches__body {
    padding: 24px;
  }
}
</style>
