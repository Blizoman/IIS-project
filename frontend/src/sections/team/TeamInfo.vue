<script setup lang="ts">
    import { ref, watch } from 'vue';
    import NavBar from '../../components/NavBar.vue';
    import ListPanelGeneric from '../../components/ListPanelGeneric.vue';
    import type { NavTab } from '../../data/nav';
    import { teamApi } from './teamApi';
    import type { TeamResponse } from './bodyClasses';
    import { teamMemberApi } from '../teammember/teamMemberApi';
    import type { TeamMemberResponse } from '../teammember/bodyClasses';

    // define prop to which team to show
    const props = defineProps<{
        teamId: string
    }>()

    // mark active teams as active tab on navbar
    const activeTab: NavTab = "teams"

    const team = ref<TeamResponse | null>(null)
    const members = ref<TeamMemberResponse[]>([])
    const error = ref<string | null>(null)

    // reload team + members whenever teamId changes
    watch(() => props.teamId, async (teamId) => {
        error.value = null
        try {
            // get team info
            [team.value, members.value] = await Promise.all([
                teamApi.getById(teamId),
                teamMemberApi.getAll(teamId),
            ])
        } catch (e) {
            console.error('failed to load team', e)
            error.value = 'Failed to load team'
        }
    }, { immediate: true })
</script>

<template>
    <div class="team-info-page">
        <!-- NAVBAR -->
        <NavBar :active="activeTab"></NavBar>

        <!-- SITE BODY -->
        <p v-if="error">{{ error }}</p>
        <main v-else class="team-info-main">
            <!-- LIST MEMBERS OF THE TEAM -->
            <ListPanelGeneric :title="team?.name" :items="members">
                <template #head>
                    <th>Members</th>
                </template>
                <template #row="{ item }">
                    <td class="team-info-member__name">
                        {{ item.nickname }}
                        <img
                            v-if="item.isLeader"
                            src="../../assets/crown.svg"
                            alt="Leader"
                            title="Leader"
                            class="team-info-member__crown"
                        />
                    </td>
                </template>
            </ListPanelGeneric>

            <!-- TEAM LOGO -->
            <section class="team-info-logo">
                <!-- backend sends raw base64 without the data: prefix -->
                <img
                    v-if="team?.logo"
                    :src="`data:image/png;base64,${team.logo}`"
                    :alt="team.name"
                    class="team-info-logo__img"
                />
                <img
                    v-else
                    src="../../assets/02_avatar_head.png"
                    alt="No logo"
                    class="team-info-logo__img"
                />
            </section>
        </main>
    </div>
</template>

<style scoped>
.team-info-page {
    min-height: 100vh;
    display: flex;
    flex-direction: column;
}

.team-info-main {
    flex: 1;
    display: grid;
    grid-template-columns: 1fr 1fr;
    align-items: start; /* panel only as tall as the member list */
    gap: 24px;
    padding: 32px 100px;
}

.team-info-main .team-info-member__name {
    font-size: 28px;
}

.team-info-member__crown {
    width: 28px;
    height: 28px;
    padding-bottom: 5px;
    vertical-align: middle;
}

.team-info-logo {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 16px;
}

.team-info-logo__img {
    width: 100%;
    max-width: 400px;
    aspect-ratio: 1;
    object-fit: contain;
}

</style>
