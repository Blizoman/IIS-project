<script setup lang="ts">
import { ref } from 'vue'
import NavBar from '../components/NavBar.vue'
import PillButton from '../components/PillButton.vue'
import type { NavTab } from '../data/nav'
import { formatDate } from '../data/filters'
import { currentUser, isAdmin, refreshSession } from '../data/session'
import { authApi } from '../sections/user/authApi'
import { userApi } from '../sections/user/userApi'
import { extractErrorMessage } from '../helpers/apiErrors'

const activeTab: NavTab = 'profile'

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

    <main class="profile-main">
      <template v-if="!currentUser">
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
      </template>

      <template v-else>
        <section class="profile-panel">
          <h2 class="profile-panel-title">Profile</h2>
          <dl class="profile-details">
            <dt>Nickname</dt>
            <dd>
              {{ currentUser.nickname }}
              <span v-if="isAdmin" class="profile-admin-badge">Admin</span>
            </dd>
            <dt>Date of birth</dt>
            <dd>{{ formatDate(currentUser.dateOfBirth) }}</dd>
            <dt>Registered</dt>
            <dd>{{ formatDate(currentUser.regDate) }}</dd>
          </dl>
          <button type="button" class="profile-logout" :disabled="loggingOut" @click="logout">
            Log out
          </button>
        </section>

        <section class="profile-panel">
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
        </section>

        <section class="profile-panel">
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
        </section>
      </template>
    </main>
  </div>
</template>

<style scoped>
.profile-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.profile-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 24px;
  padding: 32px 100px;
  max-width: 480px;
}

.profile-panel {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 16px;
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
  font-size: 14px;
}

.profile-details dd {
  margin: 0;
  color: var(--color-text);
  font-weight: 600;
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
  .profile-main {
    padding: 24px;
    max-width: none;
  }
}
</style>
