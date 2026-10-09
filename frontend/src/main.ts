import { createApp } from 'vue'
import './style.css'
import App from './App.vue'
import { router } from './router'
import { refreshSession } from './data/session'

// fire-and-forget: the app renders immediately, the logged-in UI (NavBar,
// ProfilePage, ...) just updates reactively once this resolves
refreshSession()

createApp(App).use(router).mount('#app')
