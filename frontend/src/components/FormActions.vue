<!--
   Cancel and confirm buttons logic.
-->
<script setup lang="ts">
    // define props with default values
    withDefaults(defineProps<{
        // text of the confirm button
        confirmLabel?: string
        // disable confirm button (e.g. when request is running)
        busy?: boolean
    }>(), {
        confirmLabel: 'Confirm',
    })

    defineEmits<{
        // emit on cancel button
        cancel: []
        // emit on confirm button
        confirm: []
    }>()
</script>

<template>
    <!-- Cancel + Confirm buttons -->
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
</style>
