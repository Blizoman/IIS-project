<!--
  Tournament bracket ("spider"): match boxes in columns by round, joined by lines,
  with scores, winners, LIVE badges and links to participants and match detail.
  -->

<script setup lang="ts">
    import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
    import PanelBox from './PanelBox.vue';
    import { tournamentApi } from '../sections/tournament/tournamentApi';
    import { participantApi } from '../sections/participant/participantApi';
    import type { EventState } from '../states/eventState';

    const props = defineProps<{
        // tournament whose matches are shown
        tournamentId: string
        // if the tournamet started (prevent match loading before start)
        started: boolean
    }>()

    // one participant of a match (one row in match)
    interface Slot {
        // name of the participant
        name: string | null
        // which team? set for teams only
        teamId: string | null
        // which player? set for solo players only
        userId: string | null
        // participant score in match
        score: number | null
        // if the participant was disqualified
        disqualified: boolean
    }

    // one box of the bracket (match)
    interface BracketMatch {
        // in which round is the match (X axis)
        round: number
        // match order in the round (Y axis)
        order: number
        // which match?
        matchId: string | null
        // state of the match
        state: EventState | null
        // participants of the match
        slots: Slot[]
        // position of the box in px (computed)
        x: number
        y: number
    }

    // fixed gaps (px), box size is computed from available space
    // horizontal gap between two round columns
    const GAP_X = 60
    // padding around the whole bracket
    const PAD = 16
    // room above the first box for round titles
    const TOP_PAD = 44
    // smallest box width (if less bracket scrolls sideways)
    const MIN_BOX_W = 160
    // smallest box height (if more page scrolls)
    const MIN_BOX_H = 52
    // biggest box height
    const MAX_BOX_H = 90

    // size of the area, kept up to date by ResizeObserver
    const area = ref<HTMLElement | null>(null)
    const areaW = ref(0)
    const areaH = ref(0)
    let observer: ResizeObserver | null = null

    // get area size
    onMounted(() => {
        observer = new ResizeObserver(([entry]) => {
            areaW.value = entry.contentRect.width
            areaH.value = entry.contentRect.height
        })
        if (area.value) observer.observe(area.value)
    })
    onBeforeUnmount(() => observer?.disconnect())

    // matches loaded from backend
    const realMatches = ref<BracketMatch[]>([])

    // load real matches + their participants
    async function loadMatches() {
        try {
            // load all matches and participants
            const [matches, all] = await Promise.all([
                tournamentApi.matches(props.tournamentId),
                participantApi.getAll(props.tournamentId),
            ])
            // filter disqualified participants
            const disqualifiedIds = new Set(all.filter((p) => p.disqualified).map((p) => p.id))
            // load the matches in `realMatches` (bracket matches)
            realMatches.value = matches.map((m) => ({
                round: m.round,
                order: m.orderInRound,
                matchId: m.id,
                state: m.state,
                slots: [0, 1].map((j) => ({
                    name: m.participants[j]?.displayName ?? null,
                    teamId: m.participants[j]?.teamId ?? null,
                    userId: m.participants[j]?.userId ?? null,
                    score: m.participants[j]?.score ?? null,
                    disqualified: disqualifiedIds.has(m.participants[j]?.participantId ?? ''),
                })),
                x: 0,
                y: 0,
            }))
        } catch (e) {
            console.error('Failed to load bracket :(', e)
        }
    }

    // matches grouped (and ordered) to columns by round
    const columns = computed(() => {
        const source = realMatches.value
        const cols: BracketMatch[][] = []
        for (const m of source) (cols[m.round - 1] ??= []).push(m)
        return cols.filter(Boolean).map((col) => col.sort((a, b) => a.order - b.order))
    })

    // match box width
    const matchBoxW = computed(() => {
        const n = columns.value.length || 1
        return Math.max(MIN_BOX_W, Math.floor((areaW.value - 2 * PAD - (n - 1) * GAP_X) / n))
    })

    // empty space between two boxes in one column 
    const UNIT_GAP = 0.25
    // vertical layout, first pass is in virtual uints and then it is converted to px
    const layout = computed(() => {
        const cols = columns.value
        // y of the lowest box
        let maxY = 0
        cols.forEach((col, r) => {
            // y of the previous box in this column
            let lastY = -1 - UNIT_GAP
            for (const m of col) {
                // column r is r columns to the right of the first one
                m.x = PAD + r * (matchBoxW.value + GAP_X)
                // center between matches of previous round that feed into this one
                const kids = r === 0 ? [] : cols[r - 1].filter((k) => Math.ceil(k.order / 2) === m.order)
                // first round has no kids -> goes right under the previous box
                const wanted = kids.length
                    ? kids.reduce((sum, k) => sum + k.y, 0) / kids.length
                    : lastY + 1 + UNIT_GAP
                // never overlap with previous box in the column
                m.y = Math.max(wanted, lastY + 1 + UNIT_GAP)
                lastY = m.y
                maxY = Math.max(maxY, m.y)
            }
        })

        // second pass, units -> px
        // space for boxes (without top and bottom padding)
        const avail = areaH.value - PAD - TOP_PAD
        // box height
        const boxH = Math.floor(Math.min(MAX_BOX_H, Math.max(MIN_BOX_H, avail / (maxY + 1))))
        // px per unit
        const scale = maxY > 0 ? Math.max((avail - boxH) / maxY, boxH) : 0
        // units -> px
        for (const col of cols) for (const m of col) m.y *= scale
        return { cols, boxH, maxY }
    })

    // height the bracket needs to show all boxes
    const neededH = computed(() => PAD + TOP_PAD + (layout.value.maxY + 1) * MIN_BOX_H)

    // positioned columns of matches, one per round
    const rounds = computed(() => layout.value.cols)
    const matchBoxH = computed(() => layout.value.boxH)

    // connecting lines, from each match to the match in the next round its winner plays in
    const lines = computed(() => {
        const result: string[] = []
        rounds.value.forEach((col, r) => {
            if (r === 0) return
            for (const parent of col) {
                const kids = rounds.value[r - 1].filter((k) => Math.ceil(k.order / 2) === parent.order)
                for (const k of kids) {
                    const x1 = k.x + matchBoxW.value
                    const y1 = k.y + TOP_PAD + matchBoxH.value / 2
                    const x2 = parent.x
                    const y2 = parent.y + TOP_PAD + matchBoxH.value / 2
                    const xm = x1 + GAP_X / 2
                    result.push(`M ${x1} ${y1} H ${xm} V ${y2} H ${x2}`)
                }
            }
        })
        return result
    })

    // canvas drawing size
    const canvasW = computed(() =>
        Math.max(areaW.value, 2 * PAD + rounds.value.length * matchBoxW.value + (rounds.value.length - 1) * GAP_X))
    const canvasH = computed(() => {
        const bottoms = rounds.value.flat().map((m) => m.y + matchBoxH.value)
        return Math.max(areaH.value, PAD + TOP_PAD + Math.max(0, ...bottoms))
    })

    // winner of a finished match?
    function slotResult(m: BracketMatch, j: number): 'win' | 'lose' | null {
        if (m.state !== 'FINISHED') return null
        const mine = m.slots[j].score
        const other = m.slots[1 - j].score
        if (mine === null || other === null || mine === other) return null
        return mine > other ? 'win' : 'lose'
    }

    // tournament winner?
    function isChampion(m: BracketMatch, j: number) {
        const last = rounds.value[rounds.value.length - 1]
        return m === last?.[0] && slotResult(m, j) === 'win'
    }

    // column title (Round N, Semifinal, Final)
    function roundTitle(index: number) {
        if (index === rounds.value.length - 1) return 'Final'
        if (index === rounds.value.length - 2 && rounds.value.length > 2) return 'Semifinal'
        return `Round ${index + 1}`
    }

    // load the bracket when the tournament starts (or the tournament changes)
    watch(() => [props.tournamentId, props.started], () => {
        if (props.started) loadMatches()
    }, { immediate: true })
</script>

<template>
    <PanelBox title="Bracket" class="spider">
        <div ref="area" class="spider__area" :style="{ minHeight: neededH + 'px' }">
            <div v-if="rounds.length" class="spider__canvas" :style="{ width: canvasW + 'px', height: canvasH + 'px' }">
                <!-- LINES BETWEEN MATCHES-->
                <svg class="spider__lines" :width="canvasW" :height="canvasH">
                    <path v-for="(d, i) in lines" :key="i" :d="d" />
                </svg>

                <!-- ROUND TITLES -->
                <span
                    v-for="(_, i) in rounds"
                    :key="`title-${i}`"
                    class="spider__round-title"
                    :style="{ left: PAD + i * (matchBoxW + GAP_X) + 'px', width: matchBoxW + 'px' }"
                >
                    {{ roundTitle(i) }}
                </span>

                <!-- "LIVE" BADGES for matches -->
                <span
                    v-for="m in rounds.flat().filter((x) => x.state === 'ONGOING')"
                    :key="`live-${m.round}-${m.order}`"
                    class="spider__live"
                    :style="{ left: m.x + 10 + 'px', top: m.y + TOP_PAD + 'px' }"
                >
                    LIVE
                </span>

                <!-- MATCH BOXES -->
                <div
                    v-for="m in rounds.flat()"
                    :key="`${m.round}-${m.order}`"
                    class="spider__box"
                    :class="{ 'spider__box--live': m.state === 'ONGOING' }"
                    :style="{
                        left: m.x + 'px',
                        top: m.y + TOP_PAD + 'px',
                        width: matchBoxW + 'px',
                        height: matchBoxH + 'px',
                    }"
                >
                    <!-- PARTICIPANTS IN MATCH -->
                    <div v-for="(s, j) in m.slots" :key="j" class="spider__slot"
                        :class="{
                            'spider__slot--empty': !s.name,
                            'spider__slot--win': slotResult(m, j) === 'win',
                            'spider__slot--lose': slotResult(m, j) === 'lose',
                            'spider__slot--champion': isChampion(m, j),
                            'spider__slot--dq': s.disqualified,
                        }"
                    >
                        <RouterLink
                            v-if="s.teamId"
                            class="spider__link"
                            :to="{ name: 'teamInfo', params: { teamId: s.teamId }, query: { tournamentId } }"
                        >
                            {{ s.name }}
                        </RouterLink>
                        <RouterLink
                            v-else-if="s.userId"
                            class="spider__link"
                            :to="{ name: 'userProfile', params: { userId: s.userId } }"
                        >
                            {{ s.name }}
                        </RouterLink>
                        <span v-else class="spider__name">{{ s.name ?? 'TBD' }}</span>
                        <span v-if="s.score !== null" class="spider__score">{{ s.score }}</span>
                    </div>
                    <!-- link to match detail -->
                    <RouterLink
                        v-if="m.matchId"
                        class="spider__detail"
                        title="Match detail"
                        :to="{ name: 'matchInfo', params: { matchId: m.matchId } }"
                    >
                        <svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                            <circle cx="12" cy="12" r="10" />
                            <path d="M12 11v6" />
                            <circle cx="12" cy="7.5" r="0.5" fill="currentColor" />
                        </svg>
                    </RouterLink>
                </div>
            </div>
            <p v-else class="spider__empty">Bracket will appear when at least 2 participants have joined.</p>
        </div>
    </PanelBox>
</template>

<style scoped>
.spider {
    --spider-box-bg: var(--color-nav-bg);
    --spider-box-border: #000;
    --spider-box-text: var(--color-text);
    --spider-line: #000;
    --spider-line-width: 3px;
    --spider-live: var(--color-live);
    --spider-detail-width: 30%;
}

.spider {
    display: flex;
    flex-direction: column;
    flex: 1;
}

.spider__area {
    flex: 1;
    position: relative;
    overflow-x: auto;
    overflow-y: hidden;
}

.spider__canvas {
    position: absolute;
    top: 0;
    left: 0;
}

.spider__lines {
    position: absolute;
    inset: 0;
}

.spider__lines path {
    fill: none;
    stroke: var(--spider-line);
    stroke-width: var(--spider-line-width);
}

.spider__round-title {
    position: absolute;
    top: 8px;
    text-align: center;
    font-size: 20px;
    font-weight: 600;
    color: var(--color-text-muted);
}

.spider__box {
    position: absolute;
    display: flex;
    flex-direction: column;
    background: var(--spider-box-bg);
    border: 2px solid var(--spider-box-border);
    border-radius: 6px;
    color: var(--spider-box-text);
    overflow: hidden;
}

.spider__box--live {
    border-color: var(--spider-live);
}

.spider__live {
    position: absolute;
    z-index: 1;
    transform: translateY(-50%);
    padding: 1px 8px;
    border-radius: 999px;
    background: var(--spider-live);
    color: #fff;
    font-size: 12px;
    font-weight: 700;
    letter-spacing: 0.08em;
}

.spider__slot {
    flex: 1;
    display: flex;
    align-items: center;
    padding: 0 calc(var(--spider-detail-width) + 8px) 0 10px;
    font-weight: 600;
    white-space: nowrap;
    overflow: hidden;
}

.spider__slot +  .spider__slot {
    border-top: 1px solid var(--spider-box-border);
}

.spider__slot--empty {
    color: var(--color-text-muted);
    font-weight: 400;
    font-style: italic;
}

.spider__name,
.spider__link {
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
}

.spider__score {
    margin-left: auto;
    padding-left: 8px;
}

.spider__slot--win {
    background: var(--color-green);
    color: var(--color-green-text);
    font-weight: 800;
}

.spider__slot--champion {
    background: gold;
    color: #282a36;
}

.spider__trophy {
    padding-left: 6px;
}

.spider__slot--dq .spider__name,
.spider__slot--dq .spider__link {
    color: var(--spider-live);
    text-decoration: line-through;
}

.spider__slot--lose {
    opacity: 0.55;
}

.spider__link {
    color: inherit;
    overflow: hidden;
    text-overflow: ellipsis;
}

.spider__link:hover {
    color: var(--color-primary);
    text-decoration: underline;
}

.spider__detail {
    position: absolute;
    top: 0;
    right: 0;
    bottom: 0;
    width: var(--spider-detail-width);
    display: flex;
    align-items: center;
    justify-content: center;
    border-left: 1px solid var(--spider-box-border);
    background: var(--color-primary);
    color: var(--color-primary-text);
    text-decoration: none;
}

.spider__detail:hover {
    filter: brightness(1.15);
}

.spider__empty {
    padding: 16px;
    color: var(--color-text-muted);
}
</style>
