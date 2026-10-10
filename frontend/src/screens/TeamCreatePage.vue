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

// teamId set = editing that team (route `teamEdit`), otherwise creating a new
// one. tournamentId is only passed through so going back to teamInfo keeps
// the tournament context.
const props = defineProps<{
  teamId?: string
  tournamentId?: string
}>()

const isEdit = computed(() => !!props.teamId)

const activeTab: NavTab = 'teams'
const router = useRouter()

// Everything below is staged locally and only sent to the backend once
// Confirm is clicked - `POST /team/create` takes no body at all (auto name +
// random logo), so there is nothing to persist before the team actually
// exists. Confirm then creates it and replays the staged name/logo/members as
// real `updateName`/`updateLogo`/`teamMemberApi.add` calls (same endpoints
// TeamInfoPage would use to edit an existing team - no new BE endpoint).

// blank = keep the backend's auto-generated name ("Team <n>") - renaming is
// optional, same as the logo
const teamName = ref('')

// backend assigns "Team ${teamRepository.count() + 1}" on create (see
// TeamController.create) - shown as the placeholder so the user sees what
// name they'll get before typing anything / even if they leave it blank.
// Best-effort only: another team created between this fetch and Confirm
// would shift the real number, this is just a preview.
const namePlaceholder = ref('Team name')

// edit mode only - values loaded from the team, Confirm sends name/logo only
// if they differ from these
const originalName = ref('')
const originalLogo = ref<number | null>(null)
const existingMembers = ref<TeamMemberResponse[]>([])
// existing members removed in the UI, actually removed on Confirm
const removedMemberIds = ref<string[]>([])
// backend refuses roster changes once the team is registered to a tournament
// (TeamMemberController.requireNotInTournament) - name/logo can still change
const rosterLocked = ref(false)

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

// null = still showing the blank placeholder circle
const selectedLogo = ref<number | null>(null)
const showLogoPicker = ref(false)

function pickLogo(index: number) {
  selectedLogo.value = index
  showLogoPicker.value = false
}

interface PendingMember {
  userId: string
  nickname: string
}

const pendingMembers = ref<PendingMember[]>([])

// `POST /team/create` makes the logged-in user the team's leader straight
// away (see TeamController.create) - shown here the same way as the
// auto-generated name: visible from the start, not just after the real
// create call. Not part of pendingMembers (that list is only the OTHER
// members Confirm still has to add, and the creator can't remove themself).
// In edit mode the leader row comes from the loaded members instead, along
// with every other existing member (minus the ones removed in the UI).
interface DisplayedMember extends PendingMember {
  isLeader: boolean
  // text in the "Joined" column
  joined: string
}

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

// visual cap at ~15 rows, then ListPanelGeneric scrolls internally (header
// stays pinned) instead of growing the page - pendingMembers can still hold
// more, this only limits rendered height. Derived from ListPanelGeneric's own
// row metrics (`.panel__table` font-size: 22px, body `td` padding: 6px top/
// bottom + 1px border ≈ 39px/row; header `th` padding: 8px top/bottom ≈ 43px):
// 43 + 15 * 39 = 628px.
const MEMBERS_MAX_HEIGHT = '628px'

// pending member = just drop it, existing member = remember it for Confirm
function removeMember(userId: string) {
  if (pendingMembers.value.some((m) => m.userId === userId)) {
    pendingMembers.value = pendingMembers.value.filter((m) => m.userId !== userId)
  } else {
    removedMemberIds.value.push(userId)
  }
}

// bound to the input immediately; the actual lookup uses the debounced value
// below so a fast typist doesn't fire a request per keystroke
const memberSearchQuery = ref('')
const appliedMemberSearch = useDebounced(memberSearchQuery, 300)
const searchResults = ref<UserResponse[]>([])

// clicking a result only selects it (see selectUser) - + is what actually adds
// them. Cleared eagerly the moment the query changes again (not debounced),
// so a stale selection from a previous search can never be added by mistake.
const selectedUser = ref<UserResponse | null>(null)
watch(memberSearchQuery, () => {
  selectedUser.value = null
})

// NOTE: `/user/getAll` requires being logged in - until the real session/auth
// flow exists (see PLAN.md), this needs an already-authenticated browser
// session to return anything instead of 401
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

interface HighlightedResult {
  user: UserResponse
  before: string
  match: string
  after: string
}

// splits each result's nickname around the matched substring (original
// casing kept) so the template can highlight it with a <span> - no v-html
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

function selectUser(user: UserResponse) {
  selectedUser.value = user
}

// the only way a user gets into pendingMembers - adds whichever result was
// explicitly selected, never just "the first match"
function addSelectedUser() {
  if (!selectedUser.value) return
  const userId = selectedUser.value.id
  // re-adding an existing member removed earlier = just undo the removal
  if (removedMemberIds.value.includes(userId)) {
    removedMemberIds.value = removedMemberIds.value.filter((id) => id !== userId)
  } else {
    pendingMembers.value.push({ userId, nickname: selectedUser.value.nickname })
  }
  selectedUser.value = null
  memberSearchQuery.value = ''
  searchResults.value = []
}

const confirming = ref(false)

// `UpdateNameRequest.name` on the backend requires 4-16 chars, no leading/
// trailing space (`PUT /team/{id}/name`) - but only IF a name is actually
// sent; leaving the field blank is valid (keeps the auto-generated name), so
// this only fires when the user typed something that doesn't fit the rule.
function teamNameError(): string | null {
  const trimmed = teamName.value.trim()
  if (!trimmed) return null
  if (trimmed.length < 4 || trimmed.length > 16) return 'Team name must be 4-16 characters'
  return null
}

// NOTE: `POST /team/create` currently has no required fields at all (no name,
// no logo) - so there's nothing else for Confirm to validate. Left
// always-clickable otherwise on purpose; add a check here if the team later
// decides something more should be required (e.g. a minimum member count).
async function confirm() {
  const nameError = teamNameError()
  if (nameError) {
    alert(nameError)
    return
  }

  confirming.value = true
  try {
    // edit mode reuses the existing team, create mode makes a new one first
    const teamId = props.teamId ?? (await teamApi.create()).id
    // original* are empty/null in create mode, so this only skips unchanged
    // values when editing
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
        // `POST /team/create` already made the creator (the logged-in user)
        // a member - if that same person also ends up in pendingMembers
        // (e.g. they searched for and added themselves), this call 409s
        // ("already a member"). That's a harmless no-op, not a real failure -
        // swallowing it here is what lets every OTHER queued member still
        // get added instead of the whole loop aborting on the first 409.
        if (!(axios.isAxiosError(e) && e.response?.status === 409)) throw e
      }
    }
    // TODO: where Confirm should send the user next isn't decided yet -
    // teamInfo is a reasonable placeholder until that's settled
    goToTeamInfo(teamId)
  } catch (e) {
    console.error('failed to save team', e)
    // backend sends error messages as a list of strings - show them if present
    const data = axios.isAxiosError(e) ? e.response?.data : null
    const reason = Array.isArray(data) ? `: ${data.join(', ')}` : ''
    alert((isEdit.value ? 'Failed to save team' : 'Failed to create team') + reason)
  } finally {
    confirming.value = false
  }
}

function goToTeamInfo(teamId: string) {
  router.push({
    name: 'teamInfo',
    params: { teamId },
    query: props.tournamentId ? { tournamentId: props.tournamentId } : {},
  })
}

// nothing was persisted before Confirm, so cancelling is just leaving
function cancel() {
  if (props.teamId) goToTeamInfo(props.teamId)
  else router.push({ name: 'teams' })
}
</script>

<template>
  <div class="team-create-page">
    <NavBar :active="activeTab" />

    <main class="team-create-main">
      <section class="team-create-members">
        <input
          v-model="teamName"
          type="text"
          class="team-create-name"
          :placeholder="namePlaceholder"
          maxlength="16"
        />

        <p v-if="rosterLocked" class="team-create-locked">
          Team is registered to a tournament, members can't be changed
        </p>
        <div v-else class="team-create-search">
          <div class="team-create-search__bar">
            <SearchBar v-model="memberSearchQuery" placeholder="Search users to add" />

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
  /* same visual language as SearchBar's own `.search-bar` */
  width: 100%;
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  background: var(--color-surface);
  color: var(--color-text);
  padding: 10px 14px;
  font: inherit;
}

.team-create-locked {
  margin: 0;
  color: var(--color-text-muted);
}

.team-create-search {
  /* search bar + button together span the full column width (same as the
     Members table below) - the bar (flex: 1, its own default) takes
     whatever's left after the button claims its own square width. The
     explicit height is what lets AddButton's `stretch` variant (height:100%
     + aspect-ratio) resolve to a real square - see AddButton.vue. Picked to
     match SearchBar's own natural rendered height (padding + border + line). */
  display: flex;
  align-items: stretch;
  gap: 12px;
  height: 42px;
}

.team-create-search__bar {
  /* anchors the results dropdown below - flex:1 + display:flex lets SearchBar's
     own `flex: 1` still fill this wrapper's width exactly as before */
  position: relative;
  flex: 1;
  min-width: 0;
  display: flex;
}

.team-create-results {
  /* overlay: same width as the search bar (not the + button), floats above
     the Members table instead of pushing it down */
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

/* `.row:hover` (class + pseudo-class, specificity 0-2-0) would otherwise beat
   `.row--selected` alone (0-1-0) and win on a hovered selected row - swapping
   its background back to --color-bg while the text stayed --color-primary-text
   (which happens to equal --color-bg exactly), making the nickname invisible.
   Combining both classes on one compound selector (0-3-0) always wins instead,
   regardless of declaration order. */
.team-create-results__row.team-create-results__row--selected:hover {
  background: var(--color-primary);
  color: var(--color-primary-text);
}

.team-create-results__match {
  color: var(--color-primary);
  font-weight: 700;
}

.team-create-results__row--selected .team-create-results__match {
  /* the row's own background is already --color-primary - inherit the
     selected row's (high-contrast) text color instead of disappearing */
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
  /* gives the circle below (width: 100%) an actual width to resolve against -
     without this, a flex column with align-items: center sizes a child with
     no explicit width to its own (empty) content, collapsing it to ~0 */
  width: 100%;
  max-width: 400px;
  position: relative;
}

.team-create-logo__circle {
  /* same size/position as `.team-info-logo__img` in TeamInfoPage.vue (max-width
     capped on the wrap above, this just fills that reserved box) */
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
