<script setup lang="ts">
// icon-only "+"/"-" button - pages wire their own create/remove flow via
// @click; pages that don't have one yet (Tournament create isn't decided,
// see PLAN.md) pass `disabled`
import { computed } from 'vue'

const props = defineProps<{
  disabled?: boolean
  // square button that fills the height of a stretched flex parent (e.g.
  // next to a search input) instead of the toolbar's rectangular padding
  stretch?: boolean
  // small fixed-size square icon button (e.g. one per row in a table),
  // for places with no flex-stretch context to size `stretch` against
  compact?: boolean
  // 'add' (green "+") or 'remove' (red "-", e.g. remove a member)
  variant?: 'add' | 'remove'
}>()

const emit = defineEmits<{
  click: []
}>()

const variant = computed(() => props.variant ?? 'add')
</script>

<template>
  <button
    type="button"
    class="add-button"
    :class="[
      `add-button--${variant}`,
      { 'add-button--stretch': stretch, 'add-button--compact': compact },
    ]"
    :disabled="disabled"
    :aria-label="variant === 'add' ? 'Add' : 'Remove'"
    @click="emit('click')"
  >
    {{ variant === 'add' ? '+' : '−' }}
  </button>
</template>

<style scoped>
.add-button {
  border: none;
  border-radius: var(--radius);
  font-weight: 700;
  padding: 10px 16px;
  cursor: pointer;
}

.add-button--add {
  background: var(--color-green);
  color: var(--color-green-text);
}

.add-button--remove {
  background: var(--color-live);
  color: var(--color-primary-text);
}

.add-button:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.add-button--stretch {
  /* requires the flex parent to set an explicit (definite) height - relying
     on implicit flex "stretch" + `aspect-ratio` to derive width from an
     auto/indeterminate height is unreliable on a <button> across browsers
     (silently collapses to the "+" glyph's own tiny width instead of a
     square). `height: 100%` against a definite parent height resolves
     cleanly, and aspect-ratio then derives a matching width from that. */
  height: 100%;
  width: auto;
  aspect-ratio: 1;
  flex-shrink: 0;
  padding: 0;
  font-size: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.add-button--compact {
  width: 28px;
  height: 28px;
  padding: 0;
  font-size: 16px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
</style>
