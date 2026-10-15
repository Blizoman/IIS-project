<script setup lang="ts">
    import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
    import PanelBox from './PanelBox.vue';
    import { tournamentApi } from '../sections/tournament/tournamentApi';
    import { participantApi } from '../sections/participant/participantApi';
    import type { EventState } from '../states/eventState';

    // Tournament bracket. Fills the whole space given by parent (parent decides the size),
    // box size is computed from that space. Look can be changed in <style> (CSS variables on top).
    const props = defineProps<{
        tournamentId: string
        // started tournament has real matches in backend
        started: boolean
    }>()

    // one side of a match
    interface Slot {
        name: string | null
        // set for teams only, makes the name clickable
        teamId: string | null
        // set for solo players only, makes the name clickable
        userId: string | null
        // null when no participant or match not real
        score: number | null
        disqualified: boolean
    }

    // one box of the bracket
    interface BracketMatch {
        round: number
        order: number
        matchId: string | null
        state: EventState | null
        slots: Slot[]
        // position of the box (px, computed)
        x: number
        y: number
    }

    // fixed gaps (px), box size is computed from available space
    const GAP_X = 60
    const PAD = 16
    const TOP_PAD = 44 // room for round titles
    const MIN_BOX_W = 160
    const MIN_BOX_H = 52
    const MAX_BOX_H = 90

    // size of the area, kept up to date by ResizeObserver
    const area = ref<HTMLElement | null>(null)
    const areaW = ref(0)
    const areaH = ref(0)
    let observer: ResizeObserver | null = null

    onMounted(() => {
        observer = new ResizeObserver(([entry]) => {
            areaW.value = entry.contentRect.width
            areaH.value = entry.contentRect.height
        })
        if (area.value) observer.observe(area.value)
    })
    onBeforeUnmount(() => observer?.disconnect())

    const realMatches = ref<BracketMatch[]>([])

    // load real matches + their participants
    async function loadMatches() {
        try {
            const [matches, all] = await Promise.all([
                tournamentApi.matches(props.tournamentId),
                participantApi.getAll(props.tournamentId),
            ])
            const disqualifiedIds = new Set(all.filter((p) => p.disqualified).map((p) => p.id))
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

    // matches grouped to columns by round (without positions)
    const columns = computed(() => {
        const source = realMatches.value
        const cols: BracketMatch[][] = []
        for (const m of source) (cols[m.round - 1] ??= []).push(m)
        return cols.filter(Boolean).map((col) => col.sort((a, b) => a.order - b.order))
    })

    // box width - stretched to the available width
    const boxW = computed(() => {
        const n = columns.value.length || 1
        return Math.max(MIN_BOX_W, Math.floor((areaW.value - 2 * PAD - (n - 1) * GAP_X) / n))
    })

    // vertical layout. First pass works in "units" (box = 1 unit high, gap = UNIT_GAP) so the real
    // height of the whole bracket is known, then everything is scaled to exactly fill the area.
    const UNIT_GAP = 0.25
    const layout = computed(() => {
        const cols = columns.value
        let maxY = 0
        cols.forEach((col, r) => {
            let lastY = -1 - UNIT_GAP
            for (const m of col) {
                m.x = PAD + r * (boxW.value + GAP_X)
                // center between matches of previous round that feed into this one
                const kids = r === 0 ? [] : cols[r - 1].filter((k) => Math.ceil(k.order / 2) === m.order)
                const wanted = kids.length
                    ? kids.reduce((sum, k) => sum + k.y, 0) / kids.length
                    : lastY + 1 + UNIT_GAP
                // never overlap with previous box in the column
                m.y = Math.max(wanted, lastY + 1 + UNIT_GAP)
                lastY = m.y
                maxY = Math.max(maxY, m.y)
            }
        })

        // second pass: units -> px, last box ends exactly at the bottom of the area
        const avail = areaH.value - PAD - TOP_PAD
        const boxH = Math.floor(Math.min(MAX_BOX_H, Math.max(MIN_BOX_H, avail / (maxY + 1))))
        // one unit is never smaller than a box, so boxes can not cover each other
        const scale = maxY > 0 ? Math.max((avail - boxH) / maxY, boxH) : 0
        for (const col of cols) for (const m of col) m.y *= scale
        return { cols, boxH, maxY }
    })

    // height the bracket needs to show all boxes (area is never smaller, page scrolls instead)
    const neededH = computed(() => PAD + TOP_PAD + (layout.value.maxY + 1) * MIN_BOX_H)

    const rounds = computed(() => layout.value.cols)
    const boxH = computed(() => layout.value.boxH)

    // lines from every match to the match it feeds into
    const lines = computed(() => {
        const result: string[] = []
        rounds.value.forEach((col, r) => {
            if (r === 0) return
            for (const parent of col) {
                const kids = rounds.value[r - 1].filter((k) => Math.ceil(k.order / 2) === parent.order)
                for (const k of kids) {
                    const x1 = k.x + boxW.value
                    const y1 = k.y + TOP_PAD + boxH.value / 2
                    const x2 = parent.x
                    const y2 = parent.y + TOP_PAD + boxH.value / 2
                    const xm = x1 + GAP_X / 2
                    result.push(`M ${x1} ${y1} H ${xm} V ${y2} H ${x2}`)
                }
            }
        })
        return result
    })

    // drawing size (bigger than area -> area scrolls)
    const width = computed(() =>
        Math.max(areaW.value, 2 * PAD + rounds.value.length * boxW.value + (rounds.value.length - 1) * GAP_X))
    const height = computed(() => {
        const bottoms = rounds.value.flat().map((m) => m.y + boxH.value)
        return Math.max(areaH.value, PAD + TOP_PAD + Math.max(0, ...bottoms))
    })

    // winner of a finished match = slot with higher score (draw = no winner)
    function slotResult(m: BracketMatch, j: number): 'win' | 'lose' | null {
        if (m.state !== 'FINISHED') return null
        const mine = m.slots[j].score
        const other = m.slots[1 - j].score
        if (mine === null || other === null || mine === other) return null
        return mine > other ? 'win' : 'lose'
    }

    // tournament winner = winner of the last match (final)
    function isChampion(m: BracketMatch, j: number) {
        const last = rounds.value[rounds.value.length - 1]
        return m === last?.[0] && slotResult(m, j) === 'win'
    }

    function roundTitle(index: number) {
        if (index === rounds.value.length - 1) return 'Final'
        if (index === rounds.value.length - 2 && rounds.value.length > 2) return 'Semifinal'
        return `Round ${index + 1}`
    }

    watch(() => [props.tournamentId, props.started], () => {
        if (props.started) loadMatches()
    }, { immediate: true })
</script>

<template>
    <PanelBox title="Bracket" class="spider">
        <div ref="area" class="spider__area" :style="{ minHeight: neededH + 'px' }">
            <div v-if="rounds.length" class="spider__canvas" :style="{ width: width + 'px', height: height + 'px' }">
                <!-- LINES -->
                <svg class="spider__lines" :width="width" :height="height">
                    <path v-for="(d, i) in lines" :key="i" :d="d" />
                </svg>

                <!-- ROUND TITLES -->
                <span
                    v-for="(_, i) in rounds"
                    :key="`title-${i}`"
                    class="spider__round-title"
                    :style="{ left: PAD + i * (boxW + GAP_X) + 'px', width: boxW + 'px' }"
                >
                    {{ roundTitle(i) }}
                </span>

                <!-- "LIVE" BADGES for matches that are being played, sits on the top border of the box -->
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
                        width: boxW + 'px',
                        height: boxH + 'px',
                    }"
                >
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
                    <!-- link to match detail (only real matches) -->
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
    /* share of the box that works as "open match" button */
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
    /* always highlighted */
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
