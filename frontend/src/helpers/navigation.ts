import { ref } from 'vue'
import type { NavTab } from '../data/nav'

// TEMPORARY: primitive in-memory tab switch (no URLs, no browser back/forward).
// Good enough to click around Home/Tournaments/Matches/Teams while the design
// settles. Replace with vue-router (proper paths, e.g. /tournaments/:id for
// detail pages) once that's decided - see CLAUDE.md discussion.
export const currentTab = ref<NavTab>('home')
