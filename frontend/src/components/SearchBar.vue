<!--
  @author Andrej Bližnák (xblizna00)
  @description Provides a reusable search input with v-model support and configurable width.
-->
<script setup lang="ts">
defineProps<{
  placeholder?: string
  grow?: number // Controls how much available flex space the search input occupies.
}>()

// Enables two-way binding with the parent component using v-model.
const model = defineModel<string>({ default: '' })
</script>

<template>
  <input
    v-model="model"
    class="search-bar"
    type="text"
    :placeholder="placeholder ?? 'Search'"
    :style="grow !== undefined ? { flexGrow: grow } : undefined"
  />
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
