<script setup lang="ts" generic="T">
import { computed, ref } from 'vue'
import Pager from './Pager.vue'

const props = withDefaults(
  defineProps<{
    // every item loaded so far - sorted/sliced here
    items: T[]
    // sort order of items, keeps given order if omitted
    compare?: (a: T, b: T) => number
    // optional header above the table, no header rendered if omitted
    title?: string
    // fixed row count - in `pager` mode this is also the page size ("next" pages
    // through `items` maxRows at a time). Omitted -> every item is rendered, no filler rows.
    maxRows?: number
    // fixed width per column, same order as the #head/#row slots - keeps header/cell
    // alignment stable. Omit an entry (empty string) to let that column share the
    // remaining space.
    colWidths?: string[]
    // "is there another page beyond what's loaded so far" - lets the pager disable
    // Next instead of paging into a page it knows will be empty. Omitted -> assumed
    // true. Only read in `pager` mode.
    hasMore?: boolean
    // true: bidirectional ‹ N › pager, real backend pagination. false/omitted: plain
    // "see more" link that just emits `seeMore` once.
    pager?: boolean
    // caps the table's rendered height (CSS length, e.g. "620px") and scrolls
    // internally past it instead of growing the page (header scrolls together
    // with the rows - see note below on why it isn't pinned). Independent of
    // `maxRows`/`pager` (those control pagination; this is purely a height
    // cap). Omitted (every other page today) -> table grows to fit every row,
    // unchanged existing behavior.
    maxHeight?: string
    // true (default): rows get a hover background - meant for rows that emit
    // `rowClick` (e.g. TeamsPage). Pass false for a plain, non-clickable list
    // (e.g. a team's member roster) so hovering doesn't visually suggest
    // interactivity that isn't there.
    rowHover?: boolean
  }>(),
  // Vue casts an ABSENT Boolean-typed prop to `false` (not `undefined`) when
  // no default is given - without this, `rowHover` was `false` for every
  // caller (including ones that never mention it, like TeamsPage), not just
  // ones that explicitly pass `false`, silently disabling hover everywhere.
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

// how many pages' worth of data are already sitting in `items` -
// moving within this range is instant/local, no fetch needed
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
  // only ask the parent to fetch when we're actually reaching the loaded frontier -
  // stepping back then forward again within already-loaded pages stays local
  const needsFetch = pageIndex.value + 1 >= loadedPageCount.value
  pageIndex.value++
  if (needsFetch) emit('seeMore')
}

// non-pager mode: just tell the parent "see more" was clicked - no page to advance to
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
  <section class="panel" :class="{ 'panel--no-row-hover': !rowHover }">
    <!-- optional title bar -->
    <div v-if="title" class="panel__header">
      <span class="panel__header-accent" />
      <h2 class="panel__title">{{ title }}</h2>
    </div>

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

    <!-- full screens page through results, small previews just link to the full screen -->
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
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: var(--color-text);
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
  /* NOT position:sticky here on purpose - thead/tr are `display:contents` (so
     th/td sit directly in the grid, see .panel__table above) and `.panel` has
     `overflow:hidden` for its rounded corners. `position:sticky` on a grid
     item whose sticky containing block is an `overflow:hidden` ancestor,
     combined with `display:contents` parents, is a known fragile combination
     across browsers - it mispainted a solid z-indexed box over body rows
     instead of just pinning the header. Simpler/safe trade-off: when
     `maxHeight` makes the table scroll, the header scrolls together with the
     rows instead of staying pinned. */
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
   rounding the outer corners of its first and last cell. Scoped under
   `.panel:not(.panel--no-row-hover)` so pages with non-clickable rows (no
   `rowHover` prop, or `:row-hover="false"`) can opt out entirely. */
.panel:not(.panel--no-row-hover) .panel__row:not(.panel__row--empty):hover :slotted(td) {
  background: var(--color-bg);
}

.panel:not(.panel--no-row-hover) .panel__row:not(.panel__row--empty):hover :slotted(td:first-child) {
  border-radius: var(--radius) 0 0 var(--radius);
}

.panel:not(.panel--no-row-hover) .panel__row:not(.panel__row--empty):hover :slotted(td:last-child) {
  border-radius: 0 var(--radius) var(--radius) 0;
}

/* Opt-in exception for a cell holding only an action control (e.g. a small
   remove button), not text - the consuming page adds this class to its
   slotted <td>/<th>. Why this has to live HERE (not as a plain override in
   the consuming page): the base `.panel__row :slotted(td)` rule above
   compiles with this component's scope-id attributes baked into the
   selector (`.panel__row[data-v-xxx] td[data-v-xxx-s]`), which out-specifies
   a plain one-class rule written in the consuming page's own <style scoped>
   - so a page-local override of overflow/padding silently loses the
   cascade and never applies (confirmed by inspecting computed styles).
   Matching it here, with the same `.panel__row` ancestor + `td` element
   plus this class, wins cleanly without `!important` or selector hacks.
   The default cell padding (20px each side) also left less content width
   than a 28px square button needs, so the button genuinely overflowed by a
   few px - with the base rule's overflow:hidden + text-overflow:ellipsis
   still active, that clipped into a stray "..." next to the button. The
   tighter 8px padding below removes the overflow entirely. */
.panel__row :slotted(td.panel__action-cell) {
  text-align: right;
  padding: 6px 8px;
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
