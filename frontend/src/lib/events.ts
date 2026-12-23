import { locale } from './i18n'
import type { SiteEvent } from './types'

const CAIRO = 'Africa/Cairo'
const shown = (iso: string, timeZone?: string) =>
  new Intl.DateTimeFormat(locale.value, { timeZone, weekday: 'long', day: 'numeric', month: 'long', hour: 'numeric', minute: '2-digit', hour12: true }).format(new Date(iso))

/** Events are announced on Cairo's clock, wherever the visitor is. */
export const cairoTime = (iso: string) => shown(iso, CAIRO)
/** The same moment on the visitor's own clock, or null when that is the same as in Cairo. */
export function localTime(iso: string) {
  const local = shown(iso)
  return local === cairoTime(iso) ? null : local
}

export const isOver = (event: SiteEvent) => new Date(event.endsAt).getTime() < Date.now()
export const isFull = (event: SiteEvent) => event.capacity != null && event.signups >= event.capacity

/** Opens Google Calendar with the event filled in, so a phone reminds the student by itself. */
export function calendarUrl(event: SiteEvent, page: string) {
  const stamp = (iso: string) => new Date(iso).toISOString().replace(/[-:]|\.\d{3}/g, '')
  const params = new URLSearchParams({ action: 'TEMPLATE', text: event.title, dates: `${stamp(event.startsAt)}/${stamp(event.endsAt)}`, details: page })
  return `https://calendar.google.com/calendar/render?${params}`
}
