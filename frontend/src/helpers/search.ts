/**
 * Simple case-insensitive substring match against any of the given fields -
 * e.g. searching by name or by type both work, whichever field contains it.
 */
export function matchesQuery(query: string, ...fields: string[]): boolean {
	const q = query.trim().toLowerCase()
	if (!q) return true
	return fields.some((f) => f.toLowerCase().includes(q))
}
