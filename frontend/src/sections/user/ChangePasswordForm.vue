<!--
  @author Andrej Bližnák (xblizna00)
  @description Handles password changes and displays success or error feedback.
-->
<script setup lang="ts">
import { ref } from 'vue'
import { userApi } from './userApi'
import { extractErrorMessage } from '../../helpers/apiErrors'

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
  } 
  catch (e) {
    passwordError.value = extractErrorMessage(e, 'Failed to change password', {
      403: 'Current password is incorrect',
    })
  } 
  finally {
    updatingPassword.value = false
  }
}
</script>

<template>
  <form class="profile-form" @submit.prevent="submitPasswordChange">
    <label class="profile-field">
      <span class="profile-label">New password</span>
      <input v-model="newPassword" type="password" autocomplete="new-password" />
    </label>
    <label class="profile-field">
      <span class="profile-label">Current password</span>
      <input v-model="oldPassword" type="password" autocomplete="current-password" />
    </label>
    <p v-if="passwordError" class="profile-error">{{ passwordError }}</p>
    <p v-if="passwordSuccess" class="profile-success">Password updated.</p>
    <button type="submit" class="profile-submit" :disabled="updatingPassword">Save</button>
  </form>
</template>
