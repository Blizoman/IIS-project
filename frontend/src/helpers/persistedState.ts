import { reactive, ref, watch, type Ref } from 'vue'

// Page state (filters, search, tabs) kept in sessionStorage - survives navigating to a detail page
// and back, and a refresh, but not closing the browser tab. Storage may be unavailable -> plain state.

function load<T>(key: string): T | undefined {
	try {
		const raw = sessionStorage.getItem(`state:${key}`)
		return raw === null ? undefined : (JSON.parse(raw) as T)
	} catch {
		return undefined
	}
}

function save(key: string, value: unknown) {
	try {
		sessionStorage.setItem(`state:${key}`, JSON.stringify(value))
	} catch {
		// ignore, state just won't be remembered
	}
}

/** `ref` that remembers its value under `key` */
export function persistedRef<T>(key: string, initial: T): Ref<T> {
	const state = ref(load<T>(key) ?? initial) as Ref<T>
	watch(state, (v) => save(key, v))
	return state
}

/** `reactive` object (e.g. filter) that remembers its fields under `key` */
export function persistedReactive<T extends object>(key: string, initial: T): T {
	const state = reactive({ ...initial, ...load<Partial<T>>(key) }) as T
	watch(state, (v) => save(key, v), { deep: true })
	return state
}
