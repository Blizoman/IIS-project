<script setup lang="ts">
// generic cycle-sort button (label + direction arrow) - reusable anywhere a list
// needs a "click to sort, click again to flip direction" control, not just Tournaments
defineProps<{
  label: string
  active: boolean
  dir?: 'asc' | 'desc'
}>()

const emit = defineEmits<{
  click: []
}>()
</script>

<template>
  <button
    type="button"
    class="sort-button"
    :class="{ 'sort-button--active': active }"
    @click="emit('click')"
  >
    <span>{{ label }}</span>
    <!-- arrow slot is always rendered (just empty when inactive) so the button
         never changes width when sorting turns on/off -->
    <span class="sort-button__arrow">{{ active ? (dir === 'asc' ? '▲' : '▼') : '' }}</span>
  </button>
</template>

<style scoped>
.sort-button {
  display: flex;
  align-items: center;
  gap: 6px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  background: var(--color-surface);
  color: var(--color-text);
  font: inherit;
  font-weight: 700;
  padding: 8px 14px;
  cursor: pointer;
  white-space: nowrap;
  justify-content: center;
}

.sort-button--active {
  background: var(--color-primary);
  border-color: var(--color-primary);
  color: var(--color-primary-text);
}

.sort-button__arrow {
  display: inline-block;
  width: 10px;
  font-size: 11px;
  text-align: center;
}
</style>
