/**
 * @description Generic debounce function that delays a call until the input stops changing.
 */
/** Delays calling `fn` until `ms` have passed since the last call */
export function debounce<T extends (...args: never[]) => void>(fn: T, ms: number): T {
	let timer: ReturnType<typeof setTimeout> | undefined

	return ((...args: never[]) => {
		clearTimeout(timer)
		timer = setTimeout(() => fn(...args), ms)
	}) as T
}
