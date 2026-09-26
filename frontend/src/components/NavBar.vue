<script setup lang="ts">
import { navTabs, type NavTab } from '../data/nav'

defineProps<{
  active: NavTab
}>()

defineEmits<{
  navigate: [tab: NavTab]
}>()
</script>

<template>
  <nav class="navbar">
    <ul class="navbar__tabs">
      <li v-for="tab in navTabs" :key="tab.id" class="navbar__item">
        <button
          type="button"
          class="navbar__tab"
          :class="{ 'navbar__tab--active': active === tab.id }"
          @click="$emit('navigate', tab.id)"
        > 
          <!-- TODO: swap for a real home icon (Figma) -->
          <span v-if="tab.id === 'home'" class="icon-placeholder">🏠</span>
          <span v-else>{{ tab.label }}</span>
        </button>
      </li>
    </ul>

    <div class="navbar__right">
      <!-- TODO: swap for a real profile icon (Figma) -->
      <button
        type="button"
        class="navbar__tab navbar__profile"
        :class="{ 'navbar__tab--active': active === 'profile' }"
        title="Profile"
        aria-label="Profile"
        @click="$emit('navigate', 'profile')"
      >
        <span class="icon-placeholder">👤</span>
      </button>
    </div>
  </nav>
</template>

<style scoped>
.navbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 70px;
  background: var(--color-nav-bg);
  color: var(--color-nav-text);
}

.navbar__tabs {
  display: flex;
  align-items: stretch;
  list-style: none;
  margin: 0;
  padding: 0;
  height: 100%;
}

.navbar__item {
  display: flex;
}

.navbar__tab {
  border: none;
  background: transparent;
  color: inherit;
  font: inherit;
  font-weight: 600;
  letter-spacing: 0.04em;
  padding: 0 24px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  border-radius: 10px 10px 0 0;
}

.navbar__tab--active {
  background: var(--color-nav-active-bg);
  color: var(--color-nav-active-text);
}

.navbar__right {
  display: flex;
  height: 100%;
}

.navbar__profile {
  width: 70px;
  padding: 0; 
}

.icon-placeholder {
  font-size: 24px;
  line-height: 1;
}
</style>
