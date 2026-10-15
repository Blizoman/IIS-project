<!--
  @author Andrej Bližnák (xblizna00)
  @description Manages user search, pagination, account activation and admin roles.
-->
<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import SearchBar from '../../components/SearchBar.vue'
import AdminActionButton from '../../buttons/AdminActionButton.vue'
import ListPanelGeneric from '../../components/ListPanelGeneric.vue'
import { formatDate } from '../../data/filters'
import { currentUser } from '../../data/session'
import { useDebounced } from '../../helpers/debouncedRef'
import { PAGE_SIZE } from '../../helpers/useStatePaging'
import { userApi } from '../user/userApi'
import { userAsAdminApi } from '../user/userAsAdminApi'
import type { UserResponse } from '../user/bodyClasses'

// Searching text
const userSearchQuery = ref('')
// debounce for 300ms before actualization
const appliedUserSearch = useDebounced(userSearchQuery, 300)

// Loaded with EXISTING users
const users = ref<UserResponse[]>([])

const nextUserPage = ref(0)   // num of next page
const hasMoreUsers = ref(true)// If there is pressence of more pages -> true
let loadingUserPage = false   // Lock before loading next page

// eg.: AdminTournaments.vue
let generation = 0

// Loader for users
async function loadNextUsers() {
  if (!hasMoreUsers.value || loadingUserPage) return

  // lock loading
  loadingUserPage = true
  const current = generation

  try {
    const result = await userApi.getAll({
      wantedNicknameQuery: appliedUserSearch.value,
      page: nextUserPage.value,
      size: PAGE_SIZE, //paging by 20
    })
    // the search was changed while waiting -> this response is outdated
    if (current !== generation) return

    users.value.push(...result.content)
    hasMoreUsers.value = result.number + 1 < result.totalPages
    nextUserPage.value++
  } 
  catch (e) {
    console.error('failed to load users', e)
  } 
  finally {
    // a newer request owns the flag now, don't unlock it
    if (current === generation) {
      loadingUserPage = false
    }
  }
}

// Resets the values ag.: pageNum generation etc 
// ( when other approval tab selected)
async function resetAndLoadUsers() {
  generation++
  loadingUserPage = false
  users.value = []
  nextUserPage.value = 0
  hasMoreUsers.value = true
  await loadNextUsers()
}

watch(appliedUserSearch, resetAndLoadUsers)

// Self deactivation or demotion is not allowerd
function isSelf(u: UserResponse): boolean {
  return u.id === currentUser.value?.id
}


async function toggleActive(u: UserResponse) {
  if (isSelf(u)) return

  try {
    if (u.isActive) {
      await userAsAdminApi.deactivate(u.id)
    }
    else {
      await userAsAdminApi.activate(u.id)
    }
    u.isActive = !u.isActive
  } 
  catch (e) {
    console.error('failed to change active state', e)
    alert('Failed to update user')
  }
}

async function toggleAdmin(u: UserResponse) {
  if (isSelf(u)) return

  try {
    if (u.isAdmin) {
      await userAsAdminApi.removeAdmin(u.id)
    }
    else {
      await userAsAdminApi.makeAdmin(u.id)
    }
    u.isAdmin = !u.isAdmin
  } 
  catch (e) {
    console.error('failed to change admin role', e)
    alert('Failed to update user')
  }
}

// For first load
onMounted(resetAndLoadUsers)
</script>

<template>
  <section class="admin-body">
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
</template>

<style scoped>
.admin-body {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.admin-toolbar {
  display: flex;
  gap: 12px;
}

/* Fixed column widths keep action buttons aligned across user rows. */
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
</style>
