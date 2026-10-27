<!--
    Form for the tournament manager to record a point in a running match
-->

<script setup lang="ts">
    import { computed, ref, watch } from 'vue';
    import { ColumnMaxSize, ColumnMinSize } from '../../config/columnSizes';
    import { pointApi } from './pointApi';
    import type { PointResponse } from './bodyClasses';
    import type { MatchParticipantResponse } from '../match/bodyClasses';
    import { teamMemberApi } from '../teammember/teamMemberApi';
    import type { TeamMemberResponse } from '../teammember/bodyClasses';
    import PillButton from '../../buttons/PillButton.vue';
    import PanelBox from '../../components/PanelBox.vue';

    // define props: the match and both of its sides
    const props = defineProps<{
        matchId: string
        tournamentId: string
        participants: MatchParticipantResponse[]
    }>()

    // returns the created point so parent can add it into the list
    const emit = defineEmits<{
        added: [point: PointResponse]
    }>()

    // helper variables
    // side which scored
    const participantId = ref(props.participants[0]?.participantId ?? '')
    // how many points
    const value = ref(1)
    // user who scored
    const scorerId = ref('')
    // members of the picked team, to choose the scorer from
    const members = ref<TeamMemberResponse[]>([])
    const sending = ref(false)

    // side of the match is a team (teamId) or a single person (userId)
    const selected = computed(() =>
        props.participants.find((p) => p.participantId === participantId.value) ?? null
    )
    const isTeam = computed(() => !!selected.value?.teamId)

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
    }, { immediate: true })

    // callback for add button, sends the point to backend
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
    <PanelBox title="Add point">
        <form class="add-point__body" @submit.prevent="submit">
            <!-- WHICH SIDE SCORED -->
            <label class="add-point__field">
                <span>Participant</span>
                <select v-model="participantId" required>
                    <option v-for="p in participants" :key="p.participantId" :value="p.participantId">
                        {{ p.displayName }}
                    </option>
                </select>
            </label>

            <!-- WHO SCORED, only teams need to pick, single person scores for themselves -->
            <label v-if="isTeam" class="add-point__field">
                <span>Scored by</span>
                <select v-model="scorerId" required>
                    <option v-for="m in members" :key="m.userId" :value="m.userId">
                        {{ m.nickname }}
                    </option>
                </select>
            </label>

            <!-- HOW MANY POINTS -->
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

            <!-- ADD BUTTON -->
            <PillButton
                label="Add"
                active
                class="add-point__submit"
                :disabled="sending || !scorerId"
                @click="submit"
            />
        </form>
    </PanelBox>
</template>

<style scoped>
.add-point__body {
    display: flex;
    flex-wrap: wrap;
    align-items: flex-end;
    gap: 16px;
    padding: 12px 24px 20px 24px;
}

.add-point__field {
    display: flex;
    flex-direction: column;
    gap: 10px;
    flex: 1;
    min-width: 140px;
    color: var(--color-text-muted);
    font-weight: 600;
}

.add-point__field span {
    font-size: 22px;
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

.add-point__body .add-point__submit {
    padding: 10px 28px;
    font-size: 18px;
}
</style>
