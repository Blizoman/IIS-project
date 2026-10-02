<script setup lang="ts" generic="T">
import { computed, ref, watch } from 'vue'
import { LIST_FILTERS, type ListFilter } from '../data/filters'

const props = defineProps<{
  items: T[]
  classify: (item: T) => ListFilter
  compare: (a: T, b: T, filter: ListFilter) => number
  defaultFilter?: ListFilter
  title?: string
  // fixed row count AND page size - "see more" pages through `items` maxRows at a
  // time (page 2, 3, ...), it never grows this number. Keeps the panel's height
  // fixed/legible no matter how many pages have been loaded. Keep in sync with the
  // backend's page size so a "see more" page is always full.
  maxRows?: number
  // fixed width per column, same order as the #head/#row slots - keeps header/cell
  // alignment stable across LIVE/RECENT/FUTURE instead of the browser re-measuring
  // column widths from whichever rows happen to be visible. Omit an entry (empty
  // string) to let that column share the remaining space.
  colWidths?: string[]
}>()

const emit = defineEmits<{
  seeMore: [filter: ListFilter]
}>()

const selected = ref<ListFilter>(props.defaultFilter ?? 'LIVE')
const pageIndex = ref(0)

// switching tabs always starts back at that tab's first page
watch(selected, () => {
  pageIndex.value = 0
})

function seeMore() {
  pageIndex.value++
  emit('seeMore', selected.value)
}

const visibleItems = computed(() => {
  const matching = props.items.filter((item) => props.classify(item) === selected.value)
  matching.sort((a, b) => props.compare(a, b, selected.value))
  const size = props.maxRows ?? 20
  const start = pageIndex.value * size
  return matching.slice(start, start + size)
})

// always render maxRows slots so the panel height never shifts - empty ones stay blank
const rows = computed<(T | null)[]>(() => {
  const list = visibleItems.value
  return Array.from({ length: props.maxRows ?? 20 }, (_, i) => list[i] ?? null)
})
</script>

<template>
  <section class="panel">
    <div v-if="title" class="panel__header">
      <span class="panel__header-accent" />
      <h2 class="panel__title">{{ title }}</h2>
    </div>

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

    <table
      class="panel__table"
      :style="{
        gridTemplateColumns: (colWidths ?? []).map((w) => `minmax(0, ${w || '1fr'})`).join(' '),
        gridTemplateRows: `auto repeat(${maxRows ?? 20}, minmax(0, 1fr))`,
      }"
    >
      <thead>
        <tr class="panel__head-row">
          <slot name="head" />
        </tr>
      </thead>
      <tbody>
        <tr v-for="(row, i) in rows" :key="i" class="panel__row">
          <slot name="row" :item="row" />
        </tr>
      </tbody>
    </table>

    <button type="button" class="panel__see-more" @click="seeMore">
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
  /* fills the full height handed down by the page (matches Home's 2-panel layout) -
     no-op on a grid parent that already stretches via align-items: stretch */
  flex: 1;
  min-height: 0;
}

.panel__header {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 16px;
  background: var(--color-nav-bg);
  border-bottom: 1px solid var(--color-border);
}

.panel__header-accent {
  width: 4px;
  height: 16px;
  border-radius: 2px;
  background: var(--color-primary);
}

.panel__title {
  margin: 0;
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: var(--color-text);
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
  /* table-layout's row/column algorithm can't be forced to a fixed container
     height (rows just grow with their content) - CSS grid can: thead/tbody/tr
     below are unwrapped (display: contents) so every th/td becomes a direct
     grid item, placed by grid-template-columns/-rows set inline from
     colWidths/maxRows. The header row is "auto"; all maxRows body rows are
     minmax(0, 1fr), so they always divide whatever height .panel has to give,
     never force the panel taller than its container. */
  width: 100%;
  display: grid;
  align-items: center;
  flex: 1;
  min-height: 0;
  font-size: 18px;
}

.panel__table thead,
.panel__table tbody,
.panel__table tr {
  display: contents;
}

/* th/td come from the #head/#row slots, so they carry the PARENT page's scope
   attribute, not this component's - a plain scoped selector like
   ".panel__table th" silently matches nothing on slotted elements. :slotted()
   is required to actually reach them. */
.panel__head-row :slotted(th) {
  text-align: center;
  padding: 8px 20px;
  color: var(--color-text-muted);
  border-bottom: 1px solid var(--color-border);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.panel__row :slotted(td) {
  text-align: center;
  padding: 6px 20px;
  border-bottom: 1px solid var(--color-border);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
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
