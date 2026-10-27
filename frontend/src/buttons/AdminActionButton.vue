<!--
  @description Colored button used in rows in admin user management
  (Approve / Reject / Activate / Make admin ...)
  -->

<script setup lang="ts">
defineProps<{
  // label of the button
  label: string
  // color of the button green/red
  color: 'green' | 'red'
  // should be the button disabled?
  disabled?: boolean
  // message if the button is disabled
  title?: string
}>()

const emit = defineEmits<{
  // emit when button is clicked
  click: []
}>()
</script>

<template>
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
.admin-action-wrap {
  width: 100%;
  height: 1lh;
}

.admin-action-button {
  display: block;
  width: 100%;
  height: 100%;
  padding: 0 10px;
  border: none;
  border-radius: var(--radius);
  font-family: inherit;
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
