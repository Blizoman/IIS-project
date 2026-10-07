<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import NavBar from '../components/NavBar.vue'
import SearchBar from '../components/SearchBar.vue'
import PillButton from '../components/PillButton.vue'
import ListPanelGeneric from '../components/ListPanelGeneric.vue'
import type { NavTab } from '../data/nav'
import { currentUser, isAdmin } from '../data/session'
import { useDebounced } from '../helpers/debouncedRef'
import { PAGE_SIZE } from '../helpers/useStatePaging'
import { tournamentApi } from '../sections/tournament/tournamentApi'
import type { TournamentResponse } from '../sections/tournament/bodyClasses'
import type { ApprovedState } from '../states/approvedState'
import { userApi } from '../sections/user/userApi'
import { userAsAdminApi } from '../sections/user/userAsAdminApi'
import type { UserResponse } from '../sections/user/bodyClasses'

const activeTab: NavTab = 'admin'

type AdminSection = 'tournaments' | 'users'
const section = ref<AdminSection>('tournaments')

// ============================================================ Tournaments ===
const APPROVAL_STATES: ApprovedState[] = ['PENDING', 'APPROVED', 'REJECTED']
const selectedApproval = ref<ApprovedState>('PENDING')

const tournamentsByApproval = ref<Record<ApprovedState, TournamentResponse[]>>({
  PENDING: [],
  APPROVED: [],
  REJECTED: [],
})
const loadingTournaments = ref(false)

/**
 * TEMPORARY CLIENT-SIDE FILTERING - DELIBERATELY ISOLATED IN THIS ONE FUNCTION.
 *
 * `/tournament/getAll` has no `wantedApprovedState` query param yet, so there
 * is no way to ask the backend for "only PENDING tournaments" before
 * pagination. Until the backend colleague adds that param, this loads the
 * FULL tournament list (looping through every backend page, same technique
 * as fetchAllTournamentTitles in data/matches.ts) and buckets it by
 * `approvedState` here, client-side. That's an acceptable trade-off for an
 * admin review queue (small, internal, not a public paginated listing) -
 * it is NOT the pattern used for public listings elsewhere in the app (see
 * getTournamentsPage in data/tournaments.ts, which filters server-side
 * BEFORE paginating).
 *
 * TODO(BE): once `wantedApprovedState` exists on `/tournament/getAll`,
 * delete this function (and tournamentsByApproval's "load everything, then
 * bucket" shape) and replace every call site with a direct, per-bucket
 *   tournamentApi.getAll({ wantedApprovedState: selectedApproval.value, page, size })
 * call instead, mirroring the real server-side-paginated pattern already
 * used by TournamentsPage/getTournamentsPage. That's the ONLY place this
 * needs to change - nothing else on this page depends on how the buckets
 * get filled in.
 */
async function loadAllTournamentsByApproval() {
  loadingTournaments.value = true
  try {
    const buckets: Record<ApprovedState, TournamentResponse[]> = {
      PENDING: [],
      APPROVED: [],
      REJECTED: [],
    }
    let page = 0
    let totalPages = 1
    while (page < totalPages) {
      const result = await tournamentApi.getAll({ page, size: 100 })
      for (const t of result.content) buckets[t.approvedState].push(t)
      totalPages = result.totalPages
      page++
    }
    tournamentsByApproval.value = buckets
  } catch (e) {
    console.error('failed to load tournaments', e)
  } finally {
    loadingTournaments.value = false
  }
}

function moveTournament(t: TournamentResponse, newState: ApprovedState) {
  for (const s of APPROVAL_STATES) {
    tournamentsByApproval.value[s] = tournamentsByApproval.value[s].filter((x) => x.id !== t.id)
  }
  tournamentsByApproval.value[newState] = [
    ...tournamentsByApproval.value[newState],
    { ...t, approvedState: newState },
  ]
}

async function approveTournament(t: TournamentResponse) {
  try {
    await tournamentApi.approve(t.id)
    moveTournament(t, 'APPROVED')
  } catch (e) {
    console.error('failed to approve tournament', e)
    alert('Failed to approve tournament')
  }
}

async function rejectTournament(t: TournamentResponse) {
  try {
    await tournamentApi.reject(t.id)
    moveTournament(t, 'REJECTED')
  } catch (e) {
    console.error('failed to reject tournament', e)
    alert('Failed to reject tournament')
  }
}

// ================================================================== Users ===
const userSearchQuery = ref('')
const appliedUserSearch = useDebounced(userSearchQuery, 300)
const users = ref<UserResponse[]>([])
const nextUserPage = ref(0)
const hasMoreUsers = ref(true)
let loadingUserPage = false

async function loadNextUsers() {
  if (!hasMoreUsers.value || loadingUserPage) return
  loadingUserPage = true
  try {
    const result = await userApi.getAll({
      wantedNicknameQuery: appliedUserSearch.value,
      page: nextUserPage.value,
      size: PAGE_SIZE,
    })
    users.value.push(...result.content)
    hasMoreUsers.value = result.number + 1 < result.totalPages
    nextUserPage.value++
  } catch (e) {
    console.error('failed to load users', e)
  } finally {
    loadingUserPage = false
  }
}

async function resetAndLoadUsers() {
  users.value = []
  nextUserPage.value = 0
  hasMoreUsers.value = true
  await loadNextUsers()
}

watch(appliedUserSearch, resetAndLoadUsers)

function isSelf(u: UserResponse): boolean {
  return u.id === currentUser.value?.id
}

// BE already blocks self make-admin/remove-admin (403, see
// UserAsAdminController.setAdmin). Self-deactivate is NOT blocked by the
// backend (setUserActive has no such check) - disabled here anyway, since
// letting an admin lock themselves out is unsafe UX regardless of what the
// API would technically allow.
async function toggleActive(u: UserResponse) {
  if (isSelf(u)) return
  try {
    if (u.isActive) await userAsAdminApi.deactivate(u.id)
    else await userAsAdminApi.activate(u.id)
    u.isActive = !u.isActive
  } catch (e) {
    console.error('failed to change active state', e)
    alert('Failed to update user')
  }
}

async function toggleAdmin(u: UserResponse) {
  if (isSelf(u)) return
  try {
    if (u.isAdmin) await userAsAdminApi.removeAdmin(u.id)
    else await userAsAdminApi.makeAdmin(u.id)
    u.isAdmin = !u.isAdmin
  } catch (e) {
    console.error('failed to change admin role', e)
    alert('Failed to update user')
  }
}

onMounted(async () => {
  await Promise.all([loadAllTournamentsByApproval(), resetAndLoadUsers()])
})
</script>

<template>
  <div class="admin-page">
    <NavBar :active="activeTab" />

    <main v-if="isAdmin" class="admin-main">
      <div class="admin-section-toggle">
        <PillButton
          label="Tournaments"
          :active="section === 'tournaments'"
          @click="section = 'tournaments'"
        />
        <PillButton label="Users" :active="section === 'users'" @click="section = 'users'" />
      </div>

      <section v-if="section === 'tournaments'" class="admin-body">
        <div class="admin-approval-toggle">
          <PillButton
            v-for="s in APPROVAL_STATES"
            :key="s"
            :label="s"
            :active="selectedApproval === s"
            @click="selectedApproval = s"
          />
        </div>

        <ListPanelGeneric
          title="Tournaments"
          :items="tournamentsByApproval[selectedApproval]"
          :col-widths="selectedApproval === 'PENDING' ? ['', '', '', '180px'] : ['', '', '']"
          :row-hover="false"
        >
          <template #head>
            <th>Title</th>
            <th>Sport</th>
            <th>Creator</th>
            <th v-if="selectedApproval === 'PENDING'" class="panel__action-cell"></th>
          </template>
          <template #row="{ item }">
            <template v-if="item">
              <td>{{ item.title }}</td>
              <td>{{ item.sport }}</td>
              <td>{{ item.creatorNickname }}</td>
              <td v-if="selectedApproval === 'PENDING'" class="admin-tournament-actions">
                <button type="button" class="admin-approve" @click="approveTournament(item)">
                  Approve
                </button>
                <button type="button" class="admin-reject" @click="rejectTournament(item)">
                  Reject
                </button>
              </td>
            </template>
          </template>
        </ListPanelGeneric>
      </section>

      <section v-else class="admin-body">
        <SearchBar v-model="userSearchQuery" placeholder="Search users" />

        <ListPanelGeneric
          :key="appliedUserSearch"
          title="Users"
          pager
          :items="users"
          :max-rows="PAGE_SIZE"
          :has-more="hasMoreUsers"
          :col-widths="['', '140px', '140px', '280px']"
          :row-hover="false"
          @see-more="loadNextUsers"
        >
          <template #head>
            <th>Nickname</th>
            <th>Status</th>
            <th>Role</th>
            <th class="panel__action-cell"></th>
          </template>
          <template #row="{ item }">
            <template v-if="item">
              <td>{{ item.nickname }}</td>
              <td :class="item.isActive ? 'admin-status--active' : 'admin-status--inactive'">
                {{ item.isActive ? 'Active' : 'Inactive' }}
              </td>
              <td>{{ item.isAdmin ? 'Admin' : 'User' }}</td>
              <td class="admin-user-actions">
                <button
                  type="button"
                  class="admin-user-action"
                  :disabled="isSelf(item)"
                  :title="isSelf(item) ? 'Cannot change your own account' : ''"
                  @click="toggleActive(item)"
                >
                  {{ item.isActive ? 'Deactivate' : 'Activate' }}
                </button>
                <button
                  type="button"
                  class="admin-user-action"
                  :disabled="isSelf(item)"
                  :title="isSelf(item) ? 'Cannot change your own account' : ''"
                  @click="toggleAdmin(item)"
                >
                  {{ item.isAdmin ? 'Remove admin' : 'Make admin' }}
                </button>
              </td>
            </template>
          </template>
        </ListPanelGeneric>
      </section>
    </main>

    <main v-else class="admin-denied">
      <p>You don't have access to this page.</p>
    </main>
  </div>
</template>

<style scoped>
.admin-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.admin-main {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 32px 100px;
}

.admin-denied {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-text-muted);
}

.admin-section-toggle,
.admin-approval-toggle {
  display: flex;
  gap: 12px;
}

.admin-body {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.admin-tournament-actions,
.admin-user-actions {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
}

.admin-approve,
.admin-reject,
.admin-user-action {
  border: none;
  border-radius: var(--radius);
  font: inherit;
  font-weight: 600;
  padding: 6px 12px;
  cursor: pointer;
  white-space: nowrap;
}

.admin-approve {
  background: var(--color-green);
  color: var(--color-green-text);
}

.admin-reject {
  background: var(--color-live);
  color: var(--color-primary-text);
}

.admin-user-action {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  color: var(--color-text);
}

.admin-user-action:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.admin-status--active {
  color: var(--color-text);
  font-weight: 700;
}

.admin-status--inactive {
  color: var(--color-live);
  font-weight: 700;
}

@media (max-width: 900px) {
  .admin-main {
    padding: 24px;
  }
}
</style>
