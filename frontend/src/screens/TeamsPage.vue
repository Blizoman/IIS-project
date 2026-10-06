<script setup lang="ts">
import NavBar from '../components/NavBar.vue'
import SearchBar from '../components/SearchBar.vue'
import AddButton from '../components/AddButton.vue'
import SortButton from '../components/SortButton.vue'
import ListPanelGeneric from '../components/ListPanelGeneric.vue'
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getTeamsPage, type TeamRow } from '../data/teams'
import type { NavTab } from '../data/nav'
import { matchesQuery } from '../helpers/search'
import { PAGE_SIZE } from '../helpers/useStatePaging'
import { SORT_DEFAULT_DIR, defaultTeamFilter, type TeamSortField } from '../data/teamFilter'
import { toggleSortField } from '../data/sortCycle'
import { teamLogoSrc } from '../helpers/teamIcons'

const activeTab: NavTab = 'teams'

const router = useRouter()

// every team loaded so far, grows with each backend page
const teams = ref<TeamRow[]>([])
const nextPage = ref(0)
const hasMore = ref(true)
const searchQuery = ref('')

// reactive, not staged behind an "Apply" button - same pattern as Tournaments/Matches
const filter = reactive(defaultTeamFilter())

const SORT_OPTIONS: { field: TeamSortField; label: string }[] = [
  { field: 'date', label: 'Date' },
  { field: 'name', label: 'Name' },
]

function toggleSort(field: TeamSortField) {
  toggleSortField(filter, field, SORT_DEFAULT_DIR)
}

// search stays client-side, over loaded teams only
const filteredTeams = computed(() =>
  teams.value.filter((t) => matchesQuery(searchQuery.value, t.name, t.captain)),
)

function compareTeams(a: TeamRow, b: TeamRow): number {
  if (!filter.sortBy) return 0

  const dir = filter.sortDir === 'asc' ? 1 : -1
  return filter.sortBy === 'name'
    ? dir * a.name.localeCompare(b.name)
    : dir * a.creationDate.localeCompare(b.creationDate)
}

async function loadNext() {
  if (!hasMore.value) return

  try {
    const result = await getTeamsPage(nextPage.value)
    teams.value.push(...result.rows)
    hasMore.value = result.hasMore
    nextPage.value++
  } catch (e) {
    console.error('failed to load teams', e)
  }
}

onMounted(loadNext)

function openTeam(team: TeamRow) {
  router.push({ name: 'teamInfo', params: { teamId: team.id } })
}
</script>

<template>
  <div class="teams">
    <NavBar :active="activeTab" />

    <main class="teams__body">
      <div class="teams__toolbar">
        <SearchBar v-model="searchQuery" placeholder="Search teams" :grow="2" />

        <SortButton
          v-for="opt in SORT_OPTIONS"
          :key="opt.field"
          :label="opt.label"
          :active="filter.sortBy === opt.field"
          :dir="filter.sortDir"
          style="flex: 0.5 1 0; min-width: 160px"
          @click="toggleSort(opt.field)"
        />

        <AddButton />
      </div>

      <ListPanelGeneric
        title="Teams"
        class="teams__panel"
        pager
        :items="filteredTeams"
        :compare="compareTeams"
        :max-rows="PAGE_SIZE"
        :col-widths="['96px', '', '', '']"
        :has-more="hasMore"
        @see-more="loadNext"
        @row-click="openTeam"
      >
        <template #head>
          <th>Logo</th>
          <th>Name</th>
          <th>Captain</th>
          <th>Created</th>
        </template>
        <template #row="{ item }">
          <template v-if="item">
            <td><img :src="teamLogoSrc(item.logo, item.id)" alt="" class="teams__logo" /></td>
            <td>{{ item.name }}</td>
            <td>{{ item.captain }}</td>
            <td>{{ item.createdAt }}</td>
          </template>
          <template v-else>
            <td>&nbsp;</td>
            <td>&nbsp;</td>
            <td>&nbsp;</td>
            <td>&nbsp;</td>
          </template>
        </template>
      </ListPanelGeneric>
    </main>
  </div>
</template>

<style scoped>
.teams {
  height: 100vh;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.teams__body {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 32px 100px;
}

.teams__toolbar {
  display: flex;
  gap: 12px;
}

.teams__logo {
  /* same height as one text line, so logo cell highlights as tall as others */
  width: 1lh;
  height: 1lh;
  border-radius: 50%;
  object-fit: cover;
  display: block;
  margin: 0 auto;
}

@media (max-width: 900px) {
  .teams__body {
    padding: 24px;
  }
}
</style>
