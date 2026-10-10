<script setup lang="ts">
    import { ref, watch } from 'vue';
    import { formatDate } from '../../data/filters';
    import { participantApi } from './participantApi';
    import { tournamentApi } from '../tournament/tournamentApi';
    import type { TournamentResponse } from '../tournament/bodyClasses';
    import PillButton from '../../components/PillButton.vue';

    // props for the team leader to register the team to a tournament
    const props = defineProps<{
        // team ID of which team to register
        teamId: string
        // exact member count, only matching tournaments are offered
        memberCount: number
        // tournament the team already joined, null = not joined yet
        joinedTournament: TournamentResponse | null
    }>()

    // return what tournament it joined
    const emit = defineEmits<{
        joined: [tournament: TournamentResponse]
    }>()

    // helper variables
    const joinableTournaments = ref<TournamentResponse[]>([])
    const pickedTournamentId = ref('')
    const joining = ref(false)

    // load tournaments the team can join, when member count changes
    watch(() => [props.memberCount, props.joinedTournament] as const, async ([memberCount, joined]) => {
        if (joined) return
        try {
            // get all tournaments which didnt start
            const page = await tournamentApi.getAll({
                wantedState: 'NOT_STARTED',
                wantedParticipantType: 'TEAM',
                size: 100,
            })
            // filter only approved tournaments
            joinableTournaments.value = page.content.filter((t) =>
                t.approvedState === 'APPROVED' && t.peopleInTeam === memberCount
            )
            // preselect first tournament in the list
            pickedTournamentId.value = joinableTournaments.value[0]?.id ?? ''

        } catch (e) {
            console.error('Failed to load tournaments :(', e)
        }
    }, { immediate: true })


    // callback function for joining tournament
    async function submit() {
        // find the picked tournament
        const picked = joinableTournaments.value.find((t) => t.id === pickedTournamentId.value)
        if (!picked) return

        // try to join
        joining.value = true
        try {
            await participantApi.add(picked.id, { teamId: props.teamId })
            emit('joined', picked)

        } catch (e) {
            console.error('failed to join tournament', e)
            alert('ERROR: Failed to join tournament!')

        } finally {
            joining.value = false
        }
    }
</script>

<template>
    <form class="join-tournament" @submit.prevent="submit">
        <!-- FORM HEADER -->
        <div class="join-tournament__header">
            <span class="join-tournament__header-accent" />
            <h2 class="join-tournament__title">Join tournament</h2>
        </div>

        <!-- FORM BODY -->
        <div class="join-tournament__body">
            <!-- ALREADY JOINED -->
            <p v-if="joinedTournament" class="join-tournament__text">
                Joined in
                <RouterLink
                    :to="{ name: 'tournamentInfo', params: { tournamentId: joinedTournament.id } }"
                    class="join-tournament__link"
                >
                    {{ joinedTournament.title }}
                </RouterLink>
            </p>
            <!-- NO AVAILABLE TOURNAMENTS IN THIS MEMBER COUNT -->
            <p v-else-if="!joinableTournaments.length" class="join-tournament__text">
                No tournament for teams of {{ memberCount }} is open right now
            </p>
            <!-- AVAILABLE TOURNAMENTS -->
            <template v-else>
                <label class="join-tournament__field">
                    <span>Tournament</span>
                    <select v-model="pickedTournamentId" required>
                        <option v-for="t in joinableTournaments" :key="t.id" :value="t.id">
                            {{ t.title }} ({{ t.sport }}, {{ formatDate(t.startDate) }})
                        </option>
                    </select>
                </label>
                <PillButton
                    label="Join"
                    active
                    class="join-tournament__submit"
                    :disabled="joining || !pickedTournamentId"
                    @click="submit"
                />
            </template>
        </div>
    </form>
</template>

<style scoped>
.join-tournament {
    width: 100%;
    background: var(--color-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius);
    overflow: hidden;
}

.join-tournament__header {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 14px 16px;
    background: var(--color-nav-bg);
}

.join-tournament__header-accent {
    width: 4px;
    height: 16px;
    border-radius: 2px;
    background: var(--color-primary);
}

.join-tournament__title {
    margin: 0;
    font-size: 20px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    color: var(--color-text);
}

.join-tournament__body {
    display: flex;
    flex-wrap: wrap;
    align-items: flex-end;
    gap: 16px;
    padding: 12px 24px 20px 24px;
}

.join-tournament__field {
    display: flex;
    flex-direction: column;
    gap: 10px;
    flex: 1;
    min-width: 140px;
    color: var(--color-text-muted);
    font-weight: 600;
}

.join-tournament__field span {
    font-size: 22px;
}

.join-tournament__field select {
    padding: 10px 12px;
    border: 1px solid var(--color-border);
    border-radius: var(--radius);
    background: var(--color-bg);
    color: var(--color-text);
    font: inherit;
    font-size: 18px;
}

.join-tournament__body .join-tournament__submit {
    padding: 10px 28px;
    font-size: 18px;
}

.join-tournament__text {
    margin: 0;
    font-size: 18px;
    color: var(--color-text-muted);
}

.join-tournament__link {
    color: var(--color-primary);
    font-weight: 700;
}
</style>
