<script setup lang="ts">
    import { computed, ref, watch } from 'vue';
    import { ColumnMaxSize, ColumnMinSize } from '../../config/columnSizes';
    import { pointApi } from './pointApi';
    import type { PointResponse } from './bodyClasses';
    import type { MatchParticipantResponse } from '../match/bodyClasses';
    import { participantApi } from '../participant/participantApi';
    import type { ParticipantResponse } from '../participant/bodyClasses';
    import { teamMemberApi } from '../teammember/teamMemberApi';
    import type { TeamMemberResponse } from '../teammember/bodyClasses';

    // form for the tournament manager to record a point in a running match
    const props = defineProps<{
        matchId: string
        tournamentId: string
        participants: MatchParticipantResponse[]
    }>()

    const emit = defineEmits<{
        added: [point: PointResponse]
    }>()

    const participantId = ref(props.participants[0]?.participantId ?? '')
    const value = ref(1)
    const scorerId = ref('')
    const members = ref<TeamMemberResponse[]>([])
    // tournament participants tell us if the side is a team (teamId) or a single person (userId)
    const tournamentParticipants = ref<ParticipantResponse[]>([])
    const sending = ref(false)

    const selected = computed(() =>
        tournamentParticipants.value.find((p) => p.id === participantId.value) ?? null
    )
    const isTeam = computed(() => !!selected.value?.teamId)

    // load whether sides are teams or single persons, once per tournament
    watch(() => props.tournamentId, async (tournamentId) => {
        tournamentParticipants.value = await participantApi.getAll(tournamentId)
    }, { immediate: true })

    // when side changes: team -> load its members to pick the scorer, single person -> they are the scorer
    watch(selected, async (side) => {
        members.value = []
        scorerId.value = ''
        if (side?.teamId) {
            members.value = await teamMemberApi.getAll(side.teamId)
            scorerId.value = members.value[0]?.userId ?? ''
        } else if (side?.userId) {
            scorerId.value = side.userId
        }
    })

    async function submit() {
        sending.value = true
        try {
            const point = await pointApi.create(props.matchId, {
                participantId: participantId.value,
                value: value.value,
                scorerId: scorerId.value,
            })
            emit('added', point)
            value.value = 1
        } catch (e) {
            console.error('failed to add point', e)
            alert('Failed to add point')
        } finally {
            sending.value = false
        }
    }
</script>

<template>
    <form class="add-point" @submit.prevent="submit">
        <div class="add-point__header">
            <span class="add-point__header-accent" />
            <h2 class="add-point__title">Add point</h2>
        </div>

        <div class="add-point__body">
            <label class="add-point__field">
                <span>Participant</span>
                <select v-model="participantId" required>
                    <option v-for="p in participants" :key="p.participantId" :value="p.participantId">
                        {{ p.displayName }}
                    </option>
                </select>
            </label>

             <!-- only teams need to pick who scored, single person scores for themselves -->
            <label v-if="isTeam" class="add-point__field">
                <span>Scored by</span>
                <select v-model="scorerId" required>
                    <option v-for="m in members" :key="m.userId" :value="m.userId">
                        {{ m.nickname }}
                    </option>
                </select>
            </label>

            <label class="add-point__field">
                <span>Points</span>
                <input
                    v-model.number="value"
                    type="number"
                    :min="ColumnMinSize.Point.VALUE"
                    :max="ColumnMaxSize.Point.VALUE"
                    required
                />
            </label>
           
            <button type="submit" class="add-point__submit" :disabled="sending || !scorerId">
                Add
            </button>
        </div>
    </form>
</template>

<style scoped>
/* looks like the ListPanel panels */
.add-point {
    background: var(--color-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius);
    overflow: hidden;
}

.add-point__header {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 14px 16px;
    background: var(--color-nav-bg);
}

.add-point__header-accent {
    width: 4px;
    height: 16px;
    border-radius: 2px;
    background: var(--color-primary);
}

.add-point__title {
    margin: 0;
    font-size: 20px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    color: var(--color-text);
}

.add-point__body {
    display: flex;
    flex-wrap: wrap;
    align-items: flex-end;
    gap: 16px;
    padding: 24px;
}

.add-point__field {
    display: flex;
    flex-direction: column;
    gap: 6px;
    flex: 1;
    min-width: 140px;
    color: var(--color-text-muted);
    font-weight: 600;
}

.add-point__field select,
.add-point__field input {
    padding: 10px 12px;
    border: 1px solid var(--color-border);
    border-radius: var(--radius);
    background: var(--color-bg);
    color: var(--color-text);
    font: inherit;
    font-size: 18px;
}

.add-point__submit {
    border: none;
    border-radius: var(--radius);
    padding: 12px 28px;
    background: var(--color-primary);
    color: var(--color-primary-text);
    font: inherit;
    font-weight: 700;
    font-size: 18px;
    cursor: pointer;
}

.add-point__submit:disabled {
    opacity: 0.4;
    cursor: not-allowed;
}
</style>
