<!--
  @author Andrej Bližnák (xblizna00)
  @description Handles user registration, input validation and session refresh.
-->
<script setup lang="ts">
import { ref } from 'vue'
import { userApi } from './userApi'
import { extractErrorMessage } from '../../helpers/apiErrors'
import { refreshSession } from '../../data/session'
import { ColumnMaxSize, ColumnMinSize } from '../../config/columnSizes'

const registerNickname = ref('')
const registerPassword = ref('')
const registerDateOfBirth = ref('')
const registerError = ref<string | null>(null)
const registering = ref(false)

const DATE_PATTERN = /^\d{4}-\d{2}-\d{2}$/

// mirrors RegisterUserRequest's backend validation (UserBodyClasses.kt:
// nickname, password without spaces, dateOfBirth in the past; sizes from config/columnSizes.ts)
function registerValidationError(): string | null {
  // constants for size of given name / pswrd
  const nicknameMin = ColumnMinSize.User.NICKNAME
  const nicknameMax = ColumnMaxSize.User.NICKNAME
  const passwordMin = ColumnMinSize.User.PASSWORD
  const passwordMax = ColumnMaxSize.User.PASSWORD

  const nickname = registerNickname.value.trim()

  if (nickname.length < nicknameMin || nickname.length > nicknameMax) {
    return `Nickname must be ${nicknameMin}-${nicknameMax} characters`
  }
  if (registerPassword.value.length < passwordMin || registerPassword.value.length > passwordMax) {
    return `Password must be ${passwordMin}-${passwordMax} characters`
  }
  if (registerPassword.value.includes(' ')) {
    return 'Password cannot contain spaces'
  }
  if (!DATE_PATTERN.test(registerDateOfBirth.value.trim())) {
    return 'Date of birth must be in format YYYY-MM-DD'
  }
  const date = new Date(`${registerDateOfBirth.value.trim()}T00:00:00`)
  if (Number.isNaN(date.getTime()) || date >= new Date()) {
    return 'Date of birth must be a valid date in the past'
  }
  return null
}

// Same as logging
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
  } 
  catch (e) {
    registerError.value = extractErrorMessage(e, 'Registration failed', {
      409: 'This nickname is already taken',
    })
  } 
  finally {
    registering.value = false
  }
}
</script>

<template>
  <form class="profile-form" @submit.prevent="submitRegister">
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
</template>
