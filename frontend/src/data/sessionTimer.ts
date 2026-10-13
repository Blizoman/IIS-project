import { ref, watch } from 'vue'
import axios, { type InternalAxiosRequestConfig } from 'axios'
import { api } from '../helpers/apiClient'
import { ApiUrls } from '../config/apiUrls'
import { currentUser, refreshSession } from './session'

// Backend logs user out after SESSION_TIMEOUT_MS without requests
// (`server.servlet.session.timeout` in application.properties - keep both in sync).
// Clicks don't count, only requests, so the frontend counts the same time itself
// and warns WARNING_BEFORE_MS before the end.
const SESSION_TIMEOUT_MS = 3 * 60 * 1000
const WARNING_BEFORE_MS = 30 * 1000

// GET endpoints that require login (SecurityConfig.kt) - only requests that surely
// touch the session restart the timer, public GETs might not
const AUTH_GET_URLS: string[] = [
	ApiUrls.User.ME,
	ApiUrls.User.GET_ALL,
	ApiUrls.Match.MINE,
	ApiUrls.Tournament.MINE_PARTICIPATED,
	ApiUrls.Tournament.MINE_CREATED,
]

// seconds until logout while warning is shown, null = no warning
export const sessionWarningSeconds = ref<number | null>(null)

// when backend session should expire
let expiresAt = Date.now() + SESSION_TIMEOUT_MS
let ticker: ReturnType<typeof setInterval> | null = null

// does this request restart backend timeout? (all non-GET endpoints require login)
function touchesSession(config?: InternalAxiosRequestConfig): boolean {
	if (!config) return false
	return config.method?.toLowerCase() !== 'get' || AUTH_GET_URLS.includes(config.url ?? '')
}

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

// callback for "Stay logged in" - any login-only request restarts backend timeout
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
watch(currentUser, (user) => {
	if (user) startTicker()
	else stopTicker()
}, { immediate: true })
