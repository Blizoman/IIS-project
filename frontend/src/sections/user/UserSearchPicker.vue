<!--
  @description Search box with a list of found users to pick from, used to add members or managers.
-->
<script setup lang="ts">
    import { computed, ref, watch } from 'vue';
    import { userApi } from './userApi';
    import type { UserResponse } from './bodyClasses';
    import { useDebounced } from '../../helpers/debouncedRef';
    import SearchBar from '../../components/SearchBar.vue';
    import AddButton from '../../buttons/AddButton.vue';

    // props for search picker
    const props = defineProps<{
        // users not offered in results (e.g. already members)
        excludedUserIds: string[]
        // placeholder for search picker
        placeholder?: string
        // existing team - backend leaves out its members (excludedUserIds then only holds unsaved ones)
        teamId?: string
    }>()

    // which user is selected
    const emit = defineEmits<{
        add: [user: UserResponse]
    }>()

    // what user types
    const query = ref('')
    const appliedQuery = useDebounced(query, 300)
    // what matches the query
    const results = ref<UserResponse[]>([])

    // clicked search result
    const selectedUser = ref<UserResponse | null>(null)
    // clear clicked search result when typing
    watch(query, () => {
        selectedUser.value = null
    })

    // search users (hide excluded ones)
    watch(appliedQuery, async (value) => {
        if (!value.trim()) {
            results.value = []
            return
        }
        try {
            // show every user which partially meets the search
            const page = await userApi.getAll({
                wantedNicknameQuery: value,
                ignoreMembersOfTeam: props.teamId,
            })
            results.value = page.content.filter((u) => !props.excludedUserIds.includes(u.id))

        } catch (e) {
            console.error('Failed to search users :(', e)
        }
    })

    // Highlight effect around matched part
    interface HighlightedResult {
        user: UserResponse
        before: string
        match: string
        after: string
    }

    // highlights matched part of nickname in search results
    const highlightedResults = computed<HighlightedResult[]>(() => {
        const q = appliedQuery.value.trim().toLowerCase()
        return results.value.map((user) => {
            const index = q ? user.nickname.toLowerCase().indexOf(q) : -1
            if (index === -1) return { user, before: user.nickname, match: '', after: '' }
            return {
                user,
                before: user.nickname.slice(0, index),
                match: user.nickname.slice(index, index + q.length),
                after: user.nickname.slice(index + q.length),
            }
        })
    })

    // callback for + button
    function addSelectedUser() {
        if (!selectedUser.value) return
        emit('add', selectedUser.value)
        selectedUser.value = null
        query.value = ''
        results.value = []
    }
</script>

<template>
    <div class="user-search">
        <div class="user-search__bar">
            <!-- SEARCHBAR -->
            <SearchBar v-model="query" :placeholder="placeholder ?? 'Search users'" />

            <!-- SEARCH RESULTS -->
            <ul v-if="highlightedResults.length" class="user-search__results">
                <li
                    v-for="r in highlightedResults"
                    :key="r.user.id"
                    class="user-search__row"
                    :class="{ 'user-search__row--selected': selectedUser?.id === r.user.id }"
                    @click="selectedUser = r.user"
                >
                    <span>{{ r.before }}</span
                    ><span class="user-search__match">{{ r.match }}</span
                    ><span>{{ r.after }}</span>
                </li>
            </ul>
        </div>

        <!-- ADD BUTTON -->
        <AddButton stretch :disabled="!selectedUser" @click="addSelectedUser" />
    </div>
</template>

<style scoped>
.user-search {
    display: flex;
    align-items: stretch;
    gap: 12px;
    /* fits SearchBar with 24px text, + button is square of this height */
    height: 52px;
}

/* bigger text in search bar (SearchBar is child component, needs :deep) */
.user-search__bar :deep(.search-bar) {
    font-size: 24px;
}

.user-search__bar {
    position: relative;
    flex: 1;
    min-width: 0;
    display: flex;
}

.user-search__results {
    position: absolute;
    top: calc(100% + 8px);
    left: 0;
    right: 0;
    z-index: 20;
    max-height: 480px;
    overflow-y: auto;
    list-style: none;
    margin: 0;
    padding: 6px;
    display: flex;
    flex-direction: column;
    gap: 4px;
    background: var(--color-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius);
    box-shadow: 0 12px 24px rgba(0, 0, 0, 0.35);
}

.user-search__row {
    padding: 8px 14px;
    font-size: 24px;
    border-radius: var(--radius);
    cursor: pointer;
}

.user-search__row:hover {
    background: var(--color-bg);
}

.user-search__row--selected {
    background: var(--color-primary);
    color: var(--color-primary-text);
}

.user-search__row.user-search__row--selected:hover {
    background: var(--color-primary);
    color: var(--color-primary-text);
}

.user-search__match {
    color: var(--color-primary);
    font-weight: 700;
}

.user-search__row--selected .user-search__match {
    color: inherit;
}
</style>
