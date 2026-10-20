<!--
  @description Reusable panel container with an optional title and header content.
-->
<script setup lang="ts">
    defineProps<{title?: string}>()
</script>

<template>
    <section class="panel-box">
        <!-- HEADER -->
        <div v-if="title" class="panel-box__header">
            <span class="panel-box__header-accent" />
                <h2 class="panel-box__title">{{ title }}</h2>
            <slot name="header-extra" />
        </div>

        <!-- BODY -->
        <slot />
    </section>
</template>

<style scoped>
.panel-box {
    background: var(--color-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius);
    overflow: hidden;
}

.panel-box__header {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 14px 16px;
    background: var(--color-nav-bg);
    border-bottom: 1px solid var(--color-border);
}

.panel-box__header-accent {
    width: 4px;
    height: 16px;
    border-radius: 2px;
    background: var(--color-primary);
}

.panel-box__title {
    margin: 0;
    font-size: 20px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    color: var(--color-text);
}
</style>
