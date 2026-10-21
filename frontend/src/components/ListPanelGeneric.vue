<!--
  Reusable table panel with optional sorting, pagination and customizable rows.
-->
<script setup lang="ts" generic="T">
import { computed, ref } from 'vue'
import Pager from './Pager.vue'
import PanelBox from './PanelBox.vue'

const props = withDefaults(
  defineProps<{
    // all loaded items, across tabs
    items: T[]
    // sort order within a tab
    compare?: (a: T, b: T) => number
    // header above the tabs, none if omitted
    title?: string
    // row count, also the page size in `pager` mode (match the backend page size)
    maxRows?: number
    // fixed width per column, same order as the #head/#row slots
    colWidths?: string[]
    // per-tab "backend has another page", disables Next if false (pager mode only)
    hasMore?: boolean
    // true: ‹ N › pager with backend pagination, false: plain "see more" link
    pager?: boolean
    // Limit table height and enable internal scrolling.
    maxHeight?: string
    // Enable row hover highlighting (true by default).
    rowHover?: boolean
  }>(),
  // Explicit default prevents Vue from treating an omitted Boolean prop as false.
  { rowHover: true },
)

const emit = defineEmits<{
  // pager mode: "load the next page", otherwise: "see more" clicked
  seeMore: []
  // which row was clicked
  rowClick: [item: T]
}>()

// 0-based page, only used in `pager` mode
const pageIndex = ref(0)

// pages of this tab already loaded in `items` (no fetch needed within them)
const loadedPageCount = computed(() =>
  Math.max(1, Math.ceil(props.items.length / (props.maxRows ?? (props.items.length || 1)))),
)
// Next is allowed if there's another loaded page, or the backend may have more
const canGoNext = computed(
  () => pageIndex.value + 1 < loadedPageCount.value || (props.hasMore ?? true),
)

function prevPage() {
  if (pageIndex.value > 0) pageIndex.value--
}

function nextPage() {
  if (!canGoNext.value) return
  // only fetch when reaching the end of the loaded pages
  const needsFetch = pageIndex.value + 1 >= loadedPageCount.value
  pageIndex.value++
  if (needsFetch) emit('seeMore')
}

// Tell the parent "see more" was clicked
function seeMore() {
  emit('seeMore')
}

// items sorted, cut down to the current page (non-pager mode always shows just the first maxRows)
const visibleItems = computed(() => {
  const sorted = props.compare ? [...props.items].sort(props.compare) : props.items
  if (!props.maxRows) return sorted
  const start = props.pager ? pageIndex.value * props.maxRows : 0
  return sorted.slice(start, start + props.maxRows)
})

// with maxRows always render that many slots so the panel height never shifts - empty ones stay blank
const rows = computed<(T | null)[]>(() => {
  const list = visibleItems.value
  if (!props.maxRows) return list
  return Array.from({ length: props.maxRows }, (_, i) => list[i] ?? null)
})
</script>

<template>
  <PanelBox :title="title" class="panel" :class="{ 'panel--no-row-hover': !rowHover }">
    <!-- columns/cells come from the parent via #head and #row slots; grid
         template is set inline so column widths and row count stay fixed -->
    <table
      class="panel__table"
      :style="{
        gridTemplateColumns: (colWidths ?? []).map((w) => `minmax(0, ${w || '1fr'})`).join(' '),
        gridTemplateRows: `auto repeat(${rows.length}, minmax(0, 1fr))`,
        maxHeight: maxHeight,
        overflowY: maxHeight ? 'auto' : undefined,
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
    <button v-else-if="maxRows" type="button" class="panel__see-more" @click="seeMore">
      see more
    </button>
  </PanelBox>
</template>

<style scoped>
.panel {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-height: 0;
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

.panel:not(.panel--no-row-hover) .panel__row:not(.panel__row--empty):hover :slotted(td) {
  background: var(--color-bg);
}

.panel:not(.panel--no-row-hover) .panel__row:not(.panel__row--empty):hover :slotted(td:first-child) {
  border-radius: var(--radius) 0 0 var(--radius);
}

.panel:not(.panel--no-row-hover) .panel__row:not(.panel__row--empty):hover :slotted(td:last-child) {
  border-radius: 0 var(--radius) var(--radius) 0;
}

.panel__row :slotted(td.panel__action-cell) {
  text-align: right;
  padding: 3px 8px;
  overflow: visible;
  text-overflow: clip;
  white-space: normal;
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
