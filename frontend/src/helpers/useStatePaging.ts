/**
 * @description Manages independent backend pagination for LIVE, UPCOMING and FINISHED lists.
 */
import { computed, reactive, ref, type Ref } from 'vue'
import type { EventState } from '../states/eventState'
import type { ListFilter } from '../data/filters'

const STATES: EventState[] = ['ONGOING', 'NOT_STARTED', 'FINISHED']

export const LIST_FILTER_TO_STATE: Record<ListFilter, EventState> = {
	LIVE: 'ONGOING',
	UPCOMING: 'NOT_STARTED',
	FINISHED: 'FINISHED',
}

const STATE_TO_LIST_FILTER: Record<EventState, ListFilter> = {
	ONGOING: 'LIVE',
	NOT_STARTED: 'UPCOMING',
	FINISHED: 'FINISHED',
}

export const PAGE_SIZE = 20

export interface StatePage<T> {
	rows: T[]
	hasMore: boolean
}

/**
 * Loads paginated data separately for each event state.
 * Reuses the provided fetchPage function and ignores outdated responses.
 */
export function useStatePaging<T extends { id: string }>(
	fetchPage: (state: EventState, page: number) => Promise<StatePage<T>>,
) {
	const items: Ref<T[]> = ref([])
	// Fixed number of visible rows per ListPanel page
	const visibleRows = ref(PAGE_SIZE)
	const nextPage = reactive<Record<EventState, number>>({
		ONGOING: 0,
		NOT_STARTED: 0,
		FINISHED: 0,
	})
	const hasMore = reactive<Record<EventState, boolean>>({
		ONGOING: true,
		NOT_STARTED: true,
		FINISHED: true,
	})

	// Convert backend state keys to the filter names used by ListPanel.
	const hasMoreByFilter = computed<Record<ListFilter, boolean>>(() => {
		const result = {} as Record<ListFilter, boolean>
		STATES.forEach((state) => {
			result[STATE_TO_LIST_FILTER[state]] = hasMore[state]
		})
		return result
	})
	let loading = false
	// Ignore responses from requests started before the latest reload
	let generation = 0

	// Append new rows without duplicating existing IDs.
	function merge(rows: T[]) {
		const seen = new Set(items.value.map((r) => r.id))
		items.value.push(...rows.filter((r) => !seen.has(r.id)))
	}

	// Reset the list and load page 0 for all event states in parallel.
	async function loadInitial() {
		const current = ++generation
		items.value = []
		loading = false
		const batches = await Promise.all(STATES.map((state) => fetchPage(state, 0)))
		if (current !== generation) return
		STATES.forEach((state, i) => {
			merge(batches[i].rows)
			hasMore[state] = batches[i].hasMore
			nextPage[state] = 1
		})
	}

	// Fetch the next backend page only when the selected tab needs more rows.
	async function seeMore(filter: ListFilter) {
		const state = LIST_FILTER_TO_STATE[filter]
		if (!hasMore[state] || loading) return

		const current = generation
		loading = true
		try {
			const batch = await fetchPage(state, nextPage[state])
			if (current !== generation) return
			merge(batch.rows)
			hasMore[state] = batch.hasMore
			nextPage[state]++
		} catch (e) {
			console.error('failed to load more items', e)
		} finally {
			if (current === generation) loading = false
		}
	}

	return { items, visibleRows, hasMore: hasMoreByFilter, loadInitial, seeMore }
}
