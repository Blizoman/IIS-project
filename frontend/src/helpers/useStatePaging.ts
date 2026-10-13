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
 * Backs a ListPanel with real backend pagination - one independent page cursor
 * per LIVE/FINISHED/UPCOMING tab (the backend filters/pages per `EventState`, see
 * `wantedState`/`state` query params). "see more" fetches the next real page for
 * whichever tab was active when clicked (ListPanel's `@see-more` already emits
 * it), instead of just revealing more rows of an already-fetched batch - that
 * was the bug: `ALL_PAGE_SIZE` silently truncated anything past the first 40
 * rows (e.g. matches has 327).
 *
 * Search, sort and filters are sent to the backend by `fetchPage` - this only merges the loaded
 * pages of all three tabs into one pool that grows via real requests.
 */
export function useStatePaging<T extends { id: string }>(
	fetchPage: (state: EventState, page: number) => Promise<StatePage<T>>,
) {
	const items: Ref<T[]> = ref([])
	// constant - ListPanel pages *through* items (its own pageIndex), it never grows
	// this; that's what keeps the panel's height fixed/legible no matter how many
	// pages have been loaded
	const visibleRows = ref(PAGE_SIZE)
	const nextPage = reactive<Record<EventState, number>>({ ONGOING: 0, NOT_STARTED: 0, FINISHED: 0 })
	const hasMore = reactive<Record<EventState, boolean>>({
		ONGOING: true,
		NOT_STARTED: true,
		FINISHED: true,
	})
	// same thing, keyed the way ListPanel (which speaks ListFilter, not EventState)
	// expects it - passed straight into its `hasMore` prop
	const hasMoreByFilter = computed<Record<ListFilter, boolean>>(() => {
		const result = {} as Record<ListFilter, boolean>
		STATES.forEach((state) => {
			result[STATE_TO_LIST_FILTER[state]] = hasMore[state]
		})
		return result
	})
	let loading = false
	// bumped on every loadInitial - a request started before the latest reload
	// (e.g. still loading all matches when "My Matches" was clicked) is ignored
	// when it finishes, otherwise it would merge stale rows into the new list
	let generation = 0

	function merge(rows: T[]) {
		const seen = new Set(items.value.map((r) => r.id))
		items.value.push(...rows.filter((r) => !seen.has(r.id)))
	}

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

	// called once per ListPanel "see more" click (which has already advanced its own
	// pageIndex) - fetches and appends that tab's next real backend page so the now
	// higher pageIndex has something to show instead of a blank padded page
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
