<script setup lang="ts">
    import { computed, ref, watch } from 'vue';
    import { useRouter } from 'vue-router';
    import NavBar from '../components/NavBar.vue';
    import ListPanelGeneric from '../components/ListPanelGeneric.vue';
    import Spider from '../components/Spider.vue';
    import type { NavTab } from '../data/nav';
    import { formatDate } from '../data/filters';
    import { tournamentApi } from '../sections/tournament/tournamentApi';
    import type { TournamentResponse } from '../sections/tournament/bodyClasses';
    import { participantApi } from '../sections/participant/participantApi';
    import type { ParticipantResponse } from '../sections/participant/bodyClasses';
    import { currentUser, isAuthenticated } from '../data/session';
    import { extractErrorMessage } from '../helpers/apiErrors';
    import { userApi } from '../sections/user/userApi';

    // define prop to which tournament to show
    const props = defineProps<{
        tournamentId: string
    }>()

    // mark tournaments as active tab on navbar
    const activeTab: NavTab = 'tournaments'
    const router = useRouter()

    // helper variables
    const tournament = ref<TournamentResponse | null>(null)
    const participants = ref<ParticipantResponse[]>([])
    const error = ref<string | null>(null)

    // participants waiting for approval / already approved
    const pending = computed(() => participants.value.filter((p) => p.approvedState === 'PENDING'))
    const joined = computed(() => participants.value.filter((p) => p.approvedState === 'APPROVED'))

    // is the logged user the tournament manager
    const isTournamentManager = computed(() =>
        !!currentUser.value
        && tournament.value?.creatorId === currentUser.value.id
    )

    // did tournament Start?
    const tournamentNotStarted = computed(() => tournament.value?.state === 'NOT_STARTED')

    // reason msg why the tournament cant be started
    const startBlockedReason = computed(() => {
        if (tournament.value?.approvedState !== 'APPROVED') return 'Tournament is not approved by admin yet'
        if (joined.value.length === 0) return 'No joined participants'
        if (joined.value.length % 2 !== 0) return 'Number of joined participants must be even'
        return ''
    })

    // find the participant record of logged user
    const loggedUserParticipant = computed(() =>
        participants.value.find((p) => p.userId !== null && p.userId === currentUser.value?.id) ?? null
    )

    // ids of teams the logged user is member of
    const myTeamIds = ref<string[]>([])
    watch(currentUser, async (user) => {
        myTeamIds.value = user ? (await userApi.teams(user.id)).map((t) => t.id) : []
    }, { immediate: true })

    // is this participant the logged user (solo) or his team?
    function isMe(p: ParticipantResponse) {
        if (p.teamId !== null) return myTeamIds.value.includes(p.teamId)
        return p.id === loggedUserParticipant.value?.id
    }

    // join button is for logged users in solo tournaments before start
    const showJoinButton = computed(() =>
        isAuthenticated.value
        && tournament.value?.participantType === 'SOLO'
        && tournamentNotStarted.value
    )

    // label of join button
    const joinBtnLabel = computed(() => {
        switch (loggedUserParticipant.value?.approvedState) {
            case 'PENDING': return 'Pending'
            case 'APPROVED': return 'Joined'
            case 'REJECTED': return 'Rejected'
            default: return 'Join tournament'
        }
    })

    // callback for join button
    function joinTournament() {
        // add participant (logged in user) into tournament
        runAction(() => participantApi.add(props.tournamentId), 'Failed to join tournament')
    }

    // name of participant
    function participantName(p: ParticipantResponse) {
        return p.teamName ?? p.userNickname ?? '?'
    }

    // load tournament and its participants
    async function loadTournament(tournamentId: string) {
        try {
            // get tournament info and all participants
            [tournament.value, participants.value] = await Promise.all([
                tournamentApi.getById(tournamentId),
                participantApi.getAll(tournamentId),
            ])
        } catch (e) {
            console.error('Failed to load tournament :(', e)
        }
    }

    // is some request in progress? (prevent double clicks)
    const busy = ref(false)

    // runs asnync action, then reloads tournament
    async function runAction(action: () => Promise<unknown>, failMessage: string) {
        busy.value = true
        try {
            await action()
            await loadTournament(props.tournamentId)
        } catch (e) {
            console.error(failMessage, e)
            // backend 400 carries the reason (e.g. "Only allowed before tournament start")
            alert(extractErrorMessage(e, failMessage))
        } finally {
            busy.value = false
        }
    }

    // callbacks for participant buttons
    function acceptParticipant(p: ParticipantResponse) {
        runAction(() => participantApi.approve(p.id), 'ERROR: Failed to accept participant!')
    }

    function declineParticipant(p: ParticipantResponse) {
        runAction(() => participantApi.reject(p.id), 'ERROR: Failed to decline participant!')
    }

    function removeParticipant(p: ParticipantResponse) {
        if (!confirm(`Really remove ${participantName(p)} from the tournament?`)) return
        runAction(() => participantApi.delete(p.id), 'ERROR: Failed to remove participant!')
    }

    // callback for start button
    function startTournament() {
        if (!confirm('Really start the tournament? Participants can\'t be changed after that.')) return
        runAction(() => tournamentApi.start(props.tournamentId), 'ERROR: Failed to start tournament!')
    }

    // callback for delete button
    async function deleteTournament() {
        if (!confirm(`Really delete tournament ${tournament.value?.title}?`)) return
        try {
            // delete tournament
            await tournamentApi.delete(props.tournamentId)
            // go back to tournaments list
            router.push({ name: 'tournaments' })
        } catch (e) {
            console.error('Failed to delete tournament :(', e)
            alert('ERROR: Failed to delete tournament!')
        }
    }

    // load tournament when tournament ID changes
    watch(() => props.tournamentId, loadTournament, { immediate: true })
</script>

<template>
    <div class="tournament-info-page">
        <!-- NAVBAR -->
        <NavBar :active="activeTab"></NavBar>

        <!-- SITE BODY -->
        <p v-if="error">{{ error }}</p>
        <main v-else class="tournament-info-main" :class="{ 'tournament-info-main--bracket': !tournamentNotStarted }">
            <!-- TOURNAMENT NAME + PRIZE + TYPE -->
            <div v-if="tournament" class="tournament-info-top">
                <div>
                    <div class="tournament-info-heading">
                        <h1 class="tournament-info-title">{{ tournament.title }}</h1>
                        <span class="tournament-info-type">
                            {{ tournament.participantType === 'SOLO' ? 'Solo' : `Team (${tournament.peopleInTeam})` }}
                        </span>
                        <!-- shown only until admin approves the tournament -->
                        <span
                            v-if="tournament.approvedState !== 'APPROVED'"
                            class="tournament-info-unapproved"
                        >
                            {{ tournament.approvedState === 'REJECTED' ? 'Rejected by admin' : 'Waiting for admin approval' }}
                        </span>
                        <!-- approved, shown only until the tournament starts -->
                        <span
                            v-else-if="tournamentNotStarted"
                            class="tournament-info-unapproved tournament-info-approved"
                        >
                            Approved by admin
                        </span>
                    </div>
                    <span class="tournament-info-prize">Sport: {{ tournament.sport }}</span>
                    <span class="tournament-info-prize">Prize: {{ tournament.prize }}</span>
                    <span class="tournament-info-prize">Manager: {{ tournament.creatorNickname }}</span>
                    <p v-if="tournament.description" class="tournament-info-description">
                        {{ tournament.description }}
                    </p>
                </div>
                <!-- JOIN BUTTON, only solo and logged in user -->
                <button
                    v-if="showJoinButton"
                    type="button"
                    class="tournament-info-actions__btn tournament-info-actions__btn--join"
                    :disabled="busy || !!loggedUserParticipant"
                    @click="joinTournament"
                >
                    {{ joinBtnLabel }}
                </button>
            </div>

            <!-- STARTED: BRACKET (fills the rest of the screen) -->
            <Spider
                v-if="tournament && !tournamentNotStarted"
                :tournament-id="props.tournamentId"
                :started="true"
            />

            <!-- NOT STARTED: PENDING AND JOINED LIST PANELS -->
            <div v-else class="tournament-info-panels">
                <!-- PENDING REQUESTS -->
                <ListPanelGeneric
                    title="Pending requests"
                    :items="pending"
                    :col-widths="['80%', '20%']"
                    :row-hover="false"
                >
                    <template #head>
                        <th>Name</th>
                        <th class="panel__action-cell"></th>
                    </template>
                    <template #row="{ item }">
                        <template v-if="item">
                            <td>
                                <RouterLink v-if="item.userId" :to="{ name: 'userProfile', params: { userId: item.userId } }" class="user-link">
                                    {{ participantName(item) }}
                                </RouterLink>
                                <RouterLink
                                    v-else-if="item.teamId"
                                    :to="{ name: 'teamInfo', params: { teamId: item.teamId }, query: { tournamentId } }"
                                    class="user-link"
                                >
                                    {{ participantName(item) }}
                                </RouterLink>
                                <template v-else>{{ participantName(item) }}</template>
                            </td>
                            <td class="panel__action-cell">
                                <div v-if="isTournamentManager && tournamentNotStarted" class="tournament-info-request-actions">
                                    <button
                                        type="button"
                                        class="tournament-info-accept"
                                        :disabled="busy"
                                        @click="acceptParticipant(item)"
                                    >
                                        Accept
                                    </button>
                                    <button
                                        type="button"
                                        class="tournament-info-decline"
                                        :disabled="busy"
                                        @click="declineParticipant(item)"
                                    >
                                        Decline
                                    </button>
                                </div>
                            </td>
                        </template>
                    </template>
                </ListPanelGeneric>

                <!-- JOINED PARTICIPANTS -->
                <ListPanelGeneric
                    title="Joined participants"
                    :items="joined"
                    :col-widths="['45%', '40%', '15%']"
                    :row-hover="false"
                >
                    <template #head>
                        <th>Name</th>
                        <th>Joined</th>
                        <th class="panel__action-cell"></th>
                    </template>
                    <template #row="{ item }">
                        <template v-if="item">
                            <td :class="{ 'tournament-info-me': isMe(item) }">
                                <span v-if="isMe(item)" class="tournament-info-me__badge">You</span>
                                <RouterLink v-if="item.userId" :to="{ name: 'userProfile', params: { userId: item.userId } }" class="user-link">
                                    {{ participantName(item) }}
                                </RouterLink>
                                <RouterLink
                                    v-else-if="item.teamId"
                                    :to="{ name: 'teamInfo', params: { teamId: item.teamId }, query: { tournamentId } }"
                                    class="user-link"
                                >
                                    {{ participantName(item) }}
                                </RouterLink>
                                <template v-else>{{ participantName(item) }}</template>
                            </td>
                            <td>{{ formatDate(item.joinedDate) }}</td>
                            <td class="panel__action-cell">
                                <button
                                    v-if="isTournamentManager && tournamentNotStarted"
                                    type="button"
                                    class="tournament-info-remove"
                                    :title="`Remove ${participantName(item)}`"
                                    :disabled="busy"
                                    @click="removeParticipant(item)"
                                >
                                    <img src="../assets/trash.svg" alt="Remove" />
                                </button>
                            </td>
                        </template>
                    </template>
                </ListPanelGeneric>
            </div>

            <!-- why the start button is disabled, always visible (not only as a tooltip) -->
            <p v-if="isTournamentManager && tournamentNotStarted && startBlockedReason" class="tournament-info-start-hint">
                Can't start yet: {{ startBlockedReason }}
            </p>

            <!-- START + EDIT + DELETE buttons, tournament manager only -->
            <div v-if="isTournamentManager && tournamentNotStarted" class="tournament-info-actions">
                <button
                    type="button"
                    class="tournament-info-actions__btn tournament-info-actions__btn--start"
                    :disabled="busy || !!startBlockedReason"
                    :title="startBlockedReason"
                    @click="startTournament"
                >
                    Start tournament
                </button>
                <button
                    type="button"
                    class="tournament-info-actions__btn tournament-info-actions__btn--edit"
                    :disabled="busy"
                    @click="router.push({ name: 'tournamentEdit', params: { tournamentId } })"
                >
                    Edit tournament
                </button>
                <button
                    type="button"
                    class="tournament-info-actions__btn tournament-info-actions__btn--delete"
                    :disabled="busy"
                    @click="deleteTournament"
                >
                    Delete tournament
                </button>
            </div>
        </main>
    </div>
</template>

<style scoped>
.tournament-info-page {
    min-height: 100vh;
    display: flex;
    flex-direction: column;
}

.tournament-info-main {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 32px;
    padding: 32px 100px;
}

.tournament-info-main--bracket {
    gap: 16px;
    padding: 16px 24px;
}

.tournament-info-panels {
    display: grid;
    grid-template-columns: 1fr 1fr;
    align-items: start;
    gap: 24px;
}

.tournament-info-top {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 24px;
}

.tournament-info-heading {
    display: flex;
    align-items: baseline;
    gap: 16px;
}

.tournament-info-title {
    margin: 0;
    font-size: 48px;
    color: var(--color-text);
}

.tournament-info-prize {
    display: block;
    margin-top: 8px;
    font-size: 24px;
    color: var(--color-text-muted);
}

.tournament-info-unapproved {
    padding: 2px 10px;
    border: 1px solid var(--color-future);
    border-radius: var(--radius);
    color: var(--color-future);
    font-size: 18px;
}

.tournament-info-approved {
    border-color: var(--color-green);
    color: var(--color-green);
}

.tournament-info-description {
    margin: 16px 0 0;
    max-width: 900px;
    font-size: 20px;
    color: var(--color-text);
    white-space: pre-line;
    overflow-wrap: anywhere;
}

.tournament-info-type {
    font-size: 28px;
    color: var(--color-text-muted);
}

.tournament-info-me {
    position: relative;
    color: var(--color-green);
}

.tournament-info-me__badge {
    position: absolute;
    left: 8px;
    top: 50%;
    transform: translateY(-50%);
    padding: 1px 8px;
    border: 1px solid var(--color-green);
    border-radius: var(--radius);
    font-size: 14px;
    vertical-align: middle;
}

.tournament-info-request-actions {
    display: flex;
    gap: 8px;
    justify-content: flex-end;
}

.tournament-info-accept,
.tournament-info-decline {
    border: none;
    border-radius: var(--radius);
    font-family: inherit;
    font-size: 14px;
    font-weight: 600;
    padding: 6px 10px;
    cursor: pointer;
    white-space: nowrap;
}

.tournament-info-accept {
    background: var(--color-green);
    color: var(--color-green-text);
}

.tournament-info-decline {
    background: var(--color-live);
    color: var(--color-primary-text);
}

.tournament-info-remove {
    border: none;
    background: transparent;
    padding: 4px;
    cursor: pointer;
    opacity: 0.8;
}

.tournament-info-remove:hover {
    opacity: 1;
}

.tournament-info-remove img {
    display: block;
    width: 24px;
    height: 24px;
}

.tournament-info-start-hint {
    margin: 0;
    text-align: center;
    font-size: 22px;
    font-weight: 600;
    color: var(--color-live);
}

.tournament-info-actions {
    display: flex;
    justify-content: center;
    gap: 16px;
}

.tournament-info-actions__btn {
    border: none;
    border-radius: var(--radius);
    padding: 10px 20px;
    color: var(--color-primary-text);
    font: inherit;
    font-weight: 600;
    cursor: pointer;
}

.tournament-info-actions__btn--start {
    background: var(--color-primary);
}

.tournament-info-actions__btn--join {
    background: var(--color-green);
    color: var(--color-green-text);
}

.tournament-info-actions__btn--edit {
    background: var(--color-surface);
    color: var(--color-text);
    border: 1px solid var(--color-border);
}

.tournament-info-actions__btn--delete {
    background: var(--color-live);
}

.tournament-info-accept:disabled,
.tournament-info-decline:disabled,
.tournament-info-remove:disabled,
.tournament-info-actions__btn:disabled {
    opacity: 0.4;
    cursor: not-allowed;
}

.user-link {
    color: inherit;
    text-decoration: none;
}

.user-link:hover {
    text-decoration: underline;
}
</style>
