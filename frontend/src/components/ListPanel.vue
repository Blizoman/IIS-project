<!--
  Displays a paginated list with LIVE, FINISHED and UPCOMING tabs.
-->
<script setup lang="ts" generic="T">
import { persistedRef } from '../helpers/persistedState'
import { computed, ref, watch } from 'vue'
import { LIST_FILTERS, type ListFilter } from '../data/filters'
import Pager from './Pager.vue'
import PanelBox from './PanelBox.vue'

const props = defineProps<{
  // all loaded items, across tabs
  items: T[]
  // which tab (LIVE/FINISHED/UPCOMING) an item belongs to
  classify: (item: T) => ListFilter
  // sort order within a tab
  compare: (a: T, b: T, filter: ListFilter) => number
  // tab selected on first render, LIVE if omitted
  defaultFilter?: ListFilter
  // remember the selected tab under this key
  persistKey?: string
  // header above the tabs, none if omitted
  title?: string
  // row count, also the page size in `pager` mode (match the backend page size)
  maxRows?: number
  // fixed width per column, same order as the #head/#row slots
  colWidths?: string[]
  // per-tab "backend has another page", disables Next if false (pager mode only)
  hasMore?: Record<ListFilter, boolean>
  // true: ‹ N › pager with backend pagination, false: plain "see more" link
  pager?: boolean
  // change this when `items` was reloaded from page 0, resets the page cursor
  resetPageToken?: unknown
}>()

const emit = defineEmits<{
  // pager mode: load next page, otherwise: "see more" clicked
  seeMore: [filter: ListFilter]
  // which row was clicked
  rowClick: [item: T]
}>()

// currently selected tab
const selected = props.persistKey
  ? persistedRef<ListFilter>(`${props.persistKey}.tab`, props.defaultFilter ?? 'LIVE')
  : ref<ListFilter>(props.defaultFilter ?? 'LIVE')
// page index within the selected tab, only used in `pager` mode
const pageIndex = ref(0)

// switching tabs always starts back at that tab's first page
watch(selected, () => {
  pageIndex.value = 0
})

// `items` was reloaded from page 0 - reset the page, keep the tab
watch(
  () => props.resetPageToken,
  () => {
    pageIndex.value = 0
  },
)

// how many loaded items belong to the selected tab
const matchingCount = computed(
  () => props.items.filter((item) => props.classify(item) === selected.value).length,
)

// pages of this tab already loaded in `items` (no fetch needed within them)
const loadedPageCount = computed(() =>
  Math.max(1, Math.ceil(matchingCount.value / (props.maxRows ?? 20))),
)

// Next is allowed if there's another loaded page, or the backend may have more
const canGoNext = computed(
  () => pageIndex.value + 1 < loadedPageCount.value || (props.hasMore?.[selected.value] ?? true),
)

// Move the previous page
function prevPage() {
  if (pageIndex.value > 0) pageIndex.value--
}

// Move the next page
function nextPage() {
  if (!canGoNext.value) return
  // only fetch when reaching the end of the loaded pages
  const needsFetch = pageIndex.value + 1 >= loadedPageCount.value
  pageIndex.value++
  if (needsFetch) emit('seeMore', selected.value)
}

// Tell the parent "see more" was clicked
function seeMore() {
  emit('seeMore', selected.value)
}

// items of the selected tab, sorted, cut down to the current page
// (non-pager mode always shows just the first maxRows)
const visibleItems = computed(() => {
  const matching = props.items.filter((item) => props.classify(item) === selected.value)
  matching.sort((a, b) => props.compare(a, b, selected.value))
  const size = props.maxRows ?? 20
  const start = props.pager ? pageIndex.value * size : 0
  return matching.slice(start, start + size)
})

// always render maxRows slots so the panel height never shifts - empty ones stay blank
const rows = computed<(T | null)[]>(() => {
  const list = visibleItems.value
  return Array.from({ length: props.maxRows ?? 20 }, (_, i) => list[i] ?? null)
})
</script>

<template>
  <PanelBox :title="title" class="panel">
    <!-- LIVE / FINISHED / UPCOMING tab switcher -->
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

    <!-- BODY of the list panel -->
    <table
      class="panel__table"
      :style="{
        gridTemplateColumns: (colWidths ?? []).map((w) => `minmax(0, ${w || '1fr'})`).join(' '),
        gridTemplateRows: `auto repeat(${maxRows ?? 20}, minmax(0, 1fr))`,
      }"
    >
      <!-- HEAD of the list panel -->
      <thead>
        <tr class="panel__head-row">
          <slot name="head" />
        </tr>
      </thead>
      <!-- ROWS of the list panel -->
      <tbody>
        <tr
          v-for="(row, i) in rows"
          :key="i"
          class="panel__row"
          :class="{ 'panel__row--empty': row === null }"
          @click="row !== null && emit('rowClick', row)"
        >
          <slot name="row" :item="row" />
        </tr>
      </tbody>
    </table>

    <!-- PAGER -->
    <Pager
      v-if="pager"
      :page="pageIndex + 1"
      :can-prev="pageIndex > 0"
      :can-next="canGoNext"
      @prev="prevPage"
      @next="nextPage"
    />
    <button v-else type="button" class="panel__see-more" @click="seeMore">see more</button>
  </PanelBox>
</template>

<style scoped>
.panel {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-height: 0;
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
  font-size: 17px;
  letter-spacing: 0.06em;
  padding: 10px;
  cursor: pointer;
  opacity: 0.65;
}

.panel__toggle-btn--active {
  opacity: 1;
  background: rgba(0, 0, 0, 0.45);
  color: var(--color-text);
}

.panel__table {
  width: 100%;
  display: grid;
  align-items: center;
  flex: 1;
  min-height: 0;
  font-size: 20px;
}

.panel__table thead,
.panel__table tbody,
.panel__table tr {
  display: contents;
}

.panel__head-row :slotted(th) {
  text-align: center;
  padding: 6px 16px;
  color: var(--color-text-muted);
  border-bottom: 1px solid var(--color-border);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.panel__row :slotted(td) {
  text-align: center;
  padding: 3px 16px;
  border-bottom: 1px solid var(--color-border);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.panel__row:not(.panel__row--empty):hover :slotted(td) {
  background: var(--color-bg);
}

.panel__row:not(.panel__row--empty):hover :slotted(td:first-child) {
  border-radius: var(--radius) 0 0 var(--radius);
}

.panel__row:not(.panel__row--empty):hover :slotted(td:last-child) {
  border-radius: 0 var(--radius) var(--radius) 0;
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
