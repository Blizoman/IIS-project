<script setup lang="ts">
import axios from 'axios'
import { onMounted, ref } from 'vue'

const pingResponse = ref('')

onMounted(async () => {
  const response = await axios.get('http://localhost:8080/api/ping', { withCredentials: true })
  pingResponse.value = response.data
})
</script>

<template>
  <p>Backend says: {{ pingResponse }}</p>
</template>
