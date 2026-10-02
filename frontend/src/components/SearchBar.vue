<script setup lang="ts">
defineProps<{
  placeholder?: string
}>()

const model = defineModel<string>({ default: '' })
</script>

<template>
  <input
    v-model="model"
    class="search-bar"
    type="text"
    :placeholder="placeholder ?? 'Search'"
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
