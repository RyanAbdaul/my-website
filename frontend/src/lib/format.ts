import { locale, t } from './i18n'
import type { Course } from './types'

export const price = (amount: number | null | undefined, currency = 'EGP') =>
  amount == null ? '' : Number(amount) === 0 ? t('Free') : `${Number(amount).toLocaleString('en-US')} ${t(currency)}`

/** A course without a price of its own isn't free when it is in a paid path. */
export const isFree = (course: Course) => course.free ?? Number(course.price) === 0
export const coursePrice = (course: Course) => (Number(course.price) === 0 && !isFree(course) ? t('With its path') : price(course.price))

/** On the bill and in the admin panel, so a client's bill can be found. */
export const billNumber = (paymentId: string) => `RA-${paymentId.slice(0, 8).toUpperCase()}`

export function duration(totalMinutes: number | null | undefined) {
  if (!totalMinutes) return ''
  const hours = Math.floor(totalMinutes / 60)
  const minutes = totalMinutes % 60
  return [hours && t('{n}h', { n: hours }), minutes && t('{n}m', { n: minutes })].filter(Boolean).join(' ')
}

export const formatDate = (value: string | null | undefined) =>
  value ? new Intl.DateTimeFormat(locale.value, { dateStyle: 'medium' }).format(new Date(value)) : ''

export function readingMinutes(markdown: string) {
  return Math.max(1, Math.round(markdown.split(/\s+/).length / 220))
}

/** First paragraph of Markdown as plain text, for cards. */
export function excerpt(markdown: string, length = 180) {
  const text = markdown
    .replace(/```[\s\S]*?```/g, ' ')
    .replace(/!\[[^\]]*]\([^)]*\)/g, ' ')
    .replace(/\[([^\]]*)]\([^)]*\)/g, '$1')
    .replace(/[#>*_`~-]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
  return text.length > length ? `${text.slice(0, length).trimEnd()}…` : text
}

/** Turns a YouTube / Vimeo link into an embeddable player URL; null for anything else. */
export function embedUrl(link: string | null | undefined) {
  if (!link) return null
  const youtube = link.match(/(?:youtu\.be\/|[?&]v=|\/embed\/|\/shorts\/|\/live\/)([\w-]{11})/)?.[1]
  if (youtube) return `https://www.youtube-nocookie.com/embed/${youtube}?rel=0&modestbranding=1`
  const vimeo = link.match(/vimeo\.com\/(?:video\/)?(\d+)/)?.[1]
  if (vimeo) return `https://player.vimeo.com/video/${vimeo}`
  return null
}

export const isDirectVideo = (link: string | null | undefined) => !!link && /\.(mp4|webm|ogg|m3u8)(\?|$)/i.test(link)
