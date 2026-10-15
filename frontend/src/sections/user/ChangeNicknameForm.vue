<!--
  @author Andrej Bližnák (xblizna00)
  @description Handles nickname changes and refreshes the current user data.
-->
<script setup lang="ts">
import { ref } from 'vue'
import { userApi } from './userApi'
import { extractErrorMessage } from '../../helpers/apiErrors'
import { refreshSession } from '../../data/session'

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
    // nickname is part of currentUser -> reload it so the whole UI shows the new one
    await refreshSession()
    newNickname.value = ''
    nicknameCurrentPassword.value = ''
    nicknameSuccess.value = true
  } 
  catch (e) {
    nicknameError.value = extractErrorMessage(e, 'Failed to change nickname', {
      403: 'Current password is incorrect',
      409: 'This nickname is already taken',
    })
  } 
  finally {
    updatingNickname.value = false
  }
}
</script>

<template>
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
</template>
