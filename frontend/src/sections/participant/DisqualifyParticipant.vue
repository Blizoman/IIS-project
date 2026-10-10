<script setup lang="ts">
    import { computed, ref } from 'vue';
    import { participantApi } from './participantApi';
    import type { MatchParticipantResponse } from '../match/bodyClasses';

    // tournament manager can disqualify one side of the match (opponent wins)
    // hidden on purpose: open -> pick side -> confirm
    const props = defineProps<{
        participants: MatchParticipantResponse[]
    }>()

    const emit = defineEmits<{
        disqualified: []
    }>()

    const open = ref(false)
    const participantId = ref(props.participants[0]?.participantId ?? '')
    const sending = ref(false)

    const selected = computed(() =>
        props.participants.find((p) => p.participantId === participantId.value) ?? null
    )

    function close() {
        open.value = false
    }

    async function disqualify() {
        if (!selected.value) return
        sending.value = true
        try {
            await participantApi.disqualify(selected.value.participantId)
            close()
            emit('disqualified')
        } catch (e) {
            console.error('failed to disqualify', e)
            alert(`Failed to disqualify ${selected.value.displayName}`)
        } finally {
            sending.value = false
        }
    }
</script>

<template>
    <div class="disqualify">
        <button v-if="!open" type="button" class="disqualify__open" @click="open = true">
            Disqualify participant…
        </button>

        <form v-else class="disqualify__box" @submit.prevent="disqualify">
            <p class="disqualify__warning">
                Disqualified participant loses the match and is out of the tournament. This can't be undone.
            </p>
            
            <div class="disqualify__actions">
                <label class="disqualify__field">
                    <span>Participant</span>
                    <select v-model="participantId">
                        <option v-for="p in participants" :key="p.participantId" :value="p.participantId">
                            {{ p.displayName }}
                        </option>
                    </select>
                </label>
                <button type="button" class="disqualify__cancel" @click="close">Cancel</button>
                <button type="submit" class="disqualify__confirm" :disabled="!selected || sending">
                    Disqualify
                </button>
            </div>
        </form>
    </div>
</template>

<style scoped>
.disqualify__open {
    border: none;
    background: transparent;
    padding: 0;
    color: var(--color-text-muted);
    font: inherit;
    text-decoration: underline;
    cursor: pointer;
}

.disqualify__open:hover {
    color: var(--color-live);
}

.disqualify__box {
    display: flex;
    flex-direction: column;
    gap: 16px;
    padding: 24px;
    border: 1px solid var(--color-live);
    border-radius: var(--radius);
    background: var(--color-surface);
}

.disqualify__warning {
    margin: 0;
    color: var(--color-live);
    font-weight: 600;
}

.disqualify__field {
    display: flex;
    flex-direction: column;
    gap: 10px;
    color: var(--color-text-muted);
    font-weight: 600;
    flex-grow: 1;
}

.disqualify__field span {
    font-size: 22px;
}

.disqualify__field select {
    padding: 10px 12px;
    border: 1px solid var(--color-border);
    border-radius: var(--radius);
    background: var(--color-bg);
    color: var(--color-text);
    font: inherit;
    font-size: 18px;
}

.disqualify__actions {
    display: flex;
    justify-content: flex-start;
    align-items: flex-end;
    gap: 16px;
}

.disqualify__cancel,
.disqualify__confirm {
    border: 1px solid transparent;
    border-radius: var(--radius);
    padding: 10px 28px;
    font: inherit;
    font-size: 18px;
    font-weight: 700;
    cursor: pointer;
}

.disqualify__cancel {
    background: var(--color-bg);
    color: var(--color-text);
}

.disqualify__confirm {
    background: var(--color-live);
    color: var(--color-primary-text);
}

.disqualify__confirm:disabled {
    opacity: 0.4;
    cursor: not-allowed;
}
</style>
