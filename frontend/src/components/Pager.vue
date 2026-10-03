<script setup lang="ts">
// pure presentational prev/current/next pager - bidirectional page navigation
// (‹ N ›). Owns no page state itself, the parent (ListPanel) decides what the
// current page number is and whether prev/next are allowed.
defineProps<{
  page: number
  canPrev: boolean
  canNext: boolean
}>()

const emit = defineEmits<{
  prev: []
  next: []
}>()
</script>

<template>
  <div class="pager">
    <button
      type="button"
      class="pager__btn"
      :disabled="!canPrev"
      aria-label="Previous page"
      @click="emit('prev')"
    >
      ‹
    </button>
    <span class="pager__label">{{ page }}</span>
    <button
      type="button"
      class="pager__btn"
      :disabled="!canNext"
      aria-label="Next page"
      @click="emit('next')"
    >
      ›
    </button>
  </div>
</template>

<style scoped>
.pager {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  margin: 12px 0;
}

.pager__btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  background: var(--color-surface);
  color: var(--color-text);
  font: inherit;
  font-size: 16px;
  font-weight: 700;
  line-height: 1;
  cursor: pointer;
}

.pager__btn:not(:disabled):hover {
  background: var(--color-primary);
  border-color: var(--color-primary);
  color: var(--color-primary-text);
}

.pager__btn:disabled {
  opacity: 0.35;
  cursor: default;
}

.pager__label {
  min-width: 16px;
  text-align: center;
  color: var(--color-text-muted);
  font-weight: 700;
}
</style>
