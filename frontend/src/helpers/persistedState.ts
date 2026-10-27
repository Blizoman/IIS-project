/**
 * @description Persists reactive page state in sessionStorage across navigation and refreshes.
 */
import { reactive, ref, watch, type Ref } from 'vue'

// Read stored state, falling back when storage is unavailable or invalid.
function load<T>(key: string): T | undefined {
	try {
		const raw = sessionStorage.getItem(`state:${key}`)
		return raw === null ? undefined : (JSON.parse(raw) as T)
	} 
	catch {
		return undefined
	}
}

// Persist state when storage is available.
function save(key: string, value: unknown) {
	try {
		sessionStorage.setItem(`state:${key}`, JSON.stringify(value))
	} 
	catch {
		// ignore, state just won't be remembered
	}
}

// Create a ref that saves its value whenever it changes.
export function persistedRef<T>(key: string, initial: T): Ref<T> {
	const state = ref(load<T>(key) ?? initial) as Ref<T>
	watch(state, (v) => save(key, v))
	return state
}

// Create a reactive object and persist changes to its properties.
export function persistedReactive<T extends object>(key: string, initial: T): T {
	const state = reactive({ ...initial, ...load<Partial<T>>(key) }) as T
	watch(state, (v) => save(key, v), { deep: true })
	return state
}
