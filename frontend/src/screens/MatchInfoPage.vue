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
    import type { TournamentResponse } from '../sections/tournament/bodyClasses';
    import { scoreFor } from '../data/matches';
    import { teamLogoSrc } from '../helpers/teamIcons';
    import AddPointForm from '../sections/point/AddPointForm.vue';
    import DisqualifyParticipant from '../sections/participant/DisqualifyParticipant.vue';
    import PillButton from '../components/PillButton.vue';
    import { currentUser } from '../data/session';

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

    // is the logged user the tournament manager (its creator) while the match is ongoing
    const tournametManager = computed(() =>
        !!currentUser.value
        && tournament.value?.creatorId === currentUser.value.id
        && match.value?.state === 'ONGOING'
    )

    // callback function which adds point into points list
    function onPointAdded(point: PointResponse) {
        points.value = [...points.value, point]
    }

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
                <section class="match-info-board">
                    <div class="match-info-board__header">
                        <span class="match-info-board__header-accent" />
                        <h2 class="match-info-board__title">{{ tournament?.title }}</h2>
                        <span v-if="match" class="match-info-board__round">Round {{ match.round }}</span>
                    </div>

                    <div class="match-info-board__body">
                        <div class="match-info-side">
                            <img :src="teamLogoSrc(left.logo, left?.participantId ?? '')" :alt="left?.displayName ?? 'TBD'" class="match-info-side__logo" />
                            <span class="match-info-side__name">{{ left?.displayName ?? 'TBD' }}</span>
                        </div>

                        <div class="match-info-score">{{ leftScore }} : {{ rightScore }}</div>

                        <div class="match-info-side">
                            <img :src="teamLogoSrc(right.logo, right?.participantId ?? '')" :alt="right?.displayName ?? 'TBD'" class="match-info-side__logo" />
                            <span class="match-info-side__name">{{ right?.displayName ?? 'TBD' }}</span>
                        </div>
                    </div>
                </section>

                <!-- ADD POINT FORM, tournament manager only -->
                <AddPointForm
                    v-if="tournametManager && tournament"
                    :match-id="matchId"
                    :tournament-id="tournament.id"
                    :participants="participants"
                    @added="onPointAdded"
                />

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
            <ListPanelGeneric title="Score history" :items="scoreHistory" :col-widths="['25%', '30%', '45%']">
                <template #head>
                    <th>Score</th>
                    <th>Scored by</th>
                    <th>When</th>
                </template>
                <template #row="{ item }">
                    <template v-if="item">
                        <td class="match-info-history__score">{{ item.score }}</td>
                        <td>{{ item.scoredByNickname }}</td>
                        <td>{{ formatDate(item.dateTime) }} {{ formatTime(item.dateTime) }}</td>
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

.match-info-finish {
    align-self: flex-start;
}

.match-info-board {
    background: var(--color-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius);
    overflow: hidden;
}

.match-info-board__header {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 14px 16px;
    background: var(--color-nav-bg);
}

.match-info-board__header-accent {
    width: 4px;
    height: 16px;
    border-radius: 2px;
    background: var(--color-primary);
}

.match-info-board__title {
    margin: 0;
    font-size: 20px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    color: var(--color-text);
}

.match-info-board__round {
    margin-left: auto;
    color: var(--color-text-muted);
    font-weight: 600;
}

.match-info-board__body {
    display: grid;
    grid-template-columns: 1fr auto 1fr;
    align-items: center;
    gap: 24px;
    padding: 48px 24px;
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

.match-info-side__name {
    font-size: 28px;
    color: var(--color-text);
}

.match-info-score {
    font-size: 72px;
    font-weight: 700;
    color: var(--color-text);
    white-space: nowrap;
}

.match-info-history__score {
    font-weight: 700;
}
</style>
