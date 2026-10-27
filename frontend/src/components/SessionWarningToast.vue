<!--
  Toast shown shortly before the session expires from inactivity,
  with a countdown and a "Stay logged in" button.
  -->

<script setup lang="ts">
    import { sessionWarningSeconds, stayLoggedIn } from '../data/sessionTimer';
</script>

<template>
    <!-- LOGOUT WARNING, shown on any page shortly before session expires -->
    <div v-if="sessionWarningSeconds !== null" class="session-toast" role="alert">
        <!-- Warning text -->
        <span class="session-toast__text">
            You will be logged out in {{ sessionWarningSeconds }} s due to inactivity.
        </span>
        <!-- Button to stay loged in -->
        <button type="button" class="session-toast__stay" @click="stayLoggedIn">
            Stay logged in
        </button>
    </div>
</template>

<style scoped>
.session-toast {
    position: fixed;
    top: 24px;
    left: 50%;
    transform: translateX(-50%);
    z-index: 100;
    display: flex;
    align-items: center;
    gap: 16px;
    padding: 14px 20px;
    background: var(--color-surface);
    border: 1px solid var(--color-live);
    border-radius: var(--radius);
    box-shadow: 0 12px 24px rgba(0, 0, 0, 0.35);
    color: var(--color-text);
    font-size: 18px;
}

.session-toast__text {
    font-weight: 600;
}

.session-toast__stay {
    border: none;
    border-radius: var(--radius);
    padding: 8px 20px;
    background: var(--color-primary);
    color: var(--color-primary-text);
    font: inherit;
    font-weight: 700;
    cursor: pointer;
}
</style>
