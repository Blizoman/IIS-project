/**
 * @description Turns API errors into messages that are shown to the user.
 */
import axios from 'axios'

/**
 * Turns a caught error from an API call into a user-facing message.
 *
 * `statusMessages` supplies friendly text for specific status codes the
 * backend returns with an EMPTY body (e.g. login's 401/403, register's 409 -
 * see AuthController.kt/UserController.kt, which just return a bare status).
 * A 400 validation error DOES have a body (`List<String>`, from
 * ApiExceptionHandler.kt) and is joined automatically when no matching
 * `statusMessages` entry is given. Anything else falls back to `fallback`.
 */
export function extractErrorMessage(
	e: unknown,
	fallback: string,
	statusMessages?: Record<number, string>,
): string {
	if (axios.isAxiosError(e)) {
		const status = e.response?.status
		if (status !== undefined && statusMessages?.[status]) return statusMessages[status]

		const data = e.response?.data
		if (Array.isArray(data) && data.every((d) => typeof d === 'string')) {
			return data.join('; ')
		}
	}
	return fallback
}
