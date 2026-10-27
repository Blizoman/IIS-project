<!--
    Table of points with running score (0:1, 1:1, 2:1, ...), newest first
-->

<script setup lang="ts">
    import { computed } from 'vue';
    import ListPanelGeneric from '../../components/ListPanelGeneric.vue';
    import TrashButton from '../../buttons/TrashButton.vue';
    import { formatDate, formatTime } from '../../data/filters';
    import type { PointResponse } from './bodyClasses';

    // define props
    const props = defineProps<{
        points: PointResponse[]
        // points of this participant count to the left side of the score
        leftParticipantId?: string
        // shows trash icons (tournament manager)
        canDelete: boolean
        // disables the trash icons while a request is in progress
        busy?: boolean
    }>()

    // which point should be deleted, parent does the request
    defineEmits<{
        delete: [pointId: string]
    }>()

    // points oldest -> newest with the score after each one, then reversed to newest first
    const scoreHistory = computed(() => {
        let leftSum = 0
        let rightSum = 0
        return [...props.points]
            .sort((a, b) => a.dateTime.localeCompare(b.dateTime))
            .map((p) => {
                if (p.participantId === props.leftParticipantId) leftSum += p.value
                else rightSum += p.value
                return { ...p, score: `${leftSum}:${rightSum}` }
            })
            .reverse() // newest first
    })

    // extra column with trash icons for the tournament manager
    const colWidths = computed(() =>
        props.canDelete ? ['22%', '27%', '41%', '10%'] : ['25%', '30%', '45%']
    )
</script>

<template>
    <ListPanelGeneric title="Score history" :items="scoreHistory" :col-widths="colWidths" :row-hover="false">
        <template #head>
            <th>Score</th>
            <th>Scored by</th>
            <th>When</th>
            <th v-if="canDelete" class="panel__action-cell"></th>
        </template>
        <template #row="{ item }">
            <template v-if="item">
                <td class="score-history__score">{{ item.score }}</td>
                <td>
                    <RouterLink :to="{ name: 'userProfile', params: { userId: item.scoredByUserId } }" class="user-link">
                        {{ item.scoredByNickname }}
                    </RouterLink>
                </td>
                <td>{{ formatDate(item.dateTime) }} {{ formatTime(item.dateTime) }}</td>
                <td v-if="canDelete" class="panel__action-cell">
                    <TrashButton title="Delete point" :disabled="busy" @click="$emit('delete', item.id)" />
                </td>
            </template>
        </template>
    </ListPanelGeneric>
</template>

<style scoped>
.score-history__score {
    font-weight: 700;
}
</style>
