/**
 * @description Shares the My Matches/My Teams filter and synchronizes it with the URL and session.
 */
import { watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { persistedRef } from './persistedState'
import { isAuthenticated, sessionLoaded } from '../data/session'

// "My ..." toggle shared by Matches / Teams pages (Tournaments has its own 3-way `scope`).
// Remembered in sessionStorage under `<key>.mine`, only possible while logged in.
export function useMineToggle(key: string) {
  const router = useRouter()
  const route = useRoute()

  // URL filter takes priority; My mode requires authentication.
  const mineOnly = persistedRef(`${key}.mine`, false)
  // link with ?mine=true wins over the remembered value; logged out can't have "mine"
  if (route.query.mine === 'true') mineOnly.value = true
  if (!isAuthenticated.value) mineOnly.value = false

  // callback for the "My ..." button
  function toggleMineOnly() {
    if (!isAuthenticated.value) return
    mineOnly.value = !mineOnly.value
  }

  // Update the URL only after the initial session check is complete.
  function writeUrl(mine: boolean) {
    if (!sessionLoaded.value || (route.query.mine === 'true') === mine) return
    router.replace({ query: { ...route.query, mine: mine ? 'true' : undefined } })
  }
  watch(mineOnly, writeUrl, { immediate: true })

  // Sync the filter when the URL or authentication state changes.
  watch([() => route.query.mine, isAuthenticated, sessionLoaded], () => {
    if (!sessionLoaded.value) return
    mineOnly.value = isAuthenticated.value && route.query.mine === 'true'
  })

  return { mineOnly, toggleMineOnly }
}
