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
    import avatarHead from '../assets/02_avatar_head.png';
    import AddPointForm from '../sections/point/AddPointForm.vue';
    import DisqualifyParticipant from '../sections/participant/DisqualifyParticipant.vue';

    // define prop to which match to show
    // userId is the user looking at the page, the tournament manager can add points
    const props = defineProps<{
        matchId: string
        userId?: string
    }>()

    // mark matches as active tab on navbar
    const activeTab: NavTab = "matches"

    const match = ref<MatchResponse | null>(null)
    const tournament = ref<TournamentResponse | null>(null)
    const participants = ref<MatchParticipantResponse[]>([])
    const points = ref<PointResponse[]>([])
    const error = ref<string | null>(null)

    // points can be added only by the tournament manager while the match is running
    const canAddPoints = computed(() =>
        !!props.userId
        && tournament.value?.creatorId === props.userId
        && match.value?.state === 'ONGOING'
    )

    function onPointAdded(point: PointResponse) {
        points.value = [...points.value, point]
    }

    // left and right side of the match
    const left = computed(() => participants.value[0] ?? null)
    const right = computed(() => participants.value[1] ?? null)

    // sum of point values of one side
    function totalOf(side: MatchParticipantResponse | null): number {
        if (!side) return 0
        return points.value
            .filter((p) => p.participantId === side.participantId)
            .reduce((sum, p) => sum + p.value, 0)
    }
    const leftScore = computed(() => totalOf(left.value))
    const rightScore = computed(() => totalOf(right.value))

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
            // sums are counted from the oldest point, then flipped so the newest is on top
            .reverse()
    })

    // backend sends raw base64 without the data: prefix, no logo -> avatar head
    function getLogo(participant: MatchParticipantResponse | null): string {
        return participant?.logo ? `data:image/png;base64,${participant.logo}` : avatarHead
    }

    // load match, its sides, points and tournament
    async function loadMatch(matchId: string) {
        error.value = null
        try {
            [match.value, participants.value, points.value] = await Promise.all([
                matchApi.getById(matchId),
                matchApi.participants(matchId),
                pointApi.allPoints(matchId),
            ])
            tournament.value = await tournamentApi.getById(match.value.tournamentId)
        } catch (e) {
            console.error('failed to load match', e)
            error.value = 'Failed to load match'
        }
    }

    // disqualification ends the match on backend, so load the new state
    function onDisqualified() {
        loadMatch(props.matchId)
    }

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
                            <img :src="getLogo(left)" :alt="left?.displayName ?? 'TBD'" class="match-info-side__logo" />
                            <span class="match-info-side__name">{{ left?.displayName ?? 'TBD' }}</span>
                        </div>

                        <div class="match-info-score">{{ leftScore }} : {{ rightScore }}</div>

                        <div class="match-info-side">
                            <img :src="getLogo(right)" :alt="right?.displayName ?? 'TBD'" class="match-info-side__logo" />
                            <span class="match-info-side__name">{{ right?.displayName ?? 'TBD' }}</span>
                        </div>
                    </div>
                </section>

                <!-- ADD POINT, tournament manager only -->
                <AddPointForm
                    v-if="canAddPoints && tournament"
                    :match-id="matchId"
                    :tournament-id="tournament.id"
                    :participants="participants"
                    @added="onPointAdded"
                />

                <!-- DISQUALIFY, tournament manager only -->
                <DisqualifyParticipant
                    v-if="canAddPoints"
                    :participants="participants"
                    @disqualified="onDisqualified"
                />
            </div>

            <!-- SCORE HISTORY -->
            <ListPanelGeneric title="Score history" :items="scoreHistory">
                <template #head>
                    <th>Score</th>
                    <th>Scored by</th>
                    <th>When</th>
                </template>
                <template #row="{ item }">
                    <td class="match-info-history__score">{{ item.score }}</td>
                    <td>{{ item.scoredByNickname }}</td>
                    <td>{{ formatDate(item.dateTime) }} {{ formatTime(item.dateTime) }}</td>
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
    grid-template-columns: 2fr 1fr;
    align-items: start;
    gap: 24px;
    padding: 32px 100px;
}

/* scoreboard with the add point form under it */
.match-info-left {
    display: flex;
    flex-direction: column;
    gap: 24px;
}

/* scoreboard looks like the ListPanel panels */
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

@media (max-width: 900px) {
    .match-info-main {
        grid-template-columns: 1fr;
        padding: 24px;
    }
}
</style>
