/**
 * @description Tracks the 15 minute inactivity timeout, shows a warning before it and redirects to login when the session ends.
 */
import { ref, watch } from 'vue'
import axios, { type InternalAxiosRequestConfig } from 'axios'
import { api } from '../helpers/apiClient'
import { ApiUrls } from '../config/apiUrls'
import { currentUser, refreshSession } from './session'
import { router } from '../router'

// in how many ms user will be logged out
const SESSION_TIMEOUT_MS = 15 * 60 * 1000
// how many ms before logging out will user be warned
const WARNING_BEFORE_MS = 60 * 1000

// GET endpoints which require login (reset session timer)
const AUTH_GET_URLS: string[] = [
	ApiUrls.User.ME,
	ApiUrls.User.GET_ALL,
	ApiUrls.Match.MINE,
	ApiUrls.Tournament.MINE_PARTICIPATED,
	ApiUrls.Tournament.MINE_CREATED,
]

// seconds until logout while warning is shown
export const sessionWarningSeconds = ref<number | null>(null)

// when backend session should expire
let expiresAt = Date.now() + SESSION_TIMEOUT_MS
let ticker: ReturnType<typeof setInterval> | null = null

// does this request restart backend timeout? (all non-GET + AUTH_GET_URLS)
function touchesSession(config?: InternalAxiosRequestConfig): boolean {
	if (!config) return false
	return config.method?.toLowerCase() !== 'get' || AUTH_GET_URLS.includes(config.url ?? '')
}

// restarts the session timer in fe
function resetTimer() {
	expiresAt = Date.now() + SESSION_TIMEOUT_MS
	sessionWarningSeconds.value = null
}

// runs every second while logged in
async function tick() {
	const left = expiresAt - Date.now()
	if (left <= 0) {
		// time is up - ask backend, logs out in UI if session is really gone
		stopTicker()
		await refreshSession()
		return
	}
	sessionWarningSeconds.value = left <= WARNING_BEFORE_MS ? Math.ceil(left / 1000) : null
}

function startTicker() {
	if (!ticker) ticker = setInterval(tick, 1000)
}

function stopTicker() {
	if (ticker) clearInterval(ticker)
	ticker = null
	sessionWarningSeconds.value = null
}

// callback for "Stay logged in"
export async function stayLoggedIn() {
	await refreshSession()
}

// restart timer on every request that reached the session
// (401/403 can mean there is no session anymore, so those don't count)
api.interceptors.response.use(
	(response) => {
		if (touchesSession(response.config)) resetTimer()
		return response
	},
	(error) => {
		const status = axios.isAxiosError(error) ? error.response?.status : undefined
		if (status && status !== 401 && status !== 403 && touchesSession(error.config)) resetTimer()
		return Promise.reject(error)
	},
)

// timer runs only while logged in
watch(
	currentUser,
	(user, oldUser) => {
		if (user) startTicker()
		else stopTicker()
		if (!user && oldUser && router.currentRoute.value.name !== 'profile')
			router.push({ name: 'profile' })
	},
	{ immediate: true },
)
