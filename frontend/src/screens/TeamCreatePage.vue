<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import axios from 'axios'
import { useRouter } from 'vue-router'
import NavBar from '../components/NavBar.vue'
import SearchBar from '../components/SearchBar.vue'
import AddButton from '../components/AddButton.vue'
import ListPanelGeneric from '../components/ListPanelGeneric.vue'
import type { NavTab } from '../data/nav'
import { teamApi } from '../sections/team/teamApi'
import { teamMemberApi } from '../sections/teammember/teamMemberApi'
import { userApi } from '../sections/user/userApi'
import { currentUser } from '../data/session'
import type { UserResponse } from '../sections/user/bodyClasses'
import type { TeamMemberResponse } from '../sections/teammember/bodyClasses'
import { useDebounced } from '../helpers/debouncedRef'
import { teamLogoIcon, TEAM_ICON_COUNT } from '../helpers/teamIcons'
import { formatDate } from '../data/filters'

// props for create / edit mode
const props = defineProps<{
  // team to edit, not set = creating new team
  teamId?: string
  // only passed back to team info page
  tournamentId?: string
}>()

// are we editing existing team?
const isEdit = computed(() => !!props.teamId)

// mark teams as active tab on navbar
const activeTab: NavTab = 'teams'
const router = useRouter()

// everything is kept locally and sent to backend only on Confirm

// team name, blank = keep backend generated name ("Team <n>")
const teamName = ref('')

// placeholder of name input - generated name preview / current name when editing
const namePlaceholder = ref('Team name')

// edit mode only - loaded values, Confirm sends only what changed
const originalName = ref('')
const originalLogo = ref<number | null>(null)
const existingMembers = ref<TeamMemberResponse[]>([])
// existing members removed in UI, removed on backend on Confirm
const removedMemberIds = ref<string[]>([])
// team registered to tournament - backend refuses member changes
const rosterLocked = ref(false)

// load team when editing, otherwise team count for name preview
onMounted(async () => {
  if (props.teamId) {
    try {
      const team = await teamApi.getById(props.teamId)
      teamName.value = team.name
      namePlaceholder.value = team.name
      originalName.value = team.name
      selectedLogo.value = team.logo
      originalLogo.value = team.logo
      existingMembers.value = team.users
      rosterLocked.value = team.tournamentId !== null
    } catch (e) {
      console.error('failed to load team', e)
      alert('Failed to load team')
    }
    return
  }
  try {
    const page = await teamApi.getAll({ size: 1 })
    namePlaceholder.value = `Team ${page.totalElements + 1}`
  } catch (e) {
    console.error('failed to load team count for name preview', e)
  }
})

// picked logo, null = empty placeholder circle
const selectedLogo = ref<number | null>(null)
const showLogoPicker = ref(false)

// callback for logo picker
function pickLogo(index: number) {
  selectedLogo.value = index
  showLogoPicker.value = false
}

// member added in UI, added on backend on Confirm
interface PendingMember {
  userId: string
  nickname: string
}

const pendingMembers = ref<PendingMember[]>([])

// row of members table
interface DisplayedMember extends PendingMember {
  isLeader: boolean
  // text in the "Joined" column
  joined: string
}

// members table - create: creator (becomes leader) + pending,
// edit: existing (minus removed) + pending
const displayedMembers = computed<DisplayedMember[]>(() => {
  const pending = pendingMembers.value.map((m) => ({ ...m, isLeader: false, joined: 'Pending' }))
  if (isEdit.value) {
    const existing = existingMembers.value
      .filter((m) => !removedMemberIds.value.includes(m.userId))
      .map((m) => ({
        userId: m.userId,
        nickname: m.nickname,
        isLeader: m.isLeader,
        joined: m.isLeader ? 'Leader' : formatDate(m.joinedDate),
      }))
    return [...existing, ...pending]
  }
  const creator = currentUser.value
  const rows: DisplayedMember[] = creator
    ? [{ userId: creator.id, nickname: creator.nickname, isLeader: true, joined: 'Leader' }]
    : []
  return [...rows, ...pending]
})

// members table scrolls after ~15 rows (header 43px + 15 * 39px rows)
const MEMBERS_MAX_HEIGHT = '628px'

// callback for remove button - pending member is dropped, existing is removed on Confirm
function removeMember(userId: string) {
  if (pendingMembers.value.some((m) => m.userId === userId)) {
    pendingMembers.value = pendingMembers.value.filter((m) => m.userId !== userId)
  } else {
    removedMemberIds.value.push(userId)
  }
}

// user search, request is sent only after typing stops (debounced)
const memberSearchQuery = ref('')
const appliedMemberSearch = useDebounced(memberSearchQuery, 300)
const searchResults = ref<UserResponse[]>([])

// clicked search result, + button adds it, cleared when query changes
const selectedUser = ref<UserResponse | null>(null)
watch(memberSearchQuery, () => {
  selectedUser.value = null
})

// search users (requires login), hide those already in members table
watch(appliedMemberSearch, async (query) => {
  if (!query.trim()) {
    searchResults.value = []
    return
  }
  try {
    const page = await userApi.getAll({ wantedNicknameQuery: query })
    searchResults.value = page.content.filter(
      (u) => !displayedMembers.value.some((m) => m.userId === u.id),
    )
  } catch (e) {
    console.error('failed to search users', e)
  }
})

// search result split around the matched part
interface HighlightedResult {
  user: UserResponse
  before: string
  match: string
  after: string
}

// highlights matched part of nickname in search results
const highlightedResults = computed<HighlightedResult[]>(() => {
  const query = appliedMemberSearch.value.trim().toLowerCase()
  return searchResults.value.map((user) => {
    const index = query ? user.nickname.toLowerCase().indexOf(query) : -1
    if (index === -1) return { user, before: user.nickname, match: '', after: '' }
    return {
      user,
      before: user.nickname.slice(0, index),
      match: user.nickname.slice(index, index + query.length),
      after: user.nickname.slice(index + query.length),
    }
  })
})

// callback for clicking search result
function selectUser(user: UserResponse) {
  selectedUser.value = user
}

// callback for + button, adds selected user
function addSelectedUser() {
  if (!selectedUser.value) return
  const userId = selectedUser.value.id
  // re-adding removed existing member = undo the removal
  if (removedMemberIds.value.includes(userId)) {
    removedMemberIds.value = removedMemberIds.value.filter((id) => id !== userId)
  } else {
    pendingMembers.value.push({ userId, nickname: selectedUser.value.nickname })
  }
  selectedUser.value = null
  memberSearchQuery.value = ''
  searchResults.value = []
}

// is Confirm request running?
const confirming = ref(false)

// name must be 4-16 chars (same as backend), blank is ok
function teamNameError(): string | null {
  const trimmed = teamName.value.trim()
  if (!trimmed) return null
  if (trimmed.length < 4 || trimmed.length > 16) return 'Team name must be 4-16 characters'
  return null
}

// callback for Confirm - creates team (create mode), then sends name, logo and members
async function confirm() {
  const nameError = teamNameError()
  if (nameError) {
    alert(nameError)
    return
  }

  confirming.value = true
  try {
    // create team first, edit mode uses existing one
    const teamId = props.teamId ?? (await teamApi.create()).id
    // send only changed values (original* are empty in create mode)
    const trimmedName = teamName.value.trim()
    if (trimmedName && trimmedName !== originalName.value) {
      await teamApi.updateName(teamId, { name: trimmedName })
    }
    if (selectedLogo.value !== null && selectedLogo.value !== originalLogo.value) {
      await teamApi.updateLogo(teamId, selectedLogo.value)
    }
    for (const userId of removedMemberIds.value) {
      await teamMemberApi.remove(teamId, userId)
    }
    for (const member of pendingMembers.value) {
      try {
        await teamMemberApi.add(teamId, { userId: member.userId })
      } catch (e) {
        // 409 = already member (e.g. creator added themselves), ignore it
        if (!(axios.isAxiosError(e) && e.response?.status === 409)) throw e
      }
    }
    goToTeamInfo(teamId)
  } catch (e) {
    console.error('failed to save team', e)
    // show backend error messages if present
    const data = axios.isAxiosError(e) ? e.response?.data : null
    const reason = Array.isArray(data) ? `: ${data.join(', ')}` : ''
    alert((isEdit.value ? 'Failed to save team' : 'Failed to create team') + reason)
  } finally {
    confirming.value = false
  }
}

// go to team info page, keeps tournament context
function goToTeamInfo(teamId: string) {
  router.push({
    name: 'teamInfo',
    params: { teamId },
    query: props.tournamentId ? { tournamentId: props.tournamentId } : {},
  })
}

// callback for Cancel - nothing is saved before Confirm, just leave
function cancel() {
  if (props.teamId) goToTeamInfo(props.teamId)
  else router.push({ name: 'teams' })
}
</script>

<template>
  <div class="team-create-page">
    <!-- NAVBAR -->
    <NavBar :active="activeTab" />

    <!-- SITE BODY -->
    <main class="team-create-main">
      <section class="team-create-members">
        <!-- TEAM NAME -->
        <input
          v-model="teamName"
          type="text"
          class="team-create-name"
          :placeholder="namePlaceholder"
          maxlength="16"
        />

        <!-- USER SEARCH, hidden when members can't be changed -->
        <p v-if="rosterLocked" class="team-create-locked">
          Team is registered to a tournament, members can't be changed
        </p>
        <div v-else class="team-create-search">
          <div class="team-create-search__bar">
            <SearchBar v-model="memberSearchQuery" placeholder="Search users to add" />

            <!-- SEARCH RESULTS -->
            <ul v-if="highlightedResults.length" class="team-create-results">
              <li
                v-for="r in highlightedResults"
                :key="r.user.id"
                class="team-create-results__row"
                :class="{ 'team-create-results__row--selected': selectedUser?.id === r.user.id }"
                @click="selectUser(r.user)"
              >
                <span>{{ r.before }}</span
                ><span class="team-create-results__match">{{ r.match }}</span
                ><span>{{ r.after }}</span>
              </li>
            </ul>
          </div>

          <AddButton stretch :disabled="!selectedUser" @click="addSelectedUser" />
        </div>

        <!-- MEMBERS OF THE TEAM -->
        <ListPanelGeneric
          title="Members"
          :items="displayedMembers"
          :col-widths="['', '', '64px']"
          :max-height="MEMBERS_MAX_HEIGHT"
          :row-hover="false"
        >
          <template #head>
            <th>Members</th>
            <th>Joined</th>
            <th></th>
          </template>
          <template #row="{ item }">
            <template v-if="item">
              <td>{{ item.nickname }}</td>
              <td>{{ item.joined }}</td>
              <td class="panel__action-cell">
                <!-- leader can't be removed, team would end up without leader -->
                <AddButton
                  v-if="!item.isLeader && !rosterLocked"
                  variant="remove"
                  compact
                  @click="removeMember(item.userId)"
                />
              </td>
            </template>
          </template>
        </ListPanelGeneric>
      </section>

      <!-- TEAM LOGO + PICKER -->
      <section class="team-create-logo">
        <div class="team-create-logo__wrap">
          <button
            type="button"
            class="team-create-logo__circle"
            :class="{ 'team-create-logo__circle--empty': selectedLogo === null }"
            aria-label="Choose team logo"
            @click="showLogoPicker = !showLogoPicker"
          >
            <img v-if="selectedLogo !== null" :src="teamLogoIcon(selectedLogo)" alt="" />
          </button>

          <div v-if="showLogoPicker" class="team-create-logo__picker">
            <button
              v-for="i in TEAM_ICON_COUNT"
              :key="i - 1"
              type="button"
              class="team-create-logo__option"
              @click="pickLogo(i - 1)"
            >
              <img :src="teamLogoIcon(i - 1)" alt="" />
            </button>
          </div>
        </div>
      </section>
    </main>

    <!-- CANCEL + CONFIRM -->
    <div class="team-create-actions">
      <button type="button" class="team-create-cancel" @click="cancel">Cancel</button>
      <button
        type="button"
        class="team-create-confirm"
        :disabled="confirming"
        @click="confirm"
      >
        Confirm
      </button>
    </div>
  </div>
</template>

<style scoped>
.team-create-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.team-create-main {
  flex: 1;
  display: grid;
  grid-template-columns: 1fr 1fr;
  align-items: start;
  gap: 24px;
  padding: 32px 100px;
}

.team-create-members {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.team-create-name {
  width: 100%;
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  background: var(--color-surface);
  color: var(--color-text);
  padding: 10px 14px;
  font: inherit;
  font-size: 40px;
}

.team-create-locked {
  margin: 0;
  color: var(--color-text-muted);
}

.team-create-search {
  display: flex;
  align-items: stretch;
  gap: 12px;
  height: 42px;
}

.team-create-search__bar {
  /* anchor for results dropdown */
  position: relative;
  flex: 1;
  min-width: 0;
  display: flex;
}

.team-create-results {
  position: absolute;
  top: calc(100% + 8px);
  left: 0;
  right: 0;
  z-index: 20;
  max-height: 320px;
  overflow-y: auto;
  list-style: none;
  margin: 0;
  padding: 6px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  box-shadow: 0 12px 24px rgba(0, 0, 0, 0.35);
}

.team-create-results__row {
  padding: 8px 14px;
  border-radius: var(--radius);
  cursor: pointer;
}

.team-create-results__row:hover {
  background: var(--color-bg);
}

.team-create-results__row--selected {
  background: var(--color-primary);
  color: var(--color-primary-text);
}

.team-create-results__row.team-create-results__row--selected:hover {
  background: var(--color-primary);
  color: var(--color-primary-text);
}

.team-create-results__match {
  color: var(--color-primary);
  font-weight: 700;
}

.team-create-results__row--selected .team-create-results__match {
  color: inherit;
}

.team-create-logo {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 32px;
  position: relative;
}

.team-create-logo__wrap {
  width: 100%;
  max-width: 400px;
  position: relative;
}

.team-create-logo__circle {
  width: 100%;
  aspect-ratio: 1;
  border-radius: 50%;
  border: 2px dashed var(--color-border);
  background: var(--color-surface);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0;
  overflow: hidden;
}

.team-create-logo__circle--empty::after {
  content: '+';
  font-size: 48px;
  color: var(--color-text-muted);
}

.team-create-logo__circle img {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.team-create-logo__picker {
  position: absolute;
  top: 50%;
  left: calc(100% + 24px);
  transform: translateY(-50%);
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 8px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  padding: 12px;
  z-index: 1;
}

.team-create-logo__option {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  border: 1px solid var(--color-border);
  background: var(--color-bg);
  cursor: pointer;
  padding: 4px;
}

.team-create-logo__option img {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.team-create-actions {
  position: fixed;
  right: 100px;
  bottom: 32px;
  display: flex;
  gap: 16px;
}

.team-create-cancel {
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  background: var(--color-surface);
  color: var(--color-text);
  font: inherit;
  font-weight: 700;
  padding: 12px 32px;
  cursor: pointer;
}

.team-create-confirm {
  border: none;
  border-radius: var(--radius);
  background: var(--color-primary);
  color: var(--color-primary-text);
  font: inherit;
  font-weight: 700;
  padding: 12px 32px;
  cursor: pointer;
}

.team-create-confirm:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

@media (max-width: 900px) {
  .team-create-main {
    grid-template-columns: 1fr;
    padding: 24px;
  }

  .team-create-logo__picker {
    left: 50%;
    top: calc(100% + 16px);
    transform: translateX(-50%);
  }

  .team-create-actions {
    right: 24px;
  }
}
</style>
