<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import NavBar from '../components/NavBar.vue'
import PillButton from '../components/PillButton.vue'
import type { NavTab } from '../data/nav'
import { formatDate } from '../data/filters'
import { currentUser, isAdmin, refreshSession } from '../data/session'
import { authApi } from '../sections/user/authApi'
import { userApi } from '../sections/user/userApi'
import { extractErrorMessage } from '../helpers/apiErrors'

const activeTab: NavTab = 'profile'
const router = useRouter()

// quick-nav - reuses the router/query support already wired into each page
// (TeamsPage's ?mine=true, TournamentsPage's ?scope=created,
// MatchesPage's ?mine=true) instead of duplicating any filtering logic here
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

// ---------------------------------------------------------------- Login ---
const loginNickname = ref('')
const loginPassword = ref('')
const loginError = ref<string | null>(null)
const loggingIn = ref(false)

async function submitLogin() {
  loginError.value = null
  loggingIn.value = true
  try {
    await authApi.login({ nickname: loginNickname.value, password: loginPassword.value })
    await refreshSession()
    loginPassword.value = ''
  } catch (e) {
    loginError.value = extractErrorMessage(e, 'Login failed', {
      401: 'Incorrect nickname or password',
      403: 'This account has been deactivated',
    })
  } finally {
    loggingIn.value = false
  }
}

// ------------------------------------------------------------- Register ---
const registerNickname = ref('')
const registerPassword = ref('')
// manual text, same convention as the date fields on TournamentCreatePage -
// no native calendar widget
const registerDateOfBirth = ref('')
const registerError = ref<string | null>(null)
const registering = ref(false)

const DATE_PATTERN = /^\d{4}-\d{2}-\d{2}$/

// mirrors RegisterUserRequest's backend validation (UserBodyClasses.kt:
// nickname 4-16, password 8-128 no spaces, dateOfBirth in the past)
function registerValidationError(): string | null {
  const nickname = registerNickname.value.trim()
  if (nickname.length < 4 || nickname.length > 16) return 'Nickname must be 4-16 characters'
  if (registerPassword.value.length < 8 || registerPassword.value.length > 128) {
    return 'Password must be 8-128 characters'
  }
  if (registerPassword.value.includes(' ')) return 'Password cannot contain spaces'
  if (!DATE_PATTERN.test(registerDateOfBirth.value.trim())) {
    return 'Date of birth must be in format YYYY-MM-DD'
  }
  const date = new Date(`${registerDateOfBirth.value.trim()}T00:00:00`)
  if (Number.isNaN(date.getTime()) || date >= new Date()) {
    return 'Date of birth must be a valid date in the past'
  }
  return null
}

async function submitRegister() {
  const validationError = registerValidationError()
  if (validationError) {
    registerError.value = validationError
    return
  }

  registerError.value = null
  registering.value = true
  try {
    // also logs the new user in server-side (see UserController.register)
    await userApi.register({
      nickname: registerNickname.value.trim(),
      password: registerPassword.value,
      dateOfBirth: `${registerDateOfBirth.value.trim()}T00:00:00`,
    })
    await refreshSession()
    registerPassword.value = ''
  } catch (e) {
    registerError.value = extractErrorMessage(e, 'Registration failed', {
      409: 'This nickname is already taken',
    })
  } finally {
    registering.value = false
  }
}

// ----------------------------------------------- Logged in: nickname ---
const newNickname = ref('')
const nicknameCurrentPassword = ref('')
const nicknameError = ref<string | null>(null)
const nicknameSuccess = ref(false)
const updatingNickname = ref(false)

async function submitNicknameChange() {
  nicknameError.value = null
  nicknameSuccess.value = false
  updatingNickname.value = true
  try {
    await userApi.updateNickname({
      nickname: newNickname.value.trim(),
      password: nicknameCurrentPassword.value,
    })
    await refreshSession()
    newNickname.value = ''
    nicknameCurrentPassword.value = ''
    nicknameSuccess.value = true
  } catch (e) {
    nicknameError.value = extractErrorMessage(e, 'Failed to change nickname', {
      403: 'Current password is incorrect',
      409: 'This nickname is already taken',
    })
  } finally {
    updatingNickname.value = false
  }
}

// ----------------------------------------------- Logged in: password ---
const oldPassword = ref('')
const newPassword = ref('')
const passwordError = ref<string | null>(null)
const passwordSuccess = ref(false)
const updatingPassword = ref(false)

async function submitPasswordChange() {
  passwordError.value = null
  passwordSuccess.value = false
  updatingPassword.value = true
  try {
    await userApi.updatePassword({ oldPassword: oldPassword.value, password: newPassword.value })
    oldPassword.value = ''
    newPassword.value = ''
    passwordSuccess.value = true
  } catch (e) {
    passwordError.value = extractErrorMessage(e, 'Failed to change password', {
      403: 'Current password is incorrect',
    })
  } finally {
    updatingPassword.value = false
  }
}

// -------------------------------------------------------------- Logout ---
const loggingOut = ref(false)

async function logout() {
  loggingOut.value = true
  try {
    await authApi.logout()
  } catch (e) {
    console.error('failed to logout', e)
  } finally {
    await refreshSession()
    authMode.value = 'login'
    loggingOut.value = false
  }
}
</script>

<template>
  <div class="profile-page">
    <NavBar :active="activeTab" />

    <main v-if="!currentUser" class="profile-main">
      <section class="profile-panel">
        <div class="profile-auth-toggle">
          <PillButton label="Log in" :active="authMode === 'login'" @click="authMode = 'login'" />
          <PillButton label="Register" :active="authMode === 'register'" @click="authMode = 'register'" />
        </div>

        <form v-if="authMode === 'login'" class="profile-form" @submit.prevent="submitLogin">
          <label class="profile-field">
            <span class="profile-label">Nickname</span>
            <input v-model="loginNickname" type="text" autocomplete="username" />
          </label>
          <label class="profile-field">
            <span class="profile-label">Password</span>
            <input v-model="loginPassword" type="password" autocomplete="current-password" />
          </label>
          <p v-if="loginError" class="profile-error">{{ loginError }}</p>
          <button type="submit" class="profile-submit" :disabled="loggingIn">Log in</button>
        </form>

        <form v-else class="profile-form" @submit.prevent="submitRegister">
          <label class="profile-field">
            <span class="profile-label">Nickname</span>
            <input v-model="registerNickname" type="text" autocomplete="username" />
          </label>
          <label class="profile-field">
            <span class="profile-label">Password</span>
            <input v-model="registerPassword" type="password" autocomplete="new-password" />
          </label>
          <label class="profile-field">
            <span class="profile-label">Date of birth</span>
            <input v-model="registerDateOfBirth" type="text" placeholder="YYYY-MM-DD" />
          </label>
          <p v-if="registerError" class="profile-error">{{ registerError }}</p>
          <button type="submit" class="profile-submit" :disabled="registering">Register</button>
        </form>
      </section>
    </main>

    <main v-else class="profile-dashboard">
      <section class="profile-top">
        <div class="profile-top__info">
          <div class="profile-top__name-row">
            <h1 class="profile-top__nickname">{{ currentUser.nickname }}</h1>
            <span v-if="isAdmin" class="profile-admin-badge">Admin</span>
          </div>

          <dl class="profile-details">
            <dt>Date of birth</dt>
            <dd>{{ formatDate(currentUser.dateOfBirth) }}</dd>
            <dt>Registered</dt>
            <dd>{{ formatDate(currentUser.regDate) }}</dd>
          </dl>

          <div class="profile-quicknav">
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

      <div class="profile-cards-grid">
        <div class="profile-panel">
          <h2 class="profile-panel-title">Change nickname</h2>
          <form class="profile-form" @submit.prevent="submitNicknameChange">
            <label class="profile-field">
              <span class="profile-label">New nickname</span>
              <input v-model="newNickname" type="text" autocomplete="username" />
            </label>
            <label class="profile-field">
              <span class="profile-label">Current password</span>
              <input v-model="nicknameCurrentPassword" type="password" autocomplete="current-password" />
            </label>
            <p v-if="nicknameError" class="profile-error">{{ nicknameError }}</p>
            <p v-if="nicknameSuccess" class="profile-success">Nickname updated.</p>
            <button type="submit" class="profile-submit" :disabled="updatingNickname">Save</button>
          </form>
        </div>

        <div class="profile-panel">
          <h2 class="profile-panel-title">Change password</h2>
          <form class="profile-form" @submit.prevent="submitPasswordChange">
            <label class="profile-field">
              <span class="profile-label">Current password</span>
              <input v-model="oldPassword" type="password" autocomplete="current-password" />
            </label>
            <label class="profile-field">
              <span class="profile-label">New password</span>
              <input v-model="newPassword" type="password" autocomplete="new-password" />
            </label>
            <p v-if="passwordError" class="profile-error">{{ passwordError }}</p>
            <p v-if="passwordSuccess" class="profile-success">Password updated.</p>
            <button type="submit" class="profile-submit" :disabled="updatingPassword">Save</button>
          </form>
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
  height: 100vh;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

/* centers the login/register card in the full remaining viewport (NavBar
   is its own row above .profile-page's flex column, so this already
   excludes it) - the card's own width cap lives on .profile-panel below,
   not here, so centering works regardless of viewport width */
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

/* same visual language as PillButton (border/radius/padding/weight match),
   but background is var(--color-bg) instead of var(--color-surface) - these
   sit on a .profile-top card that's already var(--color-surface), so
   PillButton's own default background would be invisible against it (same
   reason .profile-field input below uses --color-bg against the panel) */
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

/* two equal-width edit cards + a third row holding just the logout button,
   right-aligned under the password card - a grid (not flex) keeps that
   alignment exact regardless of either card's content */
.profile-cards-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px 24px;
}

.profile-logout-slot {
  /* without this, grid auto-placement drops this third item back into
     column 1 (under the nickname card) instead of column 2 (under the
     password card, the alignment this is meant to match) */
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

.profile-form {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

/* the edit cards are wide (two balanced columns) but the inputs themselves
   shouldn't stretch edge-to-edge - cap them to a readable width instead.
   Scoped to the edit cards only, the logged-out login/register form (inside
   the narrower .profile-main) is unaffected */
.profile-cards-grid .profile-form {
  max-width: 360px;
}

.profile-field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.profile-label {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text-muted);
}

.profile-field input {
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  background: var(--color-bg);
  color: var(--color-text);
  padding: 10px 14px;
  font: inherit;
}

.profile-error {
  margin: 0;
  color: var(--color-live);
  font-size: 14px;
}

.profile-success {
  margin: 0;
  color: var(--color-green);
  font-size: 14px;
}

.profile-submit {
  align-self: flex-start;
  border: none;
  border-radius: var(--radius);
  background: var(--color-primary);
  color: var(--color-primary-text);
  font: inherit;
  font-weight: 700;
  padding: 10px 28px;
  cursor: pointer;
}

.profile-submit:disabled {
  opacity: 0.5;
  cursor: not-allowed;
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
