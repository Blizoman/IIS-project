<script setup lang="ts" generic="T">
  // props for this list panel
  defineProps<{
    items: T[]
    title?: string
  }>()
</script>

<template>
  <section class="panel">
    <!-- HEADER OF PANEL -->
    <div v-if="title" class="panel__header">
      <span class="panel__header-accent" />
      <h2 class="panel__title">{{ title }}</h2>
    </div>

    <!-- BODY OF PANEL -->
    <div class="panel__body">
      <table class="panel__table">
        <thead>
          <tr>
            <slot name="head" />
          </tr>
        </thead>
        <tbody>
          <tr v-for="(item, i) in items" :key="i" class="panel__row">
            <slot name="row" :item="item" />
          </tr>
        </tbody>
      </table>
    </div>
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
  font-size: 20px;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: var(--color-text);
}

/* even gap between the table and all panel edges */
.panel__body {
  padding: 12px;
}

.panel__table {
  width: 100%;
  /* separate (not collapse) so cells can have rounded corners */
  border-collapse: separate;
  border-spacing: 0;
  font-size: 18px;
}

/* th/td come from the parent's slot, so they need :slotted() to be styled from here */
.panel__table :slotted(th) {
  text-align: left;
  padding: 8px 16px;
  color: var(--color-text-muted);
  border-bottom: 1px solid var(--color-border);
  height: 20px;
}

.panel__row :slotted(td) {
  padding: 15px 16px;
  border-bottom: 1px solid var(--color-border);
}

.panel__row:last-child :slotted(td) {
  border-bottom: none;
}

.panel__row :slotted(td) {
  transition: background 0.15s;
}

/* highlight row under the mouse - on the cells, because <tr> can't have rounded corners */
.panel__row:hover :slotted(td) {
  background: var(--color-bg);
}

.panel__row :slotted(td:first-child) {
  border-top-left-radius: var(--radius);
  border-bottom-left-radius: var(--radius);
}

.panel__row :slotted(td:last-child) {
  border-top-right-radius: var(--radius);
  border-bottom-right-radius: var(--radius);
}
</style>
