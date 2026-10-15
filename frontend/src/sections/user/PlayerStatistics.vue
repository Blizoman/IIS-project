<!--
  @author Andrej Bližnák (xblizna00)
  @description Displays the player statistics (score, tournaments, winrate, average score).
-->
<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{
  totalScore: number
  tournamentsPlayed: number
  // percentage 0..100, null when no match was finished yet
  winRate: number | null
}>()

// average score per tournament, 0 when no tournament was played, max 2 decimals
const avgScore = computed(() =>
  props.tournamentsPlayed === 0
    ? 0
    : Math.round((props.totalScore / props.tournamentsPlayed) * 100) / 100,
)

const winrate = computed(() => (props.winRate === null ? '—' : `${props.winRate}%`))
</script>

<template>
  <div class="player-stats">
    <div class="player-stat">
      <span class="player-stat__label">Total Score</span>
      <span class="player-stat__value">{{ totalScore }}</span>
    </div>
    <div class="player-stat">
      <span class="player-stat__label">Tournaments Played</span>
      <span class="player-stat__value">{{ tournamentsPlayed }}</span>
    </div>
    <div class="player-stat">
      <span class="player-stat__label">Winrate</span>
      <span class="player-stat__value">{{ winrate }}</span>
    </div>
    <div class="player-stat">
      <span class="player-stat__label">Avg. Score / Tournament</span>
      <span class="player-stat__value">{{ avgScore }}</span>
    </div>
  </div>
</template>

<style scoped>
/* Wraps to fewer columns on narrow screens instead of overflowing. */
.player-stats {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 16px 24px;
  align-items: center;
}

.player-stat {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.player-stat__label {
  color: var(--color-text-muted);
  font-size: 13px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.06em;
}

.player-stat__value {
  color: var(--color-text);
  font-size: 24px;
  font-weight: 800;
}
</style>
