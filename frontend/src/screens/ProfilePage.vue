<!--
  @author Andrej Bližnák (xblizna00)
  @description Displays authentication forms and the user profile dashboard.
-->
<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import NavBar from '../components/NavBar.vue'
import PillButton from '../components/PillButton.vue'
import type { NavTab } from '../data/nav'
import { formatDate } from '../data/filters'
import { currentUser, refreshSession } from '../data/session'
import { userApi } from '../sections/user/userApi'
import type { UserResponse } from '../sections/user/bodyClasses'
import { authApi } from '../sections/user/authApi'
import LoginForm from '../sections/user/LoginForm.vue'
import RegisterForm from '../sections/user/RegisterForm.vue'
import ChangeNicknameForm from '../sections/user/ChangeNicknameForm.vue'
import ChangePasswordForm from '../sections/user/ChangePasswordForm.vue'
import PlayerStatistics from '../sections/user/PlayerStatistics.vue'
import '../sections/user/profile.css'

// optional id of a foreign profile; without it the logged user's own profile is shown
const props = defineProps<{userId?: string}>()

const activeTab: NavTab = 'profile'
const router = useRouter()

// is the shown profile the one of logged user (forms, quick navigation and logout are only for him)
const isOwnProfile = computed(() => !props.userId || props.userId === currentUser.value?.id)

// the user whose profile is shown
const foreignUser = ref<UserResponse | null>(null)
const profileError = ref<string | null>(null)
// bumped on every load so a slow, outdated response is ignored
let loadGeneration = 0
const shownUser = computed(() => (isOwnProfile.value ? currentUser.value : foreignUser.value))

// load foreign profile whenever the id changes
watch(() => [props.userId, isOwnProfile.value] as const,
  async ([userId, own]) => {
    const generation = ++loadGeneration
    foreignUser.value = null
    profileError.value = null
    if (own || !userId) return
    try {
      const user = await userApi.getById(userId)
      if (generation === loadGeneration) foreignUser.value = user
    } 
    catch (e) {
      if (generation !== loadGeneration) return
      console.error('failed to load profile', e)
      profileError.value = 'Failed to load profile'
    }
  },
  { immediate: true },
)

// Navigate -> to MyTeams / MyTournaments / MyMatches
function goMyTeams() {
  router.push({ name: 'teams', query: { mine: 'true' } })
}
function goMyTournaments() {
  router.push({ name: 'tournaments', query: { scope: 'created' } })
}
function goMyMatches() {
  router.push({ name: 'matches', query: { mine: 'true' } })
}

type AuthMode = 'login' | 'register'
const authMode = ref<AuthMode>('login')

const loggingOut = ref(false)

async function logout() {
  loggingOut.value = true
  try {
    await authApi.logout()
  } 
  catch (e) {
    console.error('failed to logout', e)
  } 
  finally {
    await refreshSession()
    authMode.value = 'login'
    loggingOut.value = false
  }
}
</script>

<template>
  <div class="profile-page">
    <NavBar :active="activeTab" />

    <main v-if="!currentUser && !userId" class="profile-main">
      <section class="profile-panel">
        <div class="profile-auth-toggle">
          <PillButton label="Log in" :active="authMode === 'login'" @click="authMode = 'login'" />
          <PillButton label="Register" :active="authMode === 'register'" @click="authMode = 'register'" />
        </div>

        <LoginForm v-if="authMode === 'login'" />
        <RegisterForm v-else />
      </section>
    </main>

    <main v-else-if="!shownUser" class="profile-main">
      <p>{{ profileError ?? 'Loading...' }}</p>
    </main>

    <main v-else class="profile-dashboard">
      <section class="profile-top">
        <div class="profile-top__info">
          <div class="profile-top__name-row">
            <h1 class="profile-top__nickname">{{ shownUser.nickname }}</h1>
            <span v-if="shownUser.isAdmin" class="profile-admin-badge">Admin</span>
          </div>

          <dl class="profile-details">
            <dt>Date of birth</dt>
            <dd>{{ formatDate(shownUser.dateOfBirth) }}</dd>
            <dt>Registered</dt>
            <dd>{{ formatDate(shownUser.regDate) }}</dd>
          </dl>

          <div v-if="isOwnProfile" class="profile-quicknav">
            <button type="button" class="profile-quicknav-btn" @click="goMyTeams">My Teams</button>
            <button type="button" class="profile-quicknav-btn" @click="goMyTournaments">
              My Tournaments
            </button>
            <button type="button" class="profile-quicknav-btn" @click="goMyMatches">
              My Matches
            </button>
          </div>
        </div>

        <img src="../assets/02_avatar_head.png" alt="" class="profile-top__avatar" />
      </section>

      <section class="profile-panel profile-panel--stats">
        <PlayerStatistics
          :total-score="shownUser.totalGoalsScored"
          :tournaments-played="shownUser.tournamentsAttended"
          :win-rate="shownUser.winRate"
        />
      </section>

      <div v-if="isOwnProfile" class="profile-cards-grid">
        <div class="profile-panel">
          <h2 class="profile-panel-title">Change nickname</h2>
          <ChangeNicknameForm />
        </div>

        <div class="profile-panel">
          <h2 class="profile-panel-title">Change password</h2>
          <ChangePasswordForm />
        </div>

        <div class="profile-logout-slot">
          <button type="button" class="profile-logout" :disabled="loggingOut" @click="logout">
            Log out
          </button>
        </div>
      </div>
    </main>
  </div>
</template>

<style scoped>
.profile-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

/* Center the authentication panel in the available page space. */
.profile-main {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px;
}

.profile-main .profile-panel {
  width: 100%;
  max-width: 420px;
}

/* logged-in dashboard - fits the viewport on normal desktop sizes (see
   .profile-page's height:100vh/overflow:hidden above), unlike .profile-main
   which is only ever used for the small, centered login/register form */
.profile-dashboard {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 24px;
  padding: 32px 100px;
}

.profile-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  padding: 28px 36px;
}

.profile-top__info {
  display: flex;
  flex-direction: column;
  gap: 18px;
  min-width: 0;
}

.profile-top__name-row {
  display: flex;
  align-items: center;
  gap: 14px;
}

.profile-top__nickname {
  margin: 0;
  font-size: 40px;
  font-weight: 800;
  letter-spacing: -0.01em;
  color: var(--color-text);
}

/* fixed size regardless of viewport - "large" relative to the 56px navbar
   icon it reuses, but never large enough on its own to force page scroll.
   margin-right nudges it in from the card's edge instead of hugging it */
.profile-top__avatar {
  width: 132px;
  height: 132px;
  margin-right: 12px;
  object-fit: contain;
  flex-shrink: 0;
}

.profile-quicknav {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

/* Contrast with the surrounding surface-colored profile card. */
.profile-quicknav-btn {
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  background: var(--color-bg);
  color: var(--color-text);
  font: inherit;
  font-weight: 700;
  padding: 8px 16px;
  cursor: pointer;
}

.profile-quicknav-btn:hover {
  background: var(--color-primary);
  border-color: var(--color-primary);
  color: var(--color-primary-text);
}

/* Two equal columns for account settings forms. */
.profile-cards-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px 24px;
}

/* Align logout below the password form in the second column. */
.profile-logout-slot {
  grid-column: 2;
  display: flex;
  justify-content: flex-end;
}

.profile-panel {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  padding: 28px 32px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

/* Statistics are centered vertically inside the panel. */
.profile-panel--stats {
  justify-content: center;
  padding-top: 14px;
  padding-bottom: 14px;
}

.profile-panel-title {
  margin: 0;
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: var(--color-text-muted);
}

.profile-auth-toggle {
  display: flex;
  gap: 12px;
}

.profile-details {
  margin: 0;
  display: grid;
  grid-template-columns: auto 1fr;
  gap: 8px 16px;
}

.profile-details dt {
  color: var(--color-text-muted);
  font-size: 13px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.06em;
}

.profile-details dd {
  margin: 0;
  color: var(--color-text);
  font-size: 16px;
  font-weight: 700;
}

.profile-admin-badge {
  display: inline-block;
  margin-left: 8px;
  padding: 2px 8px;
  border-radius: var(--radius);
  background: var(--color-primary);
  color: var(--color-primary-text);
  font-size: 12px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.05em;
}

.profile-logout {
  align-self: flex-start;
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  background: var(--color-surface);
  color: var(--color-text);
  font: inherit;
  font-weight: 700;
  padding: 10px 28px;
  cursor: pointer;
}

@media (max-width: 900px) {
  /* narrow screens: scrolling is fine, the single-screen constraint is a
     desktop requirement only */
  .profile-page {
    height: auto;
    min-height: 100vh;
    overflow: visible;
  }

  .profile-main,
  .profile-dashboard {
    padding: 24px;
    max-width: none;
  }

  .profile-top {
    flex-direction: column-reverse;
    align-items: flex-start;
  }

  .profile-top__avatar {
    width: 72px;
    height: 72px;
  }

  .profile-cards-grid {
    grid-template-columns: 1fr;
  }

  .profile-logout-slot {
    grid-column: 1;
  }
}
</style>
