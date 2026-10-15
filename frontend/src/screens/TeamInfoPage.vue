<script setup lang="ts">
    import { computed, ref, watch } from 'vue';
    import { useRouter } from 'vue-router';
    import NavBar from '../components/NavBar.vue';
    import ListPanelGeneric from '../components/ListPanelGeneric.vue';
    import type { NavTab } from '../data/nav';
    import { formatDate, formatTime } from '../data/filters';
    import { getTeamPoints } from '../data/points';
    import { teamApi } from '../sections/team/teamApi';
    import type { TeamResponse } from '../sections/team/bodyClasses';
    import type { TeamMemberResponse } from '../sections/teammember/bodyClasses';
    import type { PointResponse } from '../sections/point/bodyClasses';
    import { tournamentApi } from '../sections/tournament/tournamentApi';
    import type { TournamentResponse } from '../sections/tournament/bodyClasses';
    import { teamLogoSrc } from '../helpers/teamIcons';
    import { currentUser, isAuthenticated } from '../data/session';
    import JoinTournamentForm from '../sections/participant/JoinTournamentForm.vue';

    // props for which team to show, in which tournament (needed for optimalization)
    const props = defineProps<{
        // what team to show
        teamId: string
        // in which tournament is the team joined (for optimalization)
        tournamentId?: string
    }>()

    // mark teams as active tab on navbar
    const activeTab: NavTab = "teams"
    const router = useRouter()

    // helper variables
    const team = ref<TeamResponse | null>(null)
    const members = ref<TeamMemberResponse[]>([])
    const points = ref<PointResponse[]>([])
    const tournament = ref<TournamentResponse | null>(null)
    const error = ref<string | null>(null)

    // is the team already a participant of the tournament
    const isJoined = ref(false)

    // did the tournament start?
    const tournamentNotStarted = computed(() => tournament.value == null || tournament.value?.state === 'NOT_STARTED')

    // is current auth. user team leader?
    const isLeader = computed(() =>
        members.value.some((m) => m.userId === currentUser.value?.id && m.isLeader)
    )

    // callback for joining the tournament
    // updates the helper variables
    function onJoined(joinedTournament: TournamentResponse) {
        isJoined.value = true
        tournament.value = joinedTournament
    }

    // callback for deletion of team
    // tries to delete the team
    async function deleteTeam() {
        if (!confirm(`Really delete team ${team.value?.name}?`)) return
        try {
            // delete team
            await teamApi.delete(props.teamId)
            // team is gone, go back to teams list
            router.push({ name: 'teams' })

        } catch (e) {
            console.error('Failed to delete team :(', e)
            alert('ERROR: Failed to delete team!')
        }
    }

    // reload team + members + points whenever teamId or tournamentId changes
    watch(() => [props.teamId, props.tournamentId] as const, async ([teamId, tournamentId]) => {
        error.value = null
        try {
            // get team and tournament info
            [team.value, points.value, tournament.value] = await Promise.all([
                teamApi.getById(teamId),
                tournamentId ? getTeamPoints(teamId, tournamentId) : [],
                tournamentId ? tournamentApi.getById(tournamentId) : null,
            ])
            // team response already contains its members
            members.value = team.value.users
            // team can be in only one tournament, response says which
            isJoined.value = team.value.tournamentId !== null
            // opened without tournament but team already joined one - load it for its title/state
            if (!tournament.value && team.value.tournamentId) {
                tournament.value = await tournamentApi.getById(team.value.tournamentId)
            }

        } catch (e) {
            console.error('Failed to load team :(', e)
            error.value = 'Failed to load team :('
        }
    }, { immediate: true })
</script>

<template>
    <div class="team-info-page">
        <!-- NAVBAR -->
        <NavBar :active="activeTab"></NavBar>

        <!-- SITE BODY -->
        <p v-if="error">{{ error }}</p>
        <main v-else class="team-info-main">
            <!-- LIST MEMBERS OF THE TEAM -->
            <ListPanelGeneric
                :title="team?.name"
                :items="members"
                :col-widths="['50%', '50%']"
                :row-hover="false"
            >
                <template #head>
                    <th>Members</th>
                    <th>Joined</th>
                </template>
                <template #row="{ item }">
                    <template v-if="item">
                        <td class="team-info-member__name" :class="{ 'team-info-me': item.userId === currentUser?.id }">
                            <span v-if="item.userId === currentUser?.id" class="team-info-me__badge">You</span>
                            <RouterLink :to="{ name: 'userProfile', params: { userId: item.userId } }" class="user-link">
                                {{ item.nickname }}
                            </RouterLink>
                            <img
                                v-if="item.isLeader"
                                src="../assets/crown.svg"
                                alt="Leader"
                                title="Leader"
                                class="team-info-member__crown"
                            />
                        </td>
                        <td>{{ formatDate(item.joinedDate) }}</td>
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

                <!-- LEADER ACTIONS, only before the tournament starts -->
                <template v-if="tournamentNotStarted && isAuthenticated && isLeader">
                    <!-- JOIN TOURNAMENT FORM -->
                    <JoinTournamentForm
                        :team-id="teamId"
                        :member-count="members.length"
                        :joined-tournament="isJoined ? tournament : null"
                        @joined="onJoined"
                    />

                    <!-- EDIT + DELETE, team buttons-->
                    <div class="team-info-actions">
                        <RouterLink
                            :to="{ name: 'teamEdit', params: { teamId }, query: { tournamentId } }"
                            class="team-info-actions__btn team-info-actions__btn--edit"
                        >
                            Edit team
                        </RouterLink>
                        <!-- backend refuses deleting a team registered to tournament -->
                        <button
                            v-if="!isJoined"
                            type="button"
                            class="team-info-actions__btn team-info-actions__btn--delete"
                            @click="deleteTeam"
                        >
                            Delete team
                        </button>
                    </div>
                </template>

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
                            <td>
                                <RouterLink :to="{ name: 'userProfile', params: { userId: item.scoredByUserId } }" class="user-link">
                                    {{ item.scoredByNickname }}
                                </RouterLink>
                            </td>
                            <td>{{ formatDate(item.dateTime) }} {{ formatTime(item.dateTime) }}</td>
                        </template>
                    </template>
                </ListPanelGeneric>
            </section>
        </main>
    </div>
</template>

<style scoped>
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

.user-link {
    color: inherit;
    text-decoration: none;
}

.user-link:hover {
    text-decoration: underline;
}

.team-info-me {
    position: relative;
    color: var(--color-green);
}

.team-info-me__badge {
    position: absolute;
    left: 8px;
    top: 50%;
    transform: translateY(-50%);
    padding: 1px 8px;
    border: 1px solid var(--color-green);
    border-radius: var(--radius);
    font-size: 14px;
}

.team-info-member__crown {
    width: 28px;
    height: 28px;
    padding-bottom: 5px;
    vertical-align: middle;
}

.team-info-logo {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 30px;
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

.team-info-actions__btn--edit {
    background: var(--color-surface);
    color: var(--color-text);
    border: 1px solid var(--color-border);
    text-decoration: none;
}

.team-info-actions__btn--delete {
    background: var(--color-live);
}

.team-info-logo__img {
    width: 100%;
    max-width: 400px;
    aspect-ratio: 1;
    object-fit: contain;
}
</style>
