<!--
  @description "+" button (optional stretch sizing).
  -->

<script setup lang="ts">
defineProps<{
  // if the button is disabled (cant be clicked)
  disabled?: boolean
  // square button that fills the height of a parent
  stretch?: boolean
}>()

const emit = defineEmits<{
  // emit if button was clicked
  click: []
}>()
</script>

<template>
  <button
    type="button"
    class="add-button"
    :class="{ 'add-button--stretch': stretch }"
    :disabled="disabled"
    aria-label="Add"
    @click="emit('click')"
  >
    +
  </button>
</template>

<style scoped>
.add-button {
  background: var(--color-green);
  color: var(--color-green-text);
  border: none;
  border-radius: var(--radius);
  font-weight: 700;
  padding: 10px 16px;
  cursor: pointer;
}

.add-button:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.add-button--stretch {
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
</style>
