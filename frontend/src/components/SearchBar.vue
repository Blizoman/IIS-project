<script setup lang="ts">
defineProps<{
  placeholder?: string
}>()
</script>

<template>
  <!-- disabled for now - search logic comes later -->
  <input class="search-bar" type="text" :placeholder="placeholder ?? 'Search'" disabled />
</template>

<style scoped>
.search-bar {
  flex: 1;
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  background: var(--color-surface);
  color: var(--color-text);
  padding: 10px 14px;
  font: inherit;
}
</style>
