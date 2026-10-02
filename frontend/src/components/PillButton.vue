<script setup lang="ts">
// shared toolbar button for the "My Tournaments" / "My Matches" style toggles -
// same look, different label, filtering logic comes later
defineProps<{
  label: string
}>()
</script>

<template>
  <button type="button" class="pill-button" disabled>{{ label }}</button>
</template>

<style scoped>
.pill-button {
  border: none;
  border-radius: var(--radius);
  background: var(--color-primary);
  color: var(--color-primary-text);
  font-weight: 700;
  padding: 10px 18px;
  cursor: pointer;
  white-space: nowrap;
}
</style>
