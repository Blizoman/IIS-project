<!--
    User search + table for editing members of a team, nothing is saved here:
    the page sends `pending` (add) and `removedIds` (remove) to backend on Confirm
-->

<script setup lang="ts">
    import { computed } from 'vue';
    import ListPanelGeneric from '../../components/ListPanelGeneric.vue';
    import TrashButton from '../../buttons/TrashButton.vue';
    import UserSearchPicker from '../user/UserSearchPicker.vue';
    import type { UserResponse } from '../user/bodyClasses';
    import type { TeamMemberResponse } from './bodyClasses';
    import { currentUser } from '../../data/session';
    import { formatDate } from '../../data/filters';

    // define props
    const props = defineProps<{
        // edit mode: id of the team
        teamId?: string
        // edit mode: members the team has now
        existingMembers: TeamMemberResponse[]
        // registered to a tournament -> members can't be changed
        inTournament: boolean
    }>()

    // member added in UI (added on backend after confirm)
    interface PendingMember {
        userId: string
        nickname: string
    }
    const pending = defineModel<PendingMember[]>('pending', { required: true })
    // existing members removed in UI
    const removedIds = defineModel<string[]>('removedIds', { required: true })

    // row of members table
    interface DisplayedMember extends PendingMember {
        isLeader: boolean
        // text in the "Joined" column
        joined: string
    }

    // members shown in member table (existing (minus removed) + pending)
    const displayedMembers = computed<DisplayedMember[]>(() => {
        const pendingRows = pending.value.map((m) => ({ ...m, isLeader: false, joined: 'Pending' }))
        // edit mode: first existing and then pending members
        if (props.teamId) {
            const existing = props.existingMembers
                .filter((m) => !removedIds.value.includes(m.userId))
                .map((m) => ({
                    userId: m.userId,
                    nickname: m.nickname,
                    isLeader: m.isLeader,
                    joined: m.isLeader ? 'Leader' : formatDate(m.joinedDate),
                }))
            return [...existing, ...pendingRows]
        }

        // create mode: first creator (leader) then pending members
        const creator = currentUser.value
        const rows: DisplayedMember[] = creator
            ? [{ userId: creator.id, nickname: creator.nickname, isLeader: true, joined: 'Leader' }]
            : []
        return [...rows, ...pendingRows]
    })

    // callback for remove button
    function removeMember(userId: string) {
        if (pending.value.some((m) => m.userId === userId)) {
            // remove member from pending add of members
            pending.value = pending.value.filter((m) => m.userId !== userId)
        } else {
            // remove member from real members (after confirm)
            removedIds.value = [...removedIds.value, userId]
        }
    }

    // callback for user search picker, adds picked user
    function addMember(user: UserResponse) {
        if (removedIds.value.includes(user.id)) {
            // remove member from pending removals
            removedIds.value = removedIds.value.filter((id) => id !== user.id)
        } else {
            // add member to pending add of members
            pending.value = [...pending.value, { userId: user.id, nickname: user.nickname }]
        }
    }
</script>

<template>
    <!-- USER SEARCH, hidden when members can't be changed -->
    <p v-if="inTournament" class="members-editor__locked">
        Team is registered to a tournament, members can't be changed
    </p>
    <UserSearchPicker
        v-else
        :excluded-user-ids="displayedMembers.map((m) => m.userId)"
        :team-id="teamId"
        placeholder="Search users to add"
        @add="addMember"
    />

    <!-- MEMBERS OF THE TEAM -->
    <ListPanelGeneric
        title="Members"
        :items="displayedMembers"
        :col-widths="['', '', '64px']"
        :row-hover="false"
    >
        <template #head>
            <th>Members</th>
            <th>Joined</th>
            <th></th>
        </template>
        <template #row="{ item }">
            <template v-if="item">
                <td class="members-editor__name">{{ item.nickname }}</td>
                <td>{{ item.joined }}</td>
                <td class="panel__action-cell">
                    <TrashButton
                        v-if="!item.isLeader && !inTournament"
                        :title="`Remove ${item.nickname}`"
                        @click="removeMember(item.userId)"
                    />
                </td>
            </template>
        </template>
    </ListPanelGeneric>
</template>

<style scoped>
td.members-editor__name {
    font-size: 28px;
}

.members-editor__locked {
    margin: 0;
    color: var(--color-text-muted);
}
</style>
