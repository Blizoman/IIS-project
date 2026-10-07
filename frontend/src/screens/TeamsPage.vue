<script setup lang="ts">
import NavBar from '../components/NavBar.vue'
import SearchBar from '../components/SearchBar.vue'
import AddButton from '../components/AddButton.vue'
import SortButton from '../components/SortButton.vue'
import PillButton from '../components/PillButton.vue'
import ListPanelGeneric from '../components/ListPanelGeneric.vue'
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { getTeamsPage, type TeamRow } from '../data/teams'
import type { NavTab } from '../data/nav'
import { useDebounced } from '../helpers/debouncedRef'
import { PAGE_SIZE } from '../helpers/useStatePaging'
import { isAuthenticated } from '../data/session'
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

// one backend page at a time, per the current Active/Inactive selection -
// real lazy paging now that the backend supports a real tristate filter
// (`wantActive`: omit = all, true = only active, false = only inactive)
const teams = ref<TeamRow[]>([])
const nextPage = ref(0)
const hasMore = ref(true)
let loadingPage = false
// bound to the input, reflects every keystroke immediately
const searchQuery = ref('')
// the query actually sent to the backend - updates 300ms after typing stops,
// so a fast typist doesn't fire a request per keystroke
const appliedQuery = useDebounced(searchQuery, 300)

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

// derives the backend `wantActive` param from the two toggle pills - both (or
// neither, which can't actually happen, see toggleStatus) on means "all"
const wantActiveParam = computed<boolean | undefined>(() => {
  const active = filter.statuses.includes('ACTIVE')
  const inactive = filter.statuses.includes('INACTIVE')
  return active === inactive ? undefined : active
})

function compareTeams(a: TeamRow, b: TeamRow): number {
  if (!filter.sortBy) return 0

  const dir = filter.sortDir === 'asc' ? 1 : -1
  return filter.sortBy === 'name'
    ? dir * a.name.localeCompare(b.name)
    : dir * a.creationDate.localeCompare(b.creationDate)
}

// fetches the next backend page for the current status selection - called by
// the pager's "Next" once it reaches the loaded frontier
async function loadNext() {
  if (!hasMore.value || loadingPage) return
  loadingPage = true
  try {
    const result = await getTeamsPage(nextPage.value, wantActiveParam.value, appliedQuery.value)
    teams.value.push(...result.rows)
    hasMore.value = result.hasMore
    nextPage.value++
  } catch (e) {
    console.error('failed to load teams', e)
  } finally {
    loadingPage = false
  }
}

// starts over from page 0 for a (new) status selection
async function resetAndLoad() {
  teams.value = []
  nextPage.value = 0
  hasMore.value = true
  await loadNext()
}

onMounted(resetAndLoad)
// search runs server-side (`wantedNameQuery`) so it covers every team, not
// just the pages already loaded - any change to the status filter or the
// (debounced) query restarts paging from page 0
watch([wantActiveParam, appliedQuery], resetAndLoad)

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

        <AddButton v-if="isAuthenticated" @click="router.push({ name: 'teamCreate' })" />
      </div>

      <ListPanelGeneric
        :key="`${wantActiveParam}-${appliedQuery}`"
        title="Teams"
        class="teams__panel"
        pager
        :items="teams"
        :compare="compareTeams"
        :max-rows="PAGE_SIZE"
        :col-widths="['96px', '', '', '', '160px']"
        :has-more="hasMore"
        @see-more="loadNext"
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
.teams :deep(.panel__row:not(.panel__row--empty)) {
  cursor: pointer;
}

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

.teams__status--active,
.teams__status--inactive {
  /* column widened to 160px (above) so "Inactive" always fits in full -
     this just documents the intent locally, it doesn't fight anything:
     ListPanelGeneric's shared cell rule already sets white-space: nowrap,
     this column just needed more width, not different wrapping behavior */
  white-space: nowrap;
  font-weight: 700;
}

.teams__status--active {
  color: var(--color-text);
}

.teams__status--inactive {
  color: var(--color-live);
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
