<script setup lang="ts">
    import { computed, ref, watch } from 'vue';
    import NavBar from '../components/NavBar.vue';
    import ListPanelGeneric from '../components/ListPanelGeneric.vue';
    import type { NavTab } from '../data/nav';
    import { formatDate, formatTime } from '../data/filters';
    import { getTeamPoints } from '../data/points';
    import { teamApi } from '../sections/team/teamApi';
    import type { TeamResponse } from '../sections/team/bodyClasses';
    import { teamMemberApi } from '../sections/teammember/teamMemberApi';
    import type { TeamMemberResponse } from '../sections/teammember/bodyClasses';
    import type { PointResponse } from '../sections/point/bodyClasses';
    import { tournamentApi } from '../sections/tournament/tournamentApi';
    import type { TournamentResponse } from '../sections/tournament/bodyClasses';
    import { participantApi } from '../sections/participant/participantApi';

    // props for which team to show, in which tournament, what user is logged in
    const props = defineProps<{
        teamId: string
        tournamentId?: string
        userId?: string
    }>()

    // mark active teams as active tab on navbar
    const activeTab: NavTab = "teams"

    const team = ref<TeamResponse | null>(null)
    const members = ref<TeamMemberResponse[]>([])
    const points = ref<PointResponse[]>([])
    const tournament = ref<TournamentResponse | null>(null)
    const error = ref<string | null>(null)

    // is the team already a participant of the tournament
    const isRegistered = ref(false)
    const isDeleted = ref(false)

    // is the tournament onging
    const tournamentNotStarted = computed(() => tournament.value?.state === 'NOT_STARTED')

    // true when the leader is logged in
    const isLeader = computed(() =>
        members.value.some((m) => m.userId === props.userId && m.isLeader)
    )

    // leader can edit team only before the tournament starts
    const canLeaderEdit = computed(() =>
        isLeader.value && tournamentNotStarted
    )

    async function joinTournament() {
        if (!props.tournamentId) return
        try {
            await participantApi.add(props.tournamentId, { teamId: props.teamId })
            isRegistered.value = true
        } catch (e) {
            console.error('failed to join tournament', e)
            alert('Failed to join tournament')
        }
    }

    async function deleteTeam() {
        if (!confirm(`Really delete team ${team.value?.name}?`)) return
        try {
            await teamApi.delete(props.teamId)
            isDeleted.value = true
        } catch (e) {
            console.error('failed to delete team', e)
            alert('Failed to delete team')
        }
    }

    async function removeMember(member: TeamMemberResponse) {
        try {
            await teamMemberApi.remove(props.teamId, member.userId)
            members.value = members.value.filter((m) => m.userId !== member.userId)
        } catch (e) {
            console.error('failed to remove member', e)
            alert(`Failed to remove ${member.nickname}`)
        }
    }

    // reload team + members + points whenever teamId or tournamentId changes
    watch(() => [props.teamId, props.tournamentId] as const, async ([teamId, tournamentId]) => {
        error.value = null
        try {
            // get team info
            let participants
            [team.value, members.value, points.value, tournament.value, participants] = await Promise.all([
                teamApi.getById(teamId),
                teamMemberApi.getAll(teamId),
                tournamentId ? getTeamPoints(teamId, tournamentId) : [],
                tournamentId ? tournamentApi.getById(tournamentId) : null,
                tournamentId ? participantApi.getAll(tournamentId) : [],
            ])
            isRegistered.value = participants.some((p) => p.teamId === teamId)
        } catch (e) {
            console.error('failed to load team', e)
            error.value = 'Failed to load team'
        }
    }, { immediate: true })
</script>

<template>
    <div class="team-info-page">
        <!-- NAVBAR -->
        <NavBar :active="activeTab"></NavBar>

        <!-- TODO: DEBUG just for now -->
        <div v-if="isLeader || tournament" class="team-info-status">
            <span v-if="isLeader">Leader</span>
            <span v-if="tournament">{{ tournament.state }}</span>
        </div>

        <!-- SITE BODY -->
        <p v-if="isDeleted" class="team-info-status">Team was deleted</p>
        <p v-else-if="error">{{ error }}</p>
        <main v-else class="team-info-main">
            <!-- LIST MEMBERS OF THE TEAM -->
            <ListPanelGeneric :title="team?.name" :items="members">
                <template #head>
                    <th>Members</th>
                    <th>Joined</th>
                    <th v-if="canLeaderEdit" class="team-info-member__remove-cell"></th>
                </template>
                <template #row="{ item }">
                    <td class="team-info-member__name">
                        {{ item.nickname }}
                        <img
                            v-if="item.isLeader"
                            src="../assets/crown.svg"
                            alt="Leader"
                            title="Leader"
                            class="team-info-member__crown"
                        />
                    </td>
                    <td>{{ formatDate(item.joinedDate) }}</td>
                    <td v-if="canLeaderEdit" class="team-info-member__remove-cell">
                        <!-- leader can't remove themselves, team would end up without leader -->
                        <button
                            v-if="!item.isLeader"
                            type="button"
                            class="team-info-member__remove"
                            :title="`Remove ${item.nickname}`"
                            @click="removeMember(item)"
                        >
                            <img src="../assets/trash.svg" alt="Remove" />
                        </button>
                    </td>
                </template>
            </ListPanelGeneric>

            <section class="team-info-logo">
                <!-- TEAM LOGO -->
                <img
                    v-if="team?.logo"
                    :src="`data:image/png;base64,${team.logo}`"
                    :alt="team.name"
                    class="team-info-logo__img"
                />
                <img
                    v-else
                    src="../assets/02_avatar_head.png"
                    alt="No logo"
                    class="team-info-logo__img"
                />

                <!-- LEADER ACTIONS, only before the tournament starts-->
                <div v-if="tournamentNotStarted" class="team-info-actions">
                    <button
                        type="button"
                        class="team-info-actions__btn team-info-actions__btn--join"
                        :disabled="!isLeader || isRegistered"
                        @click="joinTournament"
                    >
                        {{ isRegistered ? 'Already joined' : 'Join tournament' }}
                    </button>
                    <button
                        type="button"
                        class="team-info-actions__btn team-info-actions__btn--delete"
                        :disabled="!isLeader"
                        @click="deleteTeam"
                    >
                        Delete team
                    </button>
                </div>

                <!-- POINTS OF THE TEAM IN THE TOURNAMENT -->
                <ListPanelGeneric
                    v-if="tournamentId && !tournamentNotStarted"
                    :title="`Scored points in ${tournament?.title ?? ''}`"
                    :items="points"
                    class="team-info-points"
                >
                    <template #head>
                        <th>Points</th>
                        <th>Scored by</th>
                        <th>When</th>
                    </template>
                    <template #row="{ item }">
                        <td>{{ item.value }}</td>
                        <td>{{ item.scoredByNickname }}</td>
                        <td>{{ formatDate(item.dateTime) }} {{ formatTime(item.dateTime) }}</td>
                    </template>
                </ListPanelGeneric>
            </section>
        </main>
    </div>
</template>

<style scoped>
.team-info-status {
    display: flex;
    gap: 32px;
    margin: 16px 100px 0;
    color: var(--color-text);
    font-size: 24px;
    font-weight: 700;
}

.team-info-page {
    min-height: 100vh;
    display: flex;
    flex-direction: column;
}

.team-info-main {
    flex: 1;
    display: grid;
    grid-template-columns: 1fr 1fr;
    align-items: start; /* panel only as tall as the member list */
    gap: 24px;
    padding: 32px 100px;
}

.team-info-main .team-info-member__name {
    font-size: 28px;
}

.team-info-member__crown {
    width: 28px;
    height: 28px;
    padding-bottom: 5px;
    vertical-align: middle;
}

/* push trash cans to the right edge of the table */
.team-info-member__remove-cell {
    text-align: right;
}

.team-info-member__remove {
    border: none;
    background: transparent;
    padding: 4px;
    cursor: pointer;
    opacity: 0.8;
}

.team-info-member__remove:hover {
    opacity: 1;
}

.team-info-member__remove img {
    display: block;
    width: 24px;
    height: 24px;
}

.team-info-logo {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 16px;
}

.team-info-points {
    width: 100%;
    margin-top: 32px; /* space between logo and points list */
}

.team-info-actions {
    display: flex;
    gap: 16px;
}

.team-info-actions__btn {
    border: none;
    border-radius: var(--radius);
    padding: 10px 20px;
    color: var(--color-primary-text);
    font: inherit;
    font-weight: 600;
    cursor: pointer;
}

.team-info-actions__btn--join {
    background: var(--color-primary);
}

.team-info-actions__btn--delete {
    background: var(--color-live);
}

.team-info-actions__btn:disabled {
    opacity: 0.4;
    cursor: not-allowed;
}

.team-info-logo__img {
    width: 100%;
    max-width: 400px;
    aspect-ratio: 1;
    object-fit: contain;
}

</style>
