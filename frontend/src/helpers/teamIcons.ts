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
 * Resolves the `<img src>` for a team's logo: logo number (0-9) is index of icon, anything
 * else (`null`, out of range) falls back to deterministic icon picked from `id`.
 */
export function teamLogoSrc(logo: number | null, id: string): string {
	return (logo !== null ? TEAM_ICONS[logo] : undefined) ?? fallbackTeamIcon(id)
}
