<script setup lang="ts">
// icon-only "+" button - opens a create flow later (create team / create tournament / ...)
</script>

<template>
  <button type="button" class="add-button" disabled aria-label="Add">+</button>
</template>

<style scoped>
.add-button {
  border: none;
  border-radius: var(--radius);
  background: var(--color-primary);
  color: var(--color-primary-text);
  font-weight: 700;
  padding: 10px 16px;
  cursor: pointer;
}
</style>
