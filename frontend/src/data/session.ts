/*
 * @description Manages the shared user session state and authentication status.
 */
import { computed, ref } from 'vue'
import axios from 'axios'
import { userApi } from '../sections/user/userApi'
import type { UserResponse } from '../sections/user/bodyClasses'

// Client-side user state; the backend session cookie is the source of truth.
export const currentUser = ref<UserResponse | null>(null)

// false until the first refreshSession() finishes - before that `currentUser` null means
// "not known yet", not "logged out"
export const sessionLoaded = ref(false)

export const isAuthenticated = computed(() => currentUser.value !== null)
export const isAdmin = computed(() => currentUser.value?.isAdmin ?? false)

// Reload the user; 401/403 from /user/me means no valid session.
export async function refreshSession(): Promise<void> {
	try {
		currentUser.value = await userApi.me()
	} 
	catch (e) {
		if (axios.isAxiosError(e) && (e.response?.status === 401 || e.response?.status === 403)) {
			currentUser.value = null
			return
		}
		console.error('failed to refresh session', e)
		currentUser.value = null
	}
	finally {
		sessionLoaded.value = true
	}
}
