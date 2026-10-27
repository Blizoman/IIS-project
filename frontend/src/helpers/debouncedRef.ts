/**
 * @description Provides a debounced reactive value for delayed updates.
 */
import { ref, watch, type Ref } from 'vue'
import { debounce } from './debounce'

// Update the result only after the source stops changing for the given delay.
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
