<script setup lang="ts">
    withDefaults(defineProps<{
        // text of the confirm button
        confirmLabel?: string
        // disables confirm while the request is running
        busy?: boolean
    }>(), {
        confirmLabel: 'Confirm',
    })

    defineEmits<{
        cancel: []
        confirm: []
    }>()
</script>

<template>
    <!-- fixed Cancel + Confirm bar in the bottom right corner -->
    <div class="form-actions">
        <button type="button" class="form-actions__cancel" @click="$emit('cancel')">Cancel</button>
        <button type="button" class="form-actions__confirm" :disabled="busy" @click="$emit('confirm')">
            {{ confirmLabel }}
        </button>
    </div>
</template>

<style scoped>
.form-actions {
    position: fixed;
    right: 100px;
    bottom: 32px;
    display: flex;
    gap: 16px;
}

.form-actions__cancel {
    border: 1px solid var(--color-border);
    border-radius: var(--radius);
    background: var(--color-surface);
    color: var(--color-text);
    font: inherit;
    font-weight: 700;
    padding: 12px 32px;
    cursor: pointer;
}

.form-actions__confirm {
    border: none;
    border-radius: var(--radius);
    background: var(--color-primary);
    color: var(--color-primary-text);
    font: inherit;
    font-weight: 700;
    padding: 12px 32px;
    cursor: pointer;
}

.form-actions__confirm:disabled {
    opacity: 0.5;
    cursor: not-allowed;
}

@media (max-width: 900px) {
    .form-actions {
        right: 24px;
    }
}
</style>
