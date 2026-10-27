/**
 * @description Formats, parses and converts the hand-typed "YYYY-MM-DD HH:mm" date text used in forms.
 */
// dates are typed by hand (instead of the native datetime-local picker) as "YYYY-MM-DD HH:mm"
export const DATE_TIME_FORMAT = 'YYYY-MM-DD HH:mm'
const DATE_TIME_PATTERN = /^\d{4}-\d{2}-\d{2} \d{2}:\d{2}$/

// Date -> "YYYY-MM-DD HH:mm" (local time)
export function toDateTimeText(date: Date): string {
  const pad = (n: number) => n.toString().padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

// parses the "YYYY-MM-DD HH:mm" text, or null if it doesn't match that shape
export function parseDateTimeText(value: string): Date | null {
  const trimmed = value.trim()
  if (!DATE_TIME_PATTERN.test(trimmed)) return null
  const date = new Date(trimmed.replace(' ', 'T'))
  return Number.isNaN(date.getTime()) ? null : date
}

// "YYYY-MM-DD HH:mm" -> what the backend's LocalDateTime expects, call only after the text parsed cleanly
export function toBackendDateTime(value: string): string {
  return `${value.trim().replace(' ', 'T')}:00`
}
