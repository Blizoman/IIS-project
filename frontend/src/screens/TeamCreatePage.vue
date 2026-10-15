<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import axios from 'axios'
import { useRouter } from 'vue-router'
import NavBar from '../components/NavBar.vue'
import ListPanelGeneric from '../components/ListPanelGeneric.vue'
import type { NavTab } from '../data/nav'
import { teamApi } from '../sections/team/teamApi'
import { teamMemberApi } from '../sections/teammember/teamMemberApi'
import { currentUser } from '../data/session'
import type { UserResponse } from '../sections/user/bodyClasses'
import type { TeamMemberResponse } from '../sections/teammember/bodyClasses'
import { teamLogoIcon, TEAM_ICON_COUNT } from '../helpers/teamIcons'
import { formatDate } from '../data/filters'
import UserSearchPicker from '../sections/user/UserSearchPicker.vue'
import { extractErrorMessage } from '../helpers/apiErrors'
import { ColumnMaxSize, ColumnMinSize } from '../config/columnSizes'

// props for create / edit mode
const props = defineProps<{
  // team to edit, not set = creating new team
  teamId?: string
  // only passed back to team info page when comming back
  tournamentId?: string
}>()

// are we editing existing team?
const isEdit = computed(() => !!props.teamId)

// mark teams as active tab on navbar
const activeTab: NavTab = 'teams'
const router = useRouter()

// team name
const teamName = ref('')

// placeholder of name input
const namePlaceholder = ref('Team name')

// helper variables for edit mode only
const originalName = ref('')
const originalLogo = ref<number | null>(null)
const existingMembers = ref<TeamMemberResponse[]>([])
// existing members removed in UI, removed on backend on Confirm
const removedMemberIds = ref<string[]>([])
// registered to tournament?
const inTournament = ref(false)

// load team when editing
onMounted(async () => {
  // get team when editing one
  if (props.teamId) {
    try {
      const team = await teamApi.getById(props.teamId)
      teamName.value = team.name
      namePlaceholder.value = team.name
      originalName.value = team.name
      selectedLogo.value = team.logo
      originalLogo.value = team.logo
      existingMembers.value = team.users
      inTournament.value = team.tournamentId !== null

    } catch (e) {
      console.error('Failed to load team :(', e)
      alert('Failed to load team!')
    }
    return
  }
})

// helper variables for logo picking
const selectedLogo = ref<number | null>(null)
const showLogoPicker = ref(false)

// callback for logo picker
function pickLogo(index: number) {
  selectedLogo.value = index
  showLogoPicker.value = false
}

// member added in UI (added on backend after confirm)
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

// members shown in member table (existing (minus removed) + pending)
const displayedMembers = computed<DisplayedMember[]>(() => {
  // add pending members
  const pending = pendingMembers.value.map((m) => ({ ...m, isLeader: false, joined: 'Pending' }))
  // add existing members (minus removed) when in edit mode
  if (isEdit.value) {
    const existing = existingMembers.value
      .filter((m) => !removedMemberIds.value.includes(m.userId))
      .map((m) => ({
        userId: m.userId,
        nickname: m.nickname,
        isLeader: m.isLeader,
        joined: m.isLeader ? 'Leader' : formatDate(m.joinedDate),
      }))

    // first existing and then pending members
    return [...existing, ...pending]
  }

  // change text in joined column to 'Leader' next to team creator
  const creator = currentUser.value
  const rows: DisplayedMember[] = creator
    ? [{ userId: creator.id, nickname: creator.nickname, isLeader: true, joined: 'Leader' }]
    : []
  // first creator then pending members
  return [...rows, ...pending]
})

// callback for remove button
function removeMember(userId: string) {
  if (pendingMembers.value.some((m) => m.userId === userId)) {
    // remove member from pending add of members
    pendingMembers.value = pendingMembers.value.filter((m) => m.userId !== userId)
  } else {
    // remove member from real members (after confirm)
    removedMemberIds.value.push(userId)
  }
}

// callback for user search picker, adds picked user
function addMember(user: UserResponse) {
  if (removedMemberIds.value.includes(user.id)) {
    // remove member from pending removals
    removedMemberIds.value = removedMemberIds.value.filter((id) => id !== user.id)
  } else {
    // add member to pending add of members
    pendingMembers.value.push({ userId: user.id, nickname: user.nickname })
  }
}

// is Confirm request running?
const confirming = ref(false)

// name must be 4-16 chars (backend policy), blank is ok (backend will generate)
function teamNameError(): string | null {
  const trimmed = teamName.value.trim()
  if (!trimmed) return null
  if (trimmed.length < ColumnMinSize.Team.NAME || trimmed.length > ColumnMaxSize.Team.NAME) {
    return `ERROR: Team name must be ${ColumnMinSize.Team.NAME}-${ColumnMaxSize.Team.NAME} characters!`
  }
  return null
}

// callback for Confirm button
async function confirm() {
  // check if the name is correct
  const nameError = teamNameError()
  if (nameError) {
    alert(nameError)
    return
  }

  // start confirming changes
  confirming.value = true
  try {
    // create team when it doesnt already exist
    const teamId = props.teamId ?? (await teamApi.create()).id

    // send only changed values
    const trimmedName = teamName.value.trim()
    if (trimmedName && trimmedName !== originalName.value) {
      await teamApi.updateName(teamId, { name: trimmedName })
    }
    if (selectedLogo.value !== null && selectedLogo.value !== originalLogo.value) {
      await teamApi.updateLogo(teamId, selectedLogo.value)
    }

    // remove members pending for removal
    for (const userId of removedMemberIds.value) {
      await teamMemberApi.remove(teamId, userId)
    }

    // add members pending for adding
    for (const member of pendingMembers.value) {
      try {
        await teamMemberApi.add(teamId, { userId: member.userId })
      } catch (e) {
        // 409 = already member, ignore it
        if (!(axios.isAxiosError(e) && e.response?.status === 409)) throw e
      }
    }

    // redirect user to TeamInfoPage
    goToTeamInfo(teamId)

  } catch (e) {
    console.error('Failed to save team :(', e)
    // show backend error messages if present
    alert(extractErrorMessage(e, isEdit.value ? 'ERROR: Failed to save team!' : 'ERROR: Failed to create team!'))

  } finally {
    confirming.value = false
  }
}

// go to team info page and keep tournament
function goToTeamInfo(teamId: string) {
  router.push({
    name: 'teamInfo',
    params: { teamId },
    query: props.tournamentId ? { tournamentId: props.tournamentId } : {},
  })
}

// callback for Cancel button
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
          :maxlength="ColumnMaxSize.Team.NAME"
        />

        <!-- USER SEARCH, hidden when members can't be changed -->
        <p v-if="inTournament" class="team-create-locked">
          Team is registered to a tournament, members can't be changed
        </p>
        <UserSearchPicker
          v-else
          :excluded-user-ids="displayedMembers.map((m) => m.userId)"
          :team-id="props.teamId"
          placeholder="Search users to add"
          @add="addMember"
        />

        <!-- MEMBERS OF THE TEAM -->
        <ListPanelGeneric
          title="Members"
          :items="displayedMembers"
          :col-widths="['', '', '64px']"
          :row-hover="false"
        >
          <template #head>
            <th>Members</th>
            <th>Joined</th>
            <th></th>
          </template>
          <template #row="{ item }">
            <template v-if="item">
              <td class="team-create-member__name">{{ item.nickname }}</td>
              <td>{{ item.joined }}</td>
              <td class="panel__action-cell">
                <button
                  v-if="!item.isLeader && !inTournament"
                  type="button"
                  class="team-create-member__remove"
                  :title="`Remove ${item.nickname}`"
                  @click="removeMember(item.userId)"
                >
                  <img src="../assets/trash.svg" alt="Remove" />
                </button>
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

.team-create-members .team-create-member__name {
  font-size: 28px;
}

.team-create-member__remove {
  border: none;
  background: transparent;
  padding: 4px;
  cursor: pointer;
  opacity: 0.8;
}

.team-create-member__remove:hover {
  opacity: 1;
}

.team-create-member__remove img {
  display: block;
  width: 24px;
  height: 24px;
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
  top: calc(100% + 16px);
  left: 50%;
  transform: translateX(-50%);
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 16px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  padding: 20px;
  z-index: 1;
}

.team-create-logo__option {
  width: 88px;
  height: 88px;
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

  .team-create-actions {
    right: 24px;
  }
}
</style>
