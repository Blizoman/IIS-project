/**
 * @description Runs button actions with confirm dialog, busy flag and error alert.
 */
import { ref } from 'vue'
import { extractErrorMessage } from './apiErrors'

/**
 * Runs button actions (API calls) with the same handling everywhere:
 * optional confirm dialog, `busy` flag against double clicks, error alert.
 */
export function useAction() {
	// is some action running? (prevent double clicks)
	const busy = ref(false)

	/** Returns true when the action succeeded (false when cancelled in confirm dialog or failed). */
	async function run(
		action: () => Promise<unknown>,
		failMessage: string,
		confirmMessage?: string,
	): Promise<boolean> {
		if (confirmMessage && !confirm(confirmMessage)) return false
		busy.value = true
		try {
			await action()
			return true
		} catch (e) {
			console.error(failMessage, e)
			// backend 400 carries the reason (e.g. "Only allowed before tournament start")
			alert(extractErrorMessage(e, failMessage))
			return false
		} finally {
			busy.value = false
		}
	}

	return { busy, run }
}
