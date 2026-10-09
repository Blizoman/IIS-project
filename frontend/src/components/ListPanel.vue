<script setup lang="ts" generic="T">
import { computed, ref, watch } from 'vue'
import { LIST_FILTERS, type ListFilter } from '../data/filters'
import Pager from './Pager.vue'

const props = defineProps<{
  // every item loaded so far, across all tabs - filtered/sorted/sliced here
  items: T[]
  // which tab (LIVE/FINISHED/UPCOMING) an item belongs to
  classify: (item: T) => ListFilter
  // sort order within a tab - gets the tab so e.g. FINISHED can sort newest first
  compare: (a: T, b: T, filter: ListFilter) => number
  // tab selected on first render, LIVE if omitted
  defaultFilter?: ListFilter
  // optional header above the tabs, no header rendered if omitted
  title?: string
  // fixed row count - in `pager` mode this is also the page size ("see more"
  // pages through `items` maxRows at a time instead of ever growing this
  // number, keeping the panel's height fixed/legible no matter how many pages
  // have been loaded). Keep in sync with the backend's page size.
  maxRows?: number
  // fixed width per column, same order as the #head/#row slots - keeps header/cell
  // alignment stable across LIVE/FINISHED/UPCOMING instead of the browser re-measuring
  // column widths from whichever rows happen to be visible. Omit an entry (empty
  // string) to let that column share the remaining space.
  colWidths?: string[]
  // per-tab "is there another page beyond what's loaded so far" - lets the pager
  // disable Next instead of paging into a page it knows will be empty. Omitted ->
  // assumed true. Only read in `pager` mode.
  hasMore?: Record<ListFilter, boolean>
  // true (Tournaments/Matches/Teams): bidirectional ‹ N › pager, real backend
  // pagination. false/omitted (Home's preview panels): plain "see more" link
  // that just emits `seeMore` once - Home doesn't page through rows at all, it
  // navigates to the full screen instead, so there's no page to page through.
  pager?: boolean
  // change this value (e.g. pass a debounced search query) whenever `items`
  // was reloaded from backend page 0 for a reason unrelated to the tab switch
  // itself - resets the pager's internal page cursor back to the first page.
  // Deliberately a prop watch, not a `:key` remount on this component: a
  // remount would also reset `selected` (the chosen LIVE/FINISHED/UPCOMING
  // tab) back to `defaultFilter`, which is exactly the bug this avoids.
  resetPageToken?: unknown
}>()

const emit = defineEmits<{
  // pager mode: "load the next page for this tab", otherwise: "see more" clicked
  seeMore: [filter: ListFilter]
  // which row was clicked
  rowClick: [item: T]
}>()

// currently selected tab
const selected = ref<ListFilter>(props.defaultFilter ?? 'LIVE')
// 0-based page within the selected tab, only used in `pager` mode
const pageIndex = ref(0)

// switching tabs always starts back at that tab's first page
watch(selected, () => {
  pageIndex.value = 0
})

// a new search query (or whatever the parent passes) reloaded `items` from
// backend page 0 - follow it without touching `selected`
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
// how many pages' worth of data for this tab are already sitting in `items` -
// moving within this range is instant/local, no fetch needed
const loadedPageCount = computed(() =>
  Math.max(1, Math.ceil(matchingCount.value / (props.maxRows ?? 20))),
)
// Next is allowed if there's another loaded page, or the backend may have more
const canGoNext = computed(
  () => pageIndex.value + 1 < loadedPageCount.value || (props.hasMore?.[selected.value] ?? true),
)

function prevPage() {
  if (pageIndex.value > 0) pageIndex.value--
}

function nextPage() {
  if (!canGoNext.value) return
  // only ask the parent to fetch when we're actually reaching the loaded frontier -
  // stepping back then forward again within already-loaded pages stays local
  const needsFetch = pageIndex.value + 1 >= loadedPageCount.value
  pageIndex.value++
  if (needsFetch) emit('seeMore', selected.value)
}

// non-pager mode: just tell the parent "see more" was clicked (e.g. Home
// navigating away to the full screen) - no page to advance to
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
  <section class="panel">
    <!-- optional title bar -->
    <div v-if="title" class="panel__header">
      <span class="panel__header-accent" />
      <h2 class="panel__title">{{ title }}</h2>
    </div>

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

    <!-- columns/cells come from the parent via #head and #row slots; grid
         template is set inline so column widths and row count stay fixed -->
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
        <!-- empty filler rows get --empty so they don't react to hover -->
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

    <!-- full screens page through results, Home just links to the full screen -->
    <Pager
      v-if="pager"
      :page="pageIndex + 1"
      :can-prev="pageIndex > 0"
      :can-next="canGoNext"
      @prev="prevPage"
      @next="nextPage"
    />
    <button v-else type="button" class="panel__see-more" @click="seeMore">see more</button>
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

/* small colored bar left of the title */
.panel__header-accent {
  width: 4px;
  height: 16px;
  border-radius: 2px;
  background: var(--color-primary);
}

.panel__title {
  margin: 0;
  font-size: 20px;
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
  font-size: 17px;
  letter-spacing: 0.06em;
  padding: 10px;
  cursor: pointer;
  opacity: 0.65;
}

/* inactive tabs are dimmed, the active one is fully opaque and highlighted */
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
  font-size: 22px;
}

/* remove the table boxes so th/td sit directly in the grid (see above) */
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

/* tr is display: contents (no box of its own), so the "rounded row" is faked by
   rounding the outer corners of its first and last cell */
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
