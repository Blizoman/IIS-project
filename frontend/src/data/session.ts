import { computed, ref } from 'vue'
import axios from 'axios'
import { userApi } from '../sections/user/userApi'
import type { UserResponse } from '../sections/user/bodyClasses'

// Session truth lives in the backend's JSESSIONID cookie (Spring Security,
// see SecurityConfig.kt) - `api` already sends it on every request
// (withCredentials: true). This is just a client-side cache of `/user/me`,
// never a source of truth itself. No localStorage, no JWT, no manual cookie
// handling - refreshSession() is the only way this should ever change.
export const currentUser = ref<UserResponse | null>(null)

export const isAuthenticated = computed(() => currentUser.value !== null)
export const isAdmin = computed(() => currentUser.value?.isAdmin ?? false)

/**
 * Reloads `currentUser` from `GET /user/me`. No session cookie (never logged
 * in, expired, or just logged out) just means "not logged in" - that's the
 * normal logged-out case, not an application error, so this resolves to
 * `currentUser = null` quietly instead of throwing/logging.
 *
 * That case is a 403, not a 401: `/user/me` only requires `authenticated()`
 * (SecurityConfig.kt), no finer-grained ownership check that could also
 * produce a 403 for an already-logged-in user - so on THIS endpoint
 * specifically, 403 unambiguously means "no session". (Spring Security's
 * default unauthenticated entry point replies 403 here since the app
 * doesn't configure a custom one for 401 - confirmed by calling it with no
 * cookie at all.)
 */
export async function refreshSession(): Promise<void> {
	try {
		currentUser.value = await userApi.me()
	} catch (e) {
		if (axios.isAxiosError(e) && (e.response?.status === 401 || e.response?.status === 403)) {
			currentUser.value = null
			return
		}
		console.error('failed to refresh session', e)
		currentUser.value = null
	}
}
