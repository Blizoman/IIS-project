<!--
  @author Andrej Bližnák (xblizna00)
  @description Manages tournament approval, filtering and paginated loading.
-->
<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import PillButton from '../../components/PillButton.vue'
import AdminActionButton from '../../buttons/AdminActionButton.vue'
import ListPanelGeneric from '../../components/ListPanelGeneric.vue'
import { PAGE_SIZE } from '../../helpers/useStatePaging'
import { tournamentApi } from '../tournament/tournamentApi'
import type { TournamentResponse } from '../tournament/bodyClasses'
import type { ApprovedState } from '../../states/approvedState'

const APPROVAL_STATES: ApprovedState[] = ['PENDING', 'APPROVED', 'REJECTED']
const selectedApproval = ref<ApprovedState>('PENDING')

// Loaded with EXISTING tournamnets
const tournaments = ref<TournamentResponse[]>([])

const nextTournamentPage = ref(0)   // num of next page
const hasMoreTournaments = ref(true)// If there is pressence of more pages -> true
let loadingTournamentPage = false   // Lock before loading next page

// Ignore outdated API responses after switching approval filters.
let generation = 0

// Loader for tournaments
async function loadNextTournaments() {
  if (!hasMoreTournaments.value || loadingTournamentPage) return

  // lock loading
  loadingTournamentPage = true
  const current = generation

  try {
    const result = await tournamentApi.getAll({
      wantedApprovedState: selectedApproval.value,
      page: nextTournamentPage.value,
      size: PAGE_SIZE, //paging by 20
    })
    // the approval state was changed while waiting -> this response is outdated
    if (current !== generation) return

    tournaments.value.push(...result.content)
    hasMoreTournaments.value = result.number + 1 < result.totalPages
    nextTournamentPage.value++
  } 
  catch (e) {
    console.error('failed to load tournaments', e)
  } 
  finally {
    if (current === generation) {
      loadingTournamentPage = false
    }
  }
}

// Resets the values ag.: pageNum generation etc 
// ( when other approval tab selected, or a tournament was approved/rejected)
async function resetAndLoadTournaments() {
  generation++
  loadingTournamentPage = false
  tournaments.value = []
  nextTournamentPage.value = 0
  hasMoreTournaments.value = true
  await loadNextTournaments()
}

// When STATE changes, call fun for reset pagging
watch(selectedApproval, resetAndLoadTournaments)

async function approveTournament(t: TournamentResponse) {
  try {
    await tournamentApi.approve(t.id)
    await resetAndLoadTournaments()
  } 
  catch (e) {
    console.error('failed to approve tournament', e)
    alert('Failed to approve tournament')
  }
}

async function rejectTournament(t: TournamentResponse) {
  try {
    await tournamentApi.reject(t.id)
    await resetAndLoadTournaments()
  } 
  catch (e) {
    console.error('failed to reject tournament', e)
    alert('Failed to reject tournament')
  }
}

// For first load
onMounted(resetAndLoadTournaments)
</script>

<template>
  <section class="admin-body">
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
</template>

<style scoped>
.admin-body {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.admin-approval-toggle {
  display: flex;
  gap: 12px;
}

/* flex row for the tournament Approve/Reject cell - just two buttons, no
   need to keep either aligned across rows */
.admin-actions {
  display: grid;
  grid-template-columns: 90px 90px;
  gap: 8px;
  justify-content: center;
}
</style>
