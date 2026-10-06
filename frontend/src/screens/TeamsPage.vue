<script setup lang="ts">
import NavBar from '../components/NavBar.vue'
import SearchBar from '../components/SearchBar.vue'
import AddButton from '../components/AddButton.vue'
import SortButton from '../components/SortButton.vue'
import PillButton from '../components/PillButton.vue'
import ListPanelGeneric from '../components/ListPanelGeneric.vue'
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getTeamsPage, type TeamRow } from '../data/teams'
import type { NavTab } from '../data/nav'
import { matchesQuery } from '../helpers/search'
import { PAGE_SIZE } from '../helpers/useStatePaging'
import {
  SORT_DEFAULT_DIR,
  defaultTeamFilter,
  type TeamSortField,
  type TeamStatus,
} from '../data/teamFilter'
import { toggleSortField } from '../data/sortCycle'
import { teamLogoSrc } from '../helpers/teamIcons'

const activeTab: NavTab = 'teams'

const router = useRouter()

// every team, loaded fully up front (see loadAll) so the Active/Inactive toggle
// and the pager both work over the real, complete dataset
const teams = ref<TeamRow[]>([])
// true while loadAll is still fetching backend pages - passed as this panel's
// has-more so the pager's Next button isn't falsely enabled past real data
const loading = ref(true)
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

function toggleStatus(status: TeamStatus) {
  if (filter.statuses.includes(status)) {
    // keep at least one active - turning both off would just show nothing
    if (filter.statuses.length > 1) filter.statuses = filter.statuses.filter((s) => s !== status)
  } else {
    filter.statuses = [...filter.statuses, status]
  }
}

// search and the Active/Inactive toggle both stay client-side, over the fully
// loaded team list - the backend has no "inactive only" filter, only "active
// only", so narrowing this per-status server-side isn't an option here
const filteredTeams = computed(() =>
  teams.value.filter(
    (t) =>
      filter.statuses.includes(t.isActive ? 'ACTIVE' : 'INACTIVE') &&
      matchesQuery(searchQuery.value, t.name, t.captain),
  ),
)

function compareTeams(a: TeamRow, b: TeamRow): number {
  if (!filter.sortBy) return 0

  const dir = filter.sortDir === 'asc' ? 1 : -1
  return filter.sortBy === 'name'
    ? dir * a.name.localeCompare(b.name)
    : dir * a.creationDate.localeCompare(b.creationDate)
}

// fetches every backend page up front - needed because the Active/Inactive
// toggle filters client-side: paging lazily (one backend page per "Next" click)
// left the pager thinking there was only one page of e.g. Inactive teams (since
// that's all that had been loaded so far, out of many more active-first pages),
// while "has more" stayed true, so Next kept fetching page after page that got
// filtered away instead of ever stopping where the real, filtered data does
async function loadAll() {
  let page = 0
  let hasMore = true
  try {
    while (hasMore) {
      const result = await getTeamsPage(page)
      teams.value.push(...result.rows)
      hasMore = result.hasMore
      page++
    }
  } catch (e) {
    console.error('failed to load teams', e)
  } finally {
    loading.value = false
  }
}

onMounted(loadAll)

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

        <PillButton
          label="Active"
          :active="filter.statuses.includes('ACTIVE')"
          style="flex: 0.5 1 0; min-width: 160px"
          @click="toggleStatus('ACTIVE')"
        />
        <PillButton
          label="Inactive"
          :active="filter.statuses.includes('INACTIVE')"
          style="flex: 0.5 1 0; min-width: 160px"
          @click="toggleStatus('INACTIVE')"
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
        :col-widths="['96px', '', '', '', '120px']"
        :has-more="loading"
        @row-click="openTeam"
      >
        <template #head>
          <th>Logo</th>
          <th>Name</th>
          <th>Captain</th>
          <th>Created</th>
          <th>Status</th>
        </template>
        <template #row="{ item }">
          <template v-if="item">
            <td><img :src="teamLogoSrc(item.logo, item.id)" alt="" class="teams__logo" /></td>
            <td>{{ item.name }}</td>
            <td>{{ item.captain }}</td>
            <td>{{ item.createdAt }}</td>
            <td
              class="teams__status"
              :class="item.isActive ? 'teams__status--active' : 'teams__status--inactive'"
            >
              {{ item.isActive ? 'Active' : 'Inactive' }}
            </td>
          </template>
          <template v-else>
            <td>&nbsp;</td>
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
  flex-wrap: wrap;
  gap: 12px;
}

.teams__status--active {
  color: var(--color-text);
  font-weight: 700;
}

.teams__status--inactive {
  color: var(--color-live);
  font-weight: 700;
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
