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
    import { teamLogoSrc } from '../helpers/teamIcons';
    import { currentUser, isAuthenticated } from '../data/session';

    // props for which team to show, in which tournament (needed for optimalization)
    const props = defineProps<{
        teamId: string
        tournamentId?: string
    }>()

    // mark teams as active tab on navbar
    const activeTab: NavTab = "teams"

    // helper variables
    const team = ref<TeamResponse | null>(null)
    const members = ref<TeamMemberResponse[]>([])
    const points = ref<PointResponse[]>([])
    const tournament = ref<TournamentResponse | null>(null)
    const error = ref<string | null>(null)

    // is the team already a participant of the tournament
    const isJoined = ref(false)
    const isDeleted = ref(false)

    // did the tournament start
    const tournamentNotStarted = computed(() => tournament.value?.state === 'NOT_STARTED')

    // unauthenticated (currentUser === null) never matches any real member's
    // userId, so this naturally stays false for logged-out visitors - they
    // can still see the team, just not manage it
    const isLeader = computed(() =>
        members.value.some((m) => m.userId === currentUser.value?.id && m.isLeader)
    )

    // leader can edit team only before the tournament starts
    const canLeaderEdit = computed(() =>
        isLeader.value && tournamentNotStarted.value
    )

    // callback for join tournament button
    async function joinTournament() {
        if (!props.tournamentId) return
        try {
            // join tournament
            await participantApi.add(props.tournamentId, { teamId: props.teamId })
            // mark it as joined
            isJoined.value = true
        } catch (e) {
            console.error('failed to join tournament', e)
            alert('Failed to join tournament')
        }
    }

    // callback for deletion of team
    async function deleteTeam() {
        if (!confirm(`Really delete team ${team.value?.name}?`)) return
        try {
            // delete team
            await teamApi.delete(props.teamId)
            // mark it as deleted
            isDeleted.value = true
        } catch (e) {
            console.error('failed to delete team', e)
            alert('Failed to delete team')
        }
    }

    // callback for removal of team member
    async function removeMember(member: TeamMemberResponse) {
        try {
            // remove team member
            await teamMemberApi.remove(props.teamId, member.userId)
            // remove it from member list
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
            // get team and tournament info
            let participants
            [team.value, points.value, tournament.value, participants] = await Promise.all([
                teamApi.getById(teamId),
                tournamentId ? getTeamPoints(teamId, tournamentId) : [],
                tournamentId ? tournamentApi.getById(tournamentId) : null,
                tournamentId ? participantApi.getAll(tournamentId) : [],
            ])
            // team response already contains its members
            members.value = team.value.users
            // check if the team is in some tournament
            isJoined.value = participants.some((p) => p.teamId === teamId)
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

        <!-- TODO: DEBUG print -->
        <div v-if="isLeader || tournament" class="team-info-status">
            <span v-if="isLeader">Leader</span>
            <span v-if="tournament">{{ tournament.state }}</span>
        </div>

        <!-- SITE BODY -->
        <p v-if="isDeleted" class="team-info-status">Team was deleted :(</p>
        <p v-else-if="error">{{ error }}</p>
        <main v-else class="team-info-main">
            <!-- LIST MEMBERS OF THE TEAM -->
            <ListPanelGeneric
                :title="team?.name"
                :items="members"
                :col-widths="canLeaderEdit ? ['', '', '64px'] : ['', '']"
                :row-hover="false"
            >
                <template #head>
                    <th>Members</th>
                    <th>Joined</th>
                    <th v-if="canLeaderEdit" class="panel__action-cell"></th>
                </template>
                <template #row="{ item }">
                    <template v-if="item">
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
                        <td v-if="canLeaderEdit" class="panel__action-cell">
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
                </template>
            </ListPanelGeneric>

            <section class="team-info-logo">
                <!-- TEAM LOGO -->
                <img
                    v-if="team"
                    :src="teamLogoSrc(team.logo, team.id)"
                    :alt="team.name"
                    class="team-info-logo__img"
                />

                <!-- LEADER ACTIONS, only before the tournament starts and only for
                     logged-in users - individual buttons stay disabled (not hidden)
                     for a logged-in user who just isn't THIS team's leader, so the
                     feature's existence is still visible to them -->
                <div v-if="tournamentNotStarted && isAuthenticated" class="team-info-actions">
                    <button
                        type="button"
                        class="team-info-actions__btn team-info-actions__btn--join"
                        :disabled="!isLeader || isJoined"
                        @click="joinTournament"
                    >
                        {{ isJoined ? 'Already joined' : 'Join tournament' }}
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
                    :col-widths="['', '', '']"
                    :row-hover="false"
                    class="team-info-points"
                >
                    <template #head>
                        <th>Points</th>
                        <th>Scored by</th>
                        <th>When</th>
                    </template>
                    <template #row="{ item }">
                        <template v-if="item">
                            <td>{{ item.value }}</td>
                            <td>{{ item.scoredByNickname }}</td>
                            <td>{{ formatDate(item.dateTime) }} {{ formatTime(item.dateTime) }}</td>
                        </template>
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
    align-items: start;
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
    margin-top: 32px;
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
