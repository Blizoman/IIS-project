<!--
  @author Andrej Bližnák (xblizna00)
  @description Displays the main navigation with role-based tabs and profile access.
-->
<script setup lang="ts">
import { computed } from 'vue'
import { navTabs, type NavTab } from '../data/nav'
import { isAdmin, isAuthenticated } from '../data/session'
import { useRouter } from 'vue-router'

defineProps<{
  active: NavTab
}>()

const router = useRouter()

// Show the Admin tab only when the current user has admin privileges.
const visibleTabs = computed(() =>
  isAdmin.value ? [...navTabs, { id: 'admin' as NavTab, label: 'Admin' }] : navTabs,
)

// route names match NavTab ids, seeee -> router.ts
function go(tab: NavTab) {
  router.push({ name: tab })
}
</script>

<template>
  <nav class="navbar">
    <ul class="navbar__tabs">
      <li v-for="tab in visibleTabs" :key="tab.id" class="navbar__item">
        <button
          type="button"
          class="navbar__tab"
          :class="{ 'navbar__tab--active': active === tab.id }"
          @click="go(tab.id)"
        >
          <img
            v-if="tab.id === 'home'"
            src="../assets/01_home_plain.png"
            alt="Home"
            class="navbar__icon navbar__icon--home"
          />
          <span v-else>{{ tab.label }}</span>
        </button>
      </li>
    </ul>

    <div class="navbar__right">
      <!-- Show the profile avatar when authenticated, otherwise show Login / Register. -->
      <button
        v-if="isAuthenticated"
        type="button"
        class="navbar__tab navbar__profile"
        :class="{ 'navbar__tab--active': active === 'profile' }"
        title="Profile"
        aria-label="Profile"
        @click="go('profile')"
      >
        <img
          src="../assets/02_avatar_head.png"
          alt="Profile"
          class="navbar__icon navbar__icon--profile"
        />
      </button>

      <button
        v-else
        type="button"
        class="navbar__tab navbar__login"
        :class="{ 'navbar__tab--active': active === 'profile' }"
        @click="go('profile')"
      >
        Login / Register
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
  width: 90px;
  padding: 0;
}

.navbar__login {
  white-space: nowrap;
}

.navbar__icon {
  object-fit: contain;
}

.navbar__icon--home {
  width: 32px;
  height: 32px;
}

.navbar__icon--profile {
  width: 56px;
  height: 56px;
}
</style>
