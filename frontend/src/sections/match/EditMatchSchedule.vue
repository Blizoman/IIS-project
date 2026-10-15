<script setup lang="ts">
    import { ref } from 'vue';
    import { matchApi } from './matchApi';
    import PillButton from '../../components/PillButton.vue';
    import PanelBox from '../../components/PanelBox.vue';
    import { extractErrorMessage } from '../../helpers/apiErrors';

    // form for the tournament manager to change start and end date of a match which did not start yet
    // hidden on purpose: open -> edit dates -> save
    const props = defineProps<{
        matchId: string
        startDate: string | null
        endDate: string | null
    }>()

    const emit = defineEmits<{
        saved: []
    }>()

    // dates are typed as "YYYY-MM-DD HH:mm", empty = not set
    const DATE_TIME_FORMAT = 'YYYY-MM-DD HH:mm'
    const DATE_TIME_PATTERN = /^\d{4}-\d{2}-\d{2} \d{2}:\d{2}$/

    function toText(value: string | null): string {
        if (!value) return ''
        const d = new Date(value)
        const pad = (n: number) => n.toString().padStart(2, '0')
        return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
    }

    // text -> Date, null when empty or in a wrong format
    function parse(text: string): Date | null {
        const trimmed = text.trim()
        if (!DATE_TIME_PATTERN.test(trimmed)) return null
        const d = new Date(trimmed.replace(' ', 'T'))
        return Number.isNaN(d.getTime()) ? null : d
    }

    const open = ref(false)
    const start = ref('')
    const end = ref('')
    const sending = ref(false)

    function openForm() {
        start.value = toText(props.startDate)
        end.value = toText(props.endDate)
        open.value = true
    }

    async function submit() {
        const startText = start.value.trim()
        const endText = end.value.trim()
        const startDate = parse(startText)
        const endDate = parse(endText)
        if (startText && !startDate) return alert(`Start date must be in format ${DATE_TIME_FORMAT}`)
        if (endText && !endDate) return alert(`End date must be in format ${DATE_TIME_FORMAT}`)
        if (startDate && endDate && startDate >= endDate) return alert('Start date must be before end date')

        sending.value = true
        try {
            await matchApi.schedule(props.matchId, {
                startDate: startDate ? `${startText.replace(' ', 'T')}:00` : null,
                endDate: endDate ? `${endText.replace(' ', 'T')}:00` : null,
            })
            open.value = false
            emit('saved')
        } catch (e) {
            console.error('failed to change match schedule', e)
            // backend 400 carries the reason (e.g. dates outside of the tournament)
            alert(extractErrorMessage(e, 'Failed to change match schedule'))
        } finally {
            sending.value = false
        }
    }
</script>

<template>
    <button v-if="!open" type="button" class="edit-schedule__open" @click="openForm">
        Edit match dates…
    </button>

    <PanelBox v-else title="Match dates">
        <form class="edit-schedule__body" @submit.prevent="submit">
            <label class="edit-schedule__field">
                <span>Start</span>
                <input v-model="start" type="text" :placeholder="DATE_TIME_FORMAT" />
            </label>

            <label class="edit-schedule__field">
                <span>End</span>
                <input v-model="end" type="text" :placeholder="DATE_TIME_FORMAT" />
            </label>

            <PillButton label="Cancel" class="edit-schedule__btn" @click="open = false" />
            <PillButton label="Save" active class="edit-schedule__btn" :disabled="sending" @click="submit" />
        </form>
    </PanelBox>
</template>

<style scoped>
.edit-schedule__open {
    align-self: flex-start;
    border: none;
    background: transparent;
    padding: 0;
    color: var(--color-text-muted);
    font: inherit;
    text-decoration: underline;
    cursor: pointer;
}

.edit-schedule__open:hover {
    color: var(--color-primary);
}

.edit-schedule__body {
    display: flex;
    flex-wrap: wrap;
    align-items: flex-end;
    gap: 16px;
    padding: 12px 24px 20px 24px;
}

.edit-schedule__field {
    display: flex;
    flex-direction: column;
    gap: 10px;
    flex: 1;
    min-width: 140px;
    color: var(--color-text-muted);
    font-weight: 600;
}

.edit-schedule__field span {
    font-size: 22px;
}

.edit-schedule__field input {
    padding: 10px 12px;
    border: 1px solid var(--color-border);
    border-radius: var(--radius);
    background: var(--color-bg);
    color: var(--color-text);
    font: inherit;
    font-size: 18px;
}

/* same height as the inputs next to it */
.edit-schedule__body .edit-schedule__btn {
    padding: 10px 28px;
    font-size: 18px;
}
</style>
