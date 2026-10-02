<script setup lang="ts">
import NavBar from '../components/NavBar.vue'
import ListPanel from '../components/ListPanel.vue'
import { onMounted, ref } from 'vue'
import { getTournaments, type TournamentRow } from '../data/tournaments'
import { compareByStartDate, type ListFilter } from '../data/filters'
import type { NavTab } from '../data/nav'

const activeTab: NavTab = 'tournaments'

const tournaments = ref<TournamentRow[]>([])
const visibleRows = ref(20)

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
</script>

<template>
  <div class="tournaments">
    <NavBar :active="activeTab" />

    <main class="tournaments__body">
      <!-- Left filter panel: layout only for now, not wired to any filtering yet -->
      <aside class="tournaments__filters">
        <div class="tournaments__filter-group">
          <span class="tournaments__filter-label">Date</span>
        </div>
        <div class="tournaments__filter-group">
          <span class="tournaments__filter-label">Solo / Team</span>
        </div>
        <div class="tournaments__filter-group">
          <span class="tournaments__filter-label">Search</span>
        </div>
        <div class="tournaments__filter-group">
          <span class="tournaments__filter-label">Sort</span>
        </div>
      </aside>

      <section class="tournaments__list">
        <div class="tournaments__toolbar">
          <input class="tournaments__search" type="text" placeholder="Search tournaments" disabled />
          <button type="button" class="tournaments__btn" disabled>My Tournaments</button>
          <button type="button" class="tournaments__btn tournaments__btn--add" disabled>+</button>
        </div>

        <ListPanel
          title="Tournaments"
          :items="tournaments"
          :classify="classify"
          :compare="compareByStartDate"
          :max-rows="visibleRows"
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
              <td colspan="6">&nbsp;</td>
            </template>
          </template>
        </ListPanel>
      </section>
    </main>
  </div>
</template>

<style scoped>
.tournaments {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.tournaments__body {
  flex: 1;
  display: grid;
  grid-template-columns: 220px 1fr;
  gap: 24px;
  padding: 32px 100px;
}

.tournaments__filters {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 16px;
  align-self: start;
}

.tournaments__filter-label {
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.04em;
  color: var(--color-text-muted);
}

.tournaments__list {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 0;
}

.tournaments__toolbar {
  display: flex;
  gap: 12px;
}

.tournaments__search {
  flex: 1;
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  background: var(--color-surface);
  color: var(--color-text);
  padding: 10px 14px;
  font: inherit;
}

.tournaments__btn {
  border: none;
  border-radius: var(--radius);
  background: var(--color-primary);
  color: var(--color-primary-text);
  font-weight: 700;
  padding: 10px 18px;
  cursor: pointer;
}

.tournaments__btn--add {
  padding: 10px 16px;
}

@media (max-width: 900px) {
  .tournaments__body {
    grid-template-columns: 1fr;
    padding: 24px;
  }
}
</style>
