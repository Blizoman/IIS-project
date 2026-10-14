<!--
  @author Andrej Bližnák (xblizna00)
  @description Displays the admin dashboard and switches between tournament and user management.
-->
<script setup lang="ts">
import { ref } from 'vue'
import NavBar from '../components/NavBar.vue'
import PillButton from '../components/PillButton.vue'
import AdminTournaments from '../sections/admin/AdminTournaments.vue'
import AdminUsers from '../sections/admin/AdminUsers.vue'
import type { NavTab } from '../data/nav'
import { isAdmin } from '../data/session'

const activeTab: NavTab = 'admin'

type AdminSection = 'tournaments' | 'users'
const section = ref<AdminSection>('tournaments')
</script>

<template>
  <div class="admin-page">
    <NavBar :active="activeTab" />

    <main v-if="isAdmin" class="admin-main">
      <div class="admin-section-toggle">
        <PillButton label="Tournaments" :active="section === 'tournaments'" @click="section = 'tournaments'"/>
        <PillButton label="Users" :active="section === 'users'" @click="section = 'users'" />
      </div>

      <!-- Keep both sections mounted to preserve filters, pagination and search. -->
      <AdminTournaments v-show="section === 'tournaments'" />
      <AdminUsers v-show="section === 'users'" />
    </main>

    <main v-else class="admin-denied">
      <p>You don't have access to this page.</p>
    </main>

  </div>
</template>

<style scoped>
.admin-page {
  height: 100vh;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.admin-main {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 32px 100px;
}

.admin-denied {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-text-muted);
}

.admin-section-toggle {
  display: flex;
  gap: 12px;
}

@media (max-width: 900px) {
  .admin-main {
    padding: 24px;
  }
}
</style>
