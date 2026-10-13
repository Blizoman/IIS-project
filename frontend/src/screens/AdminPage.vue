<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import NavBar from '../components/NavBar.vue'
import SearchBar from '../components/SearchBar.vue'
import PillButton from '../components/PillButton.vue'
import AdminActionButton from '../buttons/AdminActionButton.vue'
import ListPanelGeneric from '../components/ListPanelGeneric.vue'
import type { NavTab } from '../data/nav'
import { formatDate } from '../data/filters'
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

// one backend page at a time for the selected approval state (`wantedApprovedState`)
const tournaments = ref<TournamentResponse[]>([])
const nextTournamentPage = ref(0)
const hasMoreTournaments = ref(true)
let loadingTournamentPage = false

async function loadNextTournaments() {
  if (!hasMoreTournaments.value || loadingTournamentPage) return
  loadingTournamentPage = true
  try {
    const result = await tournamentApi.getAll({
      wantedApprovedState: selectedApproval.value,
      page: nextTournamentPage.value,
      size: PAGE_SIZE,
    })
    tournaments.value.push(...result.content)
    hasMoreTournaments.value = result.number + 1 < result.totalPages
    nextTournamentPage.value++
  } catch (e) {
    console.error('failed to load tournaments', e)
  } finally {
    loadingTournamentPage = false
  }
}

// starts over from page 0 (other approval tab selected, or a tournament was approved/rejected)
async function resetAndLoadTournaments() {
  tournaments.value = []
  nextTournamentPage.value = 0
  hasMoreTournaments.value = true
  await loadNextTournaments()
}

watch(selectedApproval, resetAndLoadTournaments)

async function approveTournament(t: TournamentResponse) {
  try {
    await tournamentApi.approve(t.id)
    await resetAndLoadTournaments()
  } catch (e) {
    console.error('failed to approve tournament', e)
    alert('Failed to approve tournament')
  }
}

async function rejectTournament(t: TournamentResponse) {
  try {
    await tournamentApi.reject(t.id)
    await resetAndLoadTournaments()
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
  await Promise.all([resetAndLoadTournaments(), resetAndLoadUsers()])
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
          :key="selectedApproval"
          title="Tournaments"
          pager
          :items="tournaments"
          :max-rows="PAGE_SIZE"
          :has-more="hasMoreTournaments"
          :col-widths="
            selectedApproval === 'PENDING'
              ? ['1.2fr', '1fr', '1fr', '0.8fr']
              : ['1fr', '1fr', '1fr']
          "
          @see-more="loadNextTournaments"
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
              <td v-if="selectedApproval === 'PENDING'" class="panel__action-cell">
                <div class="admin-actions">
                  <AdminActionButton label="Approve" color="green" @click="approveTournament(item)" />
                  <AdminActionButton label="Reject" color="red" @click="rejectTournament(item)" />
                </div>
              </td>
            </template>
          </template>
        </ListPanelGeneric>
      </section>

      <section v-else class="admin-body">
        <div class="admin-toolbar">
          <SearchBar v-model="userSearchQuery" placeholder="Search users" />
        </div>

        <ListPanelGeneric
          :key="appliedUserSearch"
          title="Users"
          pager
          :items="users"
          :max-rows="PAGE_SIZE"
          :has-more="hasMoreUsers"
          :col-widths="['1fr', '0.8fr', '0.8fr', '0.7fr', '0.6fr', '300px']"
          @see-more="loadNextUsers"
        >
          <template #head>
            <th>Nickname</th>
            <th>Date of birth</th>
            <th>Registered</th>
            <th>Status</th>
            <th>Role</th>
            <th class="panel__action-cell"></th>
          </template>
          <template #row="{ item }">
            <template v-if="item">
              <td>{{ item.nickname }}</td>
              <td>{{ formatDate(item.dateOfBirth) }}</td>
              <td>{{ formatDate(item.regDate) }}</td>
              <td :class="item.isActive ? 'admin-status--active' : 'admin-status--inactive'">
                {{ item.isActive ? 'Active' : 'Inactive' }}
              </td>
              <td>{{ item.isAdmin ? 'Admin' : 'User' }}</td>
              <td class="panel__action-cell">
                <div class="admin-user-actions">
                  <AdminActionButton
                    :label="item.isActive ? 'Deactivate' : 'Activate'"
                    :color="item.isActive ? 'red' : 'green'"
                    :disabled="isSelf(item)"
                    :title="isSelf(item) ? 'Cannot change your own account' : ''"
                    @click="toggleActive(item)"
                  />
                  <AdminActionButton
                    :label="item.isAdmin ? 'Remove admin' : 'Make admin'"
                    :color="item.isAdmin ? 'red' : 'green'"
                    :disabled="isSelf(item)"
                    :title="isSelf(item) ? 'Cannot change your own account' : ''"
                    @click="toggleAdmin(item)"
                  />
                </div>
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
  height: 100vh;
  overflow: hidden;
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
.admin-approval-toggle,
.admin-toolbar {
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

/* flex row for the tournament Approve/Reject cell - just two buttons, no
   need to keep either aligned across rows */
.admin-actions {
  display: grid;
  grid-template-columns: 90px 90px;
  gap: 8px;
  justify-content: center;
}

/* the user row's two action buttons (account action, role action) each vary
   in label length per row ("Activate"/"Deactivate", "Make admin"/"Remove
   admin") - fixed grid columns (not auto-sized) keep both buttons the same
   width and aligned in the same spot on every row, regardless of that row's
   own label, and the 24px gap keeps the two action groups from visually
   merging into each other */
.admin-user-actions {
  display: grid;
  grid-template-columns: 110px 140px;
  gap: 24px;
  justify-content: center;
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
