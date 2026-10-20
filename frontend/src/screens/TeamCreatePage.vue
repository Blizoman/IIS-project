<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import axios from 'axios'
import { useRouter } from 'vue-router'
import NavBar from '../components/NavBar.vue'
import FormActions from '../components/FormActions.vue'
import TitleInput from '../components/TitleInput.vue'
import LogoPicker from '../components/LogoPicker.vue'
import TeamMembersEditor from '../sections/teammember/TeamMembersEditor.vue'
import type { NavTab } from '../data/nav'
import { teamApi } from '../sections/team/teamApi'
import { teamMemberApi } from '../sections/teammember/teamMemberApi'
import type { TeamMemberResponse } from '../sections/teammember/bodyClasses'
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

// picked logo (index), null = nothing picked
const selectedLogo = ref<number | null>(null)

// members changed in UI, sent to backend on Confirm
const pendingMembers = ref<{ userId: string; nickname: string }[]>([])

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
        <TitleInput
          v-model="teamName"
          :placeholder="namePlaceholder"
          :maxlength="ColumnMaxSize.Team.NAME"
          :size="40"
        />

        <!-- SEARCH + MEMBERS OF THE TEAM -->
        <TeamMembersEditor
          v-model:pending="pendingMembers"
          v-model:removed-ids="removedMemberIds"
          :team-id="props.teamId"
          :existing-members="existingMembers"
          :in-tournament="inTournament"
        />
      </section>

      <!-- TEAM LOGO + PICKER -->
      <section class="team-create-logo">
        <LogoPicker v-model="selectedLogo" />
      </section>
    </main>

    <!-- CANCEL + CONFIRM -->
    <FormActions :busy="confirming" @cancel="cancel" @confirm="confirm" />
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

.team-create-logo {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 32px;
  position: relative;
}

@media (max-width: 900px) {
  .team-create-main {
    grid-template-columns: 1fr;
    padding: 24px;
  }
}
</style>
