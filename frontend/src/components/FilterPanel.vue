<script setup lang="ts">
// layout only for now - stretches to match the ListPanel next to it, filter logic comes later
</script>

<template>
  <aside class="filter-panel">
    <div class="filter-panel__group">
      <span class="filter-panel__label">Date</span>
    </div>
    <div class="filter-panel__group">
      <span class="filter-panel__label">Solo / Team</span>
    </div>
    <div class="filter-panel__group">
      <span class="filter-panel__label">Search</span>
    </div>
    <div class="filter-panel__group">
      <span class="filter-panel__label">Sort</span>
    </div>
  </aside>
</template>

<style scoped>
.filter-panel {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.filter-panel__label {
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.04em;
  color: var(--color-text-muted);
}
</style>
