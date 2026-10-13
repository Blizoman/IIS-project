<script setup lang="ts">
// Colored button for rows of the admin tables (Approve / Reject / Activate / Make admin ...).
// Lives in components/buttons - other buttons can be moved here later.
defineProps<{
  label: string
  // green = positive action, red = destructive action
  color: 'green' | 'red'
  disabled?: boolean
  title?: string
}>()

const emit = defineEmits<{
  click: []
}>()
</script>

<template>
  <!-- wrapper inherits the font of the table row, so 1lh is exactly one line of row text -->
  <div class="admin-action-wrap">
    <button
      type="button"
      class="admin-action-button"
      :class="`admin-action-button--${color}`"
      :disabled="disabled"
      :title="title"
      @click="emit('click')"
    >
      {{ label }}
    </button>
  </div>
</template>

<style scoped>
/* The row hover is painted per table cell, so a cell with the button must be exactly as high as
   cells with plain text. The wrapper is one text line high (1lh) whatever font is loaded. */
.admin-action-wrap {
  width: 100%;
  height: 1lh;
}

.admin-action-button {
  /* block, not inline - inline buttons sit on the text baseline and slide down inside the wrapper */
  display: block;
  width: 100%;
  height: 100%;
  padding: 0 10px;
  border: none;
  border-radius: var(--radius);
  font-family: inherit;
  /* table cell text is 22px, the button needs its own size */
  font-size: 14px;
  font-weight: 600;
  line-height: 1;
  cursor: pointer;
  white-space: nowrap;
}

.admin-action-button--green {
  background: var(--color-green);
  color: var(--color-green-text);
}

.admin-action-button--red {
  background: var(--color-live);
  color: var(--color-primary-text);
}

.admin-action-button:hover:not(:disabled) {
  filter: brightness(1.15);
}

.admin-action-button:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}
</style>
