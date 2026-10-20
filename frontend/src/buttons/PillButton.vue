<!--
  @description Pill button is used for active/inactive states (toggle button)
  -->

<script setup lang="ts">
defineProps<{
  // label of the button
  label: string
  // state of the button (active/inactive)
  active?: boolean
  // if the button should be disabled
  disabled?: boolean
}>()

const emit = defineEmits<{
  click: []
}>()
</script>

<template>
  <button
    type="button"
    class="pill-button"
    :class="{ 'pill-button--active': active }"
    :disabled="disabled"
    @click="emit('click')"
  >
    {{ label }}
  </button>
</template>

<style scoped>
.pill-button {
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  background: var(--color-surface);
  color: var(--color-text);
  font: inherit;
  font-weight: 700;
  padding: 8px 14px;
  cursor: pointer;
  white-space: nowrap;
}

.pill-button--active {
  background: var(--color-primary);
  border-color: var(--color-primary);
  color: var(--color-primary-text);
}

.pill-button:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}
</style>
