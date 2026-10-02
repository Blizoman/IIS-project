<script setup lang="ts">
import NavBar from '../components/NavBar.vue'
import { onMounted, ref } from 'vue'
import { teamApi } from '../sections/team/teamApi'
import type { TeamResponse } from '../sections/team/bodyClasses'
import type { NavTab } from '../data/nav'

const activeTab: NavTab = 'teams'

const teams = ref<TeamResponse[]>([])

onMounted(async () => {
  try {
    teams.value = await teamApi.getAll()
  } catch (e) {
    console.error('failed to load teams', e)
  }
})
</script>

<template>
  <div class="teams">
    <NavBar :active="activeTab" />

    <main class="teams__body">
      <!-- layout only for now, not wired to any filtering/create flow yet -->
      <div class="teams__toolbar">
        <input class="teams__search" type="text" placeholder="Search teams" disabled />
        <button type="button" class="teams__btn teams__btn--add" disabled>+</button>
      </div>

      <section class="teams__panel">
        <table class="teams__table">
          <thead>
            <tr>
              <th>Logo</th>
              <th>Name</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="team in teams" :key="team.id" class="teams__row">
              <td>
                <img v-if="team.logo" :src="team.logo" alt="" class="teams__logo" />
                <span v-else class="teams__logo teams__logo--placeholder" />
              </td>
              <td>{{ team.name }}</td>
            </tr>
          </tbody>
        </table>
      </section>
    </main>
  </div>
</template>

<style scoped>
.teams {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.teams__body {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 32px 100px;
}

.teams__toolbar {
  display: flex;
  gap: 12px;
}

.teams__search {
  flex: 1;
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  background: var(--color-surface);
  color: var(--color-text);
  padding: 10px 14px;
  font: inherit;
}

.teams__btn {
  border: none;
  border-radius: var(--radius);
  background: var(--color-primary);
  color: var(--color-primary-text);
  font-weight: 700;
  padding: 10px 18px;
  cursor: pointer;
}

.teams__btn--add {
  padding: 10px 16px;
}

.teams__panel {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  overflow: hidden;
}

.teams__table {
  width: 100%;
  border-collapse: collapse;
  font-size: 14px;
}

.teams__table th {
  text-align: left;
  padding: 8px 16px;
  color: var(--color-text-muted);
  border-bottom: 1px solid var(--color-border);
}

.teams__row td {
  padding: 12px 16px;
  border-bottom: 1px solid var(--color-border);
}

.teams__logo {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  object-fit: cover;
  display: block;
}

.teams__logo--placeholder {
  background: var(--color-border);
}

@media (max-width: 900px) {
  .teams__body {
    padding: 24px;
  }
}
</style>
