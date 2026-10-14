<!--
  @author Andrej Bližnák (xblizna00)
  @description Handles user login and refreshes the session after authentication.
-->
<script setup lang="ts">
import { ref } from 'vue'
import { authApi } from './authApi'
import { extractErrorMessage } from '../../helpers/apiErrors'
import { refreshSession } from '../../data/session'

const loginNickname = ref('')
const loginPassword = ref('')
const loginError = ref<string | null>(null)
const loggingIn = ref(false)

async function submitLogin() {
  loginError.value = null
  loggingIn.value = true
  try {
    await authApi.login({ 
        nickname: loginNickname.value, 
        password: loginPassword.value 
    })
    await refreshSession()
    loginPassword.value = ''
  } 
  catch (e) {
    loginError.value = extractErrorMessage(e, 'Login failed', {
      401: 'Incorrect nickname or password',
      403: 'This account has been deactivated',
    })
  } 
  finally {
    loggingIn.value = false
  }
}
</script>

<template>
  <form class="profile-form" @submit.prevent="submitLogin">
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
</template>
