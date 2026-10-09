<script setup lang="ts">
// shared toolbar pill button - used both as a plain toggle (Solo/Team) and as the
// still-non-functional "My Tournaments"/"My Matches" button (active + disabled,
// same purple look as before, just not clickable yet)
defineProps<{
  label: string
  active?: boolean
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
