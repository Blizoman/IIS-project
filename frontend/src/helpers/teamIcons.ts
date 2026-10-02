import icon1 from '../assets/03_team_banici.png'
import icon2 from '../assets/04_team_tercovnici.png'
import icon3 from '../assets/05_team_bull.png'
import icon4 from '../assets/06_team_lion.png'
import icon5 from '../assets/07_team_krompac_erb.png'
import icon6 from '../assets/08_team_koruna_lopty.png'
import icon7 from '../assets/09_team_sipka_pohar.png'
import icon8 from '../assets/10_team_maskot.png'
import icon9 from '../assets/11_team_kladivo_lopta.png'
import icon10 from '../assets/12_team_flame_skull.png'

const TEAM_ICONS = [icon1, icon2, icon3, icon4, icon5, icon6, icon7, icon8, icon9, icon10]

// the seeder stamps this exact 1x1 red-pixel PNG onto every team that has no real
// uploaded logo (confirmed in DB: 177/345 teams share this identical base64 value)
// - visually a solid red dot, not an actual logo, so it's treated the same as
// `logo === null` below instead of being rendered as-is
const SEED_PLACEHOLDER_LOGO =
	'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAIAAACQd1PeAAAADElEQVR42mP4z8AAAAMBAQD3A0FDAAAAAElFTkSuQmCC'

/**
 * Deterministically picks one of the placeholder team icons from `id` - same team
 * always gets the same icon (stable across reloads), different teams land on
 * different icons without needing a real uploaded logo.
 */
function fallbackTeamIcon(id: string): string {
	let hash = 0
	for (let i = 0; i < id.length; i++) hash = (hash * 31 + id.charCodeAt(i)) | 0

	return TEAM_ICONS[Math.abs(hash) % TEAM_ICONS.length]
}

/**
 * Resolves the `<img src>` for a team's logo: a real uploaded logo if there is
 * one, otherwise a deterministic fallback icon (also used for the seed's dummy
 * red-pixel placeholder, which isn't a real logo either).
 */
export function teamLogoSrc(logo: string | null, id: string): string {
	if (!logo || logo === SEED_PLACEHOLDER_LOGO) return fallbackTeamIcon(id)

	// backend returns bare base64 (no `data:` prefix) for seeded logos - wrap it so
	// <img> can actually render it; real uploads that already include the prefix
	// are left untouched
	return logo.startsWith('data:') ? logo : `data:image/png;base64,${logo}`
}
