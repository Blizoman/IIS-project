<script setup lang="ts" generic="T">
import { computed, ref } from 'vue'
import { LIST_FILTERS, type ListFilter } from '../data/filters'

const props = defineProps<{
  items: T[]
  classify: (item: T) => ListFilter
  compare: (a: T, b: T, filter: ListFilter) => number
  defaultFilter?: ListFilter
}>()

const emit = defineEmits<{
  seeMore: [filter: ListFilter]
}>()

const MAX_ROWS = 15
const selected = ref<ListFilter>(props.defaultFilter ?? 'LIVE')

const visibleItems = computed(() => {
  const matching = props.items.filter((item) => props.classify(item) === selected.value)
  matching.sort((a, b) => props.compare(a, b, selected.value))
  return matching.slice(0, MAX_ROWS)
})

// always render MAX_ROWS slots so the panel height never shifts - empty ones stay blank
const rows = computed<(T | null)[]>(() => {
  const list = visibleItems.value
  return Array.from({ length: MAX_ROWS }, (_, i) => list[i] ?? null)
})
</script>

<template>
  <section class="panel">
    <div class="panel__toggle">
      <button
        v-for="f in LIST_FILTERS"
        :key="f"
        type="button"
        class="panel__toggle-btn"
        :class="{ 'panel__toggle-btn--active': selected === f }"
        @click="selected = f"
      >
        {{ f }}
      </button>
    </div>

    <table class="panel__table">
      <thead>
        <tr>
          <slot name="head" />
        </tr>
      </thead>
      <tbody>
        <tr v-for="(row, i) in rows" :key="i" class="panel__row">
          <slot name="row" :item="row" />
        </tr>
      </tbody>
    </table>

    <button type="button" class="panel__see-more" @click="emit('seeMore', selected)">
      see more
    </button>
  </section>
</template>

<style scoped>
.panel {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.panel__toggle {
  display: flex;
  background: var(--color-primary);
}

.panel__toggle-btn {
  flex: 1;
  border: none;
  background: transparent;
  color: var(--color-primary-text);
  font-weight: 700;
  letter-spacing: 0.06em;
  padding: 12px;
  cursor: pointer;
  opacity: 0.65;
}

.panel__toggle-btn--active {
  opacity: 1;
  background: rgba(255, 255, 255, 0.25);
}

.panel__table {
  width: 100%;
  border-collapse: collapse;
  font-size: 14px;
}

.panel__table th {
  text-align: left;
  padding: 8px 16px;
  color: var(--color-text-muted);
  border-bottom: 1px solid var(--color-border);
}

.panel__row td {
  padding: 8px 16px;
  border-bottom: 1px solid var(--color-border);
  height: 20px;
}

.panel__see-more {
  align-self: center;
  margin: 12px 0;
  border: none;
  background: transparent;
  color: var(--color-text-muted);
  text-decoration: underline;
  cursor: pointer;
}
</style>
