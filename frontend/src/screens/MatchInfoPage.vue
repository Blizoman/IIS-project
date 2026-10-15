<script setup lang="ts">
    import { computed, ref, watch } from 'vue';
    import NavBar from '../components/NavBar.vue';
    import ListPanelGeneric from '../components/ListPanelGeneric.vue';
    import type { NavTab } from '../data/nav';
    import { formatDate, formatTime } from '../data/filters';
    import { matchApi } from '../sections/match/matchApi';
    import type { MatchParticipantResponse, MatchResponse } from '../sections/match/bodyClasses';
    import { pointApi } from '../sections/point/pointApi';
    import type { PointResponse } from '../sections/point/bodyClasses';
    import { tournamentApi } from '../sections/tournament/tournamentApi';
    import { participantApi } from '../sections/participant/participantApi';
    import type { TournamentResponse } from '../sections/tournament/bodyClasses';
    import { scoreFor } from '../data/matches';
    import { teamLogoSrc } from '../helpers/teamIcons';
    import AddPointForm from '../sections/point/AddPointForm.vue';
    import EditMatchSchedule from '../sections/match/EditMatchSchedule.vue';
    import DisqualifyParticipant from '../sections/participant/DisqualifyParticipant.vue';
    import PillButton from '../components/PillButton.vue';
    import PanelBox from '../components/PanelBox.vue';
    import { currentUser } from '../data/session';
    import type { EventState } from '../states/eventState';

    // text of the state badge in the scoreboard header
    const STATE_LABELS: Record<EventState, string> = {
        NOT_STARTED: 'UPCOMING',
        ONGOING: 'LIVE',
        FINISHED: 'FINISHED',
    }

    // define prop to which match to show
    const props = defineProps<{
        matchId: string
    }>()

    // mark matches as active tab on navbar
    const activeTab: NavTab = "matches"

    // helper variables
    const match = ref<MatchResponse | null>(null)
    const tournament = ref<TournamentResponse | null>(null)
    const participants = ref<MatchParticipantResponse[]>([])
    const points = ref<PointResponse[]>([])
    const error = ref<string | null>(null)
    const disqualifiedIds = ref<Set<string>>(new Set())

    function isDisqualified(side: MatchParticipantResponse | null) {
        return !!side && disqualifiedIds.value.has(side.participantId)
    }

    // is the logged user the tournament manager (its creator) while the match is ongoing
    const tournametManager = computed(() =>
        !!currentUser.value
        && tournament.value?.creatorId === currentUser.value.id
        && match.value?.state === 'ONGOING'
    )

    // can the logged user (tournament creator) start this match - tournament started, match not yet
    const canStart = computed(() =>
        !!currentUser.value
        && tournament.value?.creatorId === currentUser.value.id
        && tournament.value?.state === 'ONGOING'
        && match.value?.state === 'NOT_STARTED'
    )

    // can the tournament creator still change dates of the match - only before it starts
    const canEditSchedule = computed(() =>
        !!currentUser.value
        && tournament.value?.creatorId === currentUser.value.id
        && match.value?.state === 'NOT_STARTED'
    )

    // backend needs exactly 2 participants to start the match
    const hasBothSides = computed(() => participants.value.length === 2)

    // is start request in progress, blocks double clicks
    const starting = ref(false)

    // callback for start match button
    async function startMatch() {
        starting.value = true
        try {
            // start match
            await matchApi.start(props.matchId)
            // load the new state of match
            await loadMatch(props.matchId)

        } catch (e) {
            console.error('Failed to start match :(', e)
            alert('ERROR: Failed to start match!')

        } finally {
            starting.value = false
        }
    }

    // callback function which adds point into points list
    function onPointAdded(point: PointResponse) {
        points.value = [...points.value, point]
    }

    // date and time for the header of the scoreboard, '-' when not set
    function dateText(value: string | null) {
        return value ? `${formatDate(value)} ${formatTime(value)}` : '-'
    }

    // is some point being deleted? (prevent double clicks)
    const deletingPoint = ref(false)

    // callback for trash icon in score history
    async function deletePoint(pointId: string) {
        if (!confirm('Really delete this point?')) return
        deletingPoint.value = true
        try {
            await pointApi.delete(pointId)
            points.value = points.value.filter((p) => p.id !== pointId)
        } catch (e) {
            console.error('failed to delete point', e)
            alert('Failed to delete point')
        } finally {
            deletingPoint.value = false
        }
    }

    // score history has an extra column with trash icons for the tournament manager
    const historyColWidths = computed(() =>
        tournametManager.value ? ['22%', '27%', '41%', '10%'] : ['25%', '30%', '45%']
    )

    // participant info about either side 
    const left = computed(() => participants.value[0] ?? null)
    const right = computed(() => participants.value[1] ?? null)

    // points of either side
    const leftScore = computed(() => scoreFor(points.value, left.value?.participantId))
    const rightScore = computed(() => scoreFor(points.value, right.value?.participantId))

    // compute score history (0:1, 1:1, 2:1, ...) (newest first)
    const scoreHistory = computed(() => {
        let leftSum = 0
        let rightSum = 0
        return [...points.value]
            .sort((a, b) => a.dateTime.localeCompare(b.dateTime))
            .map((p) => {
                if (p.participantId === left.value?.participantId) leftSum += p.value
                else rightSum += p.value
                return { ...p, score: `${leftSum}:${rightSum}` }
            })
            .reverse() // newest first
    })

    // load match, its sides, points and tournament
    async function loadMatch(matchId: string) {
        error.value = null
        try {
            // get match info
            [match.value, participants.value, points.value] = await Promise.all([
                matchApi.getById(matchId),
                matchApi.participants(matchId),
                pointApi.allPoints(matchId),
            ])
            // get tournament (in which the match is)
            tournament.value = await tournamentApi.getById(match.value.tournamentId)
            // who is disqualified
            const all = await participantApi.getAll(match.value.tournamentId)
            disqualifiedIds.value = new Set(all.filter((p) => p.disqualified).map((p) => p.id))
        } catch (e) {
            console.error('failed to load match', e)
            error.value = 'Failed to load match'
        }
    }

    // backend can't pick a winner from a tie, so finishing is blocked until someone leads
    const isTied = computed(() => leftScore.value === rightScore.value)

    // is finish request in progress, blocks double clicks
    const finishing = ref(false)

    // callback for finish match button, ends the match by current score
    async function finishMatch() {
        if (!confirm('Really finish the match? This can\'t be undone.')) return
        finishing.value = true
        try {
            // finish match
            await matchApi.end(props.matchId)
            // load the new state of match
            await loadMatch(props.matchId)
        } catch (e) {
            console.error('failed to finish match', e)
            alert('Failed to finish match')
        } finally {
            finishing.value = false
        }
    }

    // disqualification ends the match -> load the new state of match
    function onDisqualified() {
        loadMatch(props.matchId)
    }

    // watch matchID so when it changes the screen shows new data
    watch(() => props.matchId, loadMatch, { immediate: true })
</script>

<template>
    <div class="match-info-page">
        <!-- NAVBAR -->
        <NavBar :active="activeTab"></NavBar>

        <!-- SITE BODY -->
        <p v-if="error">{{ error }}</p>
        <main v-else class="match-info-main">
            <div class="match-info-left">
                <!-- SCOREBOARD -->
                <PanelBox :title="tournament?.title">
                    <template #header-extra>
                        <!-- state of the match: upcoming / live / finished -->
                        <span v-if="match" class="match-info-state" :class="`match-info-state--${match.state}`">
                            {{ STATE_LABELS[match.state] }}
                        </span>
                        <span v-if="match" class="match-info-board__round">Round {{ match.round }}</span>
                    </template>

                    <!-- start and end of the match, planned until the match starts -->
                    <div v-if="match" class="match-info-dates">
                        <span>{{ match.state === 'NOT_STARTED' ? 'Planned start' : 'Start' }}: {{ dateText(match.startDate) }}</span>
                        <span>{{ match.state === 'NOT_STARTED' ? 'Planned end' : 'End' }}: {{ dateText(match.endDate) }}</span>
                    </div>

                    <div class="match-info-board__body">
                        <div class="match-info-side" :class="{ 'match-info-side--dq': isDisqualified(left) }">
                            <img
                                v-if="left"
                                :src="teamLogoSrc(left.logo, left.participantId)"
                                :alt="left.displayName"
                                class="match-info-side__logo"
                            />
                            <!-- participant not known yet -->
                            <div v-else class="match-info-side__logo match-info-side__logo--unknown">?</div>
                            <RouterLink
                                v-if="left?.userId"
                                :to="{ name: 'userProfile', params: { userId: left.userId } }"
                                class="match-info-side__name user-link"
                            >{{ left.displayName }}</RouterLink>
                            <RouterLink
                                v-else-if="left?.teamId"
                                :to="{ name: 'teamInfo', params: { teamId: left.teamId }, query: { tournamentId: match?.tournamentId } }"
                                class="match-info-side__name user-link"
                            >{{ left.displayName }}</RouterLink>
                            <span v-else class="match-info-side__name">{{ left?.displayName ?? 'TBD' }}</span>
                            <span v-if="isDisqualified(left)" class="match-info-side__dq">DISQUALIFIED</span>
                        </div>

                        <div class="match-info-score">{{ leftScore }} : {{ rightScore }}</div>

                        <div class="match-info-side" :class="{ 'match-info-side--dq': isDisqualified(right) }">
                            <img
                                v-if="right"
                                :src="teamLogoSrc(right.logo, right.participantId)"
                                :alt="right.displayName"
                                class="match-info-side__logo"
                            />
                            <!-- participant not known yet -->
                            <div v-else class="match-info-side__logo match-info-side__logo--unknown">?</div>
                            <RouterLink
                                v-if="right?.userId"
                                :to="{ name: 'userProfile', params: { userId: right.userId } }"
                                class="match-info-side__name user-link"
                            >{{ right.displayName }}</RouterLink>
                            <RouterLink
                                v-else-if="right?.teamId"
                                :to="{ name: 'teamInfo', params: { teamId: right.teamId }, query: { tournamentId: match?.tournamentId } }"
                                class="match-info-side__name user-link"
                            >{{ right.displayName }}</RouterLink>
                            <span v-else class="match-info-side__name">{{ right?.displayName ?? 'TBD' }}</span>
                            <span v-if="isDisqualified(right)" class="match-info-side__dq">DISQUALIFIED</span>
                        </div>
                    </div>
                </PanelBox>

                <!-- why the start button is disabled, always visible (not only as a tooltip) -->
                <p v-if="canStart && !hasBothSides" class="match-info-hint">
                    Can't start yet: match needs both participants
                </p>

                <!-- START MATCH, tournament manager only, once the tournament is started -->
                <PillButton
                    v-if="canStart"
                    label="Start match"
                    active
                    class="match-info-finish"
                    :disabled="!hasBothSides || starting"
                    :title="hasBothSides ? '' : 'Match needs both participants'"
                    @click="startMatch"
                />

                <!-- EDIT START/END DATE, tournament manager only, before the match starts -->
                <EditMatchSchedule
                    v-if="canEditSchedule && match"
                    :match-id="matchId"
                    :start-date="match.startDate"
                    :end-date="match.endDate"
                    @saved="loadMatch(matchId)"
                />

                <!-- ADD POINT FORM, tournament manager only -->
                <AddPointForm
                    v-if="tournametManager && tournament"
                    :match-id="matchId"
                    :tournament-id="tournament.id"
                    :participants="participants"
                    @added="onPointAdded"
                />
                
                <!-- why the finish button is disabled -->
                <p v-if="tournametManager && isTied" class="match-info-hint">
                    Can't finish yet: match can't end in a tie
                </p>

                <!-- FINISH MATCH, tournament manager only -->
                <PillButton
                v-if="tournametManager"
                label="Finish match"
                active
                class="match-info-finish"
                :disabled="isTied || finishing"
                :title="isTied ? 'Match can\'t end in a tie' : ''"
                @click="finishMatch"
                />
                
                <!-- DISQUALIFY PARTICIPANT, tournament manager only -->
                <DisqualifyParticipant
                    v-if="tournametManager"
                    :participants="participants"
                    @disqualified="onDisqualified"
                />
            </div>

            <!-- SCORE HISTORY -->
            <ListPanelGeneric title="Score history" :items="scoreHistory" :col-widths="historyColWidths" :row-hover="false">
                <template #head>
                    <th>Score</th>
                    <th>Scored by</th>
                    <th>When</th>
                    <th v-if="tournametManager" class="panel__action-cell"></th>
                </template>
                <template #row="{ item }">
                    <template v-if="item">
                        <td class="match-info-history__score">{{ item.score }}</td>
                        <td>
                            <RouterLink :to="{ name: 'userProfile', params: { userId: item.scoredByUserId } }" class="user-link">
                                {{ item.scoredByNickname }}
                            </RouterLink>
                        </td>
                        <td>{{ formatDate(item.dateTime) }} {{ formatTime(item.dateTime) }}</td>
                        <td v-if="tournametManager" class="panel__action-cell">
                            <button
                                type="button"
                                class="match-info-history__delete"
                                title="Delete point"
                                :disabled="deletingPoint"
                                @click="deletePoint(item.id)"
                            >
                                <img src="../assets/trash.svg" alt="Delete point" />
                            </button>
                        </td>
                    </template>
                </template>
            </ListPanelGeneric>
        </main>
    </div>
</template>

<style scoped>
.match-info-page {
    min-height: 100vh;
    display: flex;
    flex-direction: column;
}

.match-info-history__delete {
    border: none;
    background: transparent;
    padding: 4px;
    cursor: pointer;
    opacity: 0.8;
}

.match-info-history__delete:hover {
    opacity: 1;
}

.match-info-history__delete:disabled {
    opacity: 0.4;
    cursor: not-allowed;
}

.match-info-history__delete img {
    display: block;
    width: 24px;
    height: 24px;
}

.match-info-main {
    flex: 1;
    display: grid;
    grid-template-columns: 65% 35%;
    align-items: start;
    gap: 24px;
    padding: 32px 100px;
}

.match-info-left {
    display: flex;
    flex-direction: column;
    gap: 24px;
}

.match-info-hint {
    margin: 0;
    font-size: 16px;
    font-weight: 600;
    color: var(--color-live);
}

.match-info-finish {
    align-self: flex-start;
}

.match-info-state {
    margin-left: auto;
    padding: 2px 12px;
    border-radius: 999px;
    color: var(--color-primary-text);
    font-weight: 700;
    letter-spacing: 0.08em;
}

.match-info-state--ONGOING {
    background: var(--color-live);
    color: #fff;
}

.match-info-state--NOT_STARTED {
    background: var(--color-future);
}

.match-info-state--FINISHED {
    background: var(--color-green);
    color: var(--color-green-text);
}

/* state badge already pushes itself and the round to the right */
.match-info-state + .match-info-board__round {
    margin-left: 16px;
}

.match-info-board__round {
    margin-left: auto;
    color: var(--color-text-muted);
    font-weight: 600;
}

.match-info-dates {
    display: flex;
    justify-content: space-between;
    gap: 24px;
    padding: 16px 24px 0 24px;
    color: var(--color-text-muted);
    font-size: 20px;
    font-weight: 600;
}

.match-info-board__body {
    display: grid;
    grid-template-columns: 1fr auto 1fr;
    align-items: center;
    gap: 24px;
    padding: 32px 24px 48px 24px;
}

.match-info-side {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 16px;
}

.match-info-side__logo {
    width: 100%;
    max-width: 200px;
    aspect-ratio: 1;
    object-fit: contain;
}

.match-info-side__logo--unknown {
    display: flex;
    align-items: center;
    justify-content: center;
    border: 3px dashed var(--color-border);
    border-radius: 50%;
    color: var(--color-text-muted);
    font-size: 72px;
    font-weight: 700;
}

.match-info-side__name {
    font-size: 28px;
    color: var(--color-text);
}

.match-info-side--dq .match-info-side__name {
    color: var(--color-live);
    text-decoration: line-through;
}

.match-info-side__dq {
    padding: 2px 12px;
    border: 1px solid var(--color-live);
    border-radius: 999px;
    color: var(--color-live);
    font-weight: 700;
    letter-spacing: 0.08em;
}

.match-info-score {
    font-size: 72px;
    font-weight: 700;
    color: var(--color-text);
    white-space: nowrap;
}

.user-link {
    color: inherit;
    text-decoration: none;
}

.user-link:hover {
    text-decoration: underline;
}

.match-info-history__score {
    font-weight: 700;
}
</style>
