<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import NavBar from '../components/NavBar.vue'
import SearchBar from '../components/SearchBar.vue'
import AddButton from '../components/AddButton.vue'
import ListPanelGeneric from '../components/ListPanelGeneric.vue'
import type { NavTab } from '../data/nav'
import { teamApi } from '../sections/team/teamApi'
import { teamMemberApi } from '../sections/teammember/teamMemberApi'
import { userApi } from '../sections/user/userApi'
import type { UserResponse } from '../sections/user/bodyClasses'
import { useDebounced } from '../helpers/debouncedRef'
import { teamLogoIcon, TEAM_ICON_COUNT } from '../helpers/teamIcons'

const activeTab: NavTab = 'teams'
const router = useRouter()

// Everything below is staged locally and only sent to the backend once
// Confirm is clicked - `POST /team/create` takes no body at all (auto name +
// random logo), so there is nothing to persist before the team actually
// exists. Confirm then creates it and replays the staged logo/members as
// real `updateLogo`/`teamMemberApi.add` calls.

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

function removePendingMember(userId: string) {
  pendingMembers.value = pendingMembers.value.filter((m) => m.userId !== userId)
}

// bound to the input immediately; the actual lookup uses the debounced value
// below so a fast typist doesn't fire a request per keystroke
const memberSearchQuery = ref('')
const appliedMemberSearch = useDebounced(memberSearchQuery, 300)
const searchResults = ref<UserResponse[]>([])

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
      (u) => !pendingMembers.value.some((m) => m.userId === u.id),
    )
  } catch (e) {
    console.error('failed to search users', e)
  }
})

function addPendingMember(user: UserResponse) {
  pendingMembers.value.push({ userId: user.id, nickname: user.nickname })
  searchResults.value = searchResults.value.filter((u) => u.id !== user.id)
}

// the single "+" beside the search bar adds the top match - rows in the
// dropdown below stay clickable too, for picking a different one when
// several users match the same query
function addTopSearchResult() {
  if (searchResults.value.length) addPendingMember(searchResults.value[0])
}

const confirming = ref(false)

// NOTE: `POST /team/create` currently has no required fields at all (no name,
// no logo) - so there's nothing for Confirm to validate against today. Left
// always-clickable on purpose; add a check here if the team later decides
// something should be required (e.g. a logo, or a minimum member count).
async function confirm() {
  confirming.value = true
  try {
    const team = await teamApi.create()
    if (selectedLogo.value !== null) await teamApi.updateLogo(team.id, selectedLogo.value)
    for (const member of pendingMembers.value) {
      await teamMemberApi.add(team.id, { userId: member.userId })
    }
    // TODO: where Confirm should send the user next isn't decided yet -
    // teamInfo is a reasonable placeholder until that's settled
    router.push({ name: 'teamInfo', params: { teamId: team.id } })
  } catch (e) {
    console.error('failed to create team', e)
    alert('Failed to create team')
  } finally {
    confirming.value = false
  }
}

// nothing was persisted before Confirm, so cancelling is just leaving
function cancel() {
  router.push({ name: 'teams' })
}
</script>

<template>
  <div class="team-create-page">
    <NavBar :active="activeTab" />

    <main class="team-create-main">
      <section class="team-create-members">
        <div class="team-create-search">
          <SearchBar v-model="memberSearchQuery" placeholder="Search users to add" />
          <AddButton stretch :disabled="!searchResults.length" @click="addTopSearchResult" />
        </div>

        <ul v-if="searchResults.length" class="team-create-results">
          <li
            v-for="user in searchResults"
            :key="user.id"
            class="team-create-results__row"
            @click="addPendingMember(user)"
          >
            {{ user.nickname }}
          </li>
        </ul>

        <ListPanelGeneric title="Members" :items="pendingMembers" :col-widths="['', '', '64px']">
          <template #head>
            <th>Members</th>
            <th>Joined</th>
            <th></th>
          </template>
          <template #row="{ item }">
            <template v-if="item">
              <td>{{ item.nickname }}</td>
              <td>Pending</td>
              <td class="team-create-member__remove-cell">
                <AddButton variant="remove" compact @click="removePendingMember(item.userId)" />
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

.team-create-results {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.team-create-results__row {
  padding: 8px 14px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  cursor: pointer;
}

.team-create-results__row:hover {
  background: var(--color-bg);
}

.team-create-member__remove-cell {
  text-align: right;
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
