<script setup lang="ts">
import SessionWarningToast from './components/SessionWarningToast.vue'
</script>

<template>
  <RouterView />
  <SessionWarningToast />
</template>
