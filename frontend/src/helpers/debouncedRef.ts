import { ref, watch, type Ref } from 'vue'
import { debounce } from './debounce'

/** A ref that mirrors `source`, but only updates `ms` after `source` stops changing */
export function useDebounced<T>(source: Ref<T>, ms: number): Ref<T> {
	const result = ref(source.value) as Ref<T>

	watch(
		source,
		debounce((value: T) => {
			result.value = value
		}, ms),
	)

	return result
}
