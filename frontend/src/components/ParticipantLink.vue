<!--
  @description Displays a participant name linked to a user profile or team details.
-->
<script setup lang="ts">
    defineProps<{
        // shown text
        name: string
        // solo participant -> link to user profile
        userId?: string | null
        // team participant -> link to team info
        teamId?: string | null
        // passed to team info page so it shows the team in that tournament
        tournamentId?: string
    }>()
</script>

<template>
    <!-- used when participant is USER -->
    <RouterLink v-if="userId" :to="{ name: 'userProfile', params: { userId } }" class="user-link">{{ name }}</RouterLink>
    <!-- used when participant is TEAM -->
    <RouterLink
        v-else-if="teamId"
        :to="{ name: 'teamInfo', params: { teamId }, query: { tournamentId } }"
        class="user-link"
    >{{ name }}</RouterLink>
    <!-- participant not known yet -->
    <span v-else>{{ name }}</span>
</template>
