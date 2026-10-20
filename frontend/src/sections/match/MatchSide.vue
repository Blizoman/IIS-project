<script setup lang="ts">
    import { teamLogoSrc } from '../../helpers/teamIcons';
    import ParticipantLink from '../../components/ParticipantLink.vue';
    import type { MatchParticipantResponse } from './bodyClasses';

    // one side of the scoreboard: logo, name and DQ badge
    defineProps<{
        // null = participant not known yet
        side: MatchParticipantResponse | null
        disqualified: boolean
        tournamentId?: string
    }>()
</script>

<template>
    <div class="match-side" :class="{ 'match-side--dq': disqualified }">
        <img
            v-if="side"
            :src="teamLogoSrc(side.logo, side.participantId)"
            :alt="side.displayName"
            class="match-side__logo"
        />
        <!-- participant not known yet -->
        <div v-else class="match-side__logo match-side__logo--unknown">?</div>
        <ParticipantLink
            class="match-side__name"
            :name="side?.displayName ?? 'TBD'"
            :user-id="side?.userId"
            :team-id="side?.teamId"
            :tournament-id="tournamentId"
        />
        <span v-if="disqualified" class="match-side__dq">DISQUALIFIED</span>
    </div>
</template>

<style scoped>
.match-side {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 16px;
}

.match-side__logo {
    width: 100%;
    max-width: 200px;
    aspect-ratio: 1;
    object-fit: contain;
}

.match-side__logo--unknown {
    display: flex;
    align-items: center;
    justify-content: center;
    border: 3px dashed var(--color-border);
    border-radius: 50%;
    color: var(--color-text-muted);
    font-size: 72px;
    font-weight: 700;
}

.match-side__name {
    font-size: 28px;
    color: var(--color-text);
}

.match-side--dq .match-side__name {
    color: var(--color-live);
    text-decoration: line-through;
}

.match-side__dq {
    padding: 2px 12px;
    border: 1px solid var(--color-live);
    border-radius: 999px;
    color: var(--color-live);
    font-weight: 700;
    letter-spacing: 0.08em;
}
</style>
