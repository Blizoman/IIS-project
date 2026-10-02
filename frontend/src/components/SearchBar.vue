<script setup lang="ts">
defineProps<{
  placeholder?: string
  // overrides the default flex-grow:1 (fill all remaining toolbar space) - pass a
  // smaller value on toolbars with other buttons that should share that space too
  grow?: number
}>()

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
