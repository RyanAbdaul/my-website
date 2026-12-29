import { computed, ref, watch } from 'vue'
import { api } from './api'
import { authToken, isSignedIn } from './auth'
import { plainTitle } from './duel'
import { key, lang, t } from './i18n'
import type { NewsItem, NewsKind } from './types'

/** What happened to the student: reviews and payments. Asked for when the page opens, when they come back to it, and every minute. */
const EVERY = 60_000
export const news = ref<NewsItem[]>([])
export const unread = ref(0)
/** Something that came in while the site was open. */
export const fresh = ref<NewsItem | null>(null)

const TEXT: Record<NewsKind, string> = {
  ANSWER_APPROVED: key('Your answer to “{subject}” was approved. Go and see the hit!'),
  ANSWER_NEEDS_WORK: key('Your answer to “{subject}” needs a little more work.'),
  PROJECT_APPROVED: key('Your project “{subject}” was approved. Come and see its boss fall!'),
  PROJECT_NEEDS_WORK: key('Your project “{subject}” needs a little more work.'),
  PAYMENT_APPROVED: key('Your payment arrived. “{subject}” is open!'),
  PAYMENT_REJECTED: key('Your payment for “{subject}” wasn\'t accepted.'),
  PAYMENT_REFUNDED: key('Your money for “{subject}” was sent back.'),
}
export const isGood = (item: NewsItem) => item.kind === 'ANSWER_APPROVED' || item.kind === 'PROJECT_APPROVED' || item.kind === 'PAYMENT_APPROVED'
export const newsText = (item: NewsItem) => t(TEXT[item.kind], { subject: plainTitle(item.subject) })

let known: Set<string> | null = null
export async function loadNews() {
  const token = authToken.value
  if (!token) return
  const found = await api<{ unread: number; items: NewsItem[] }>('/news/me').catch(() => null)
  // They may have signed out in the meantime.
  if (!found || authToken.value !== token) return
  news.value = found.items
  unread.value = found.unread
  const latest = found.items.find((item) => !item.read && known && !known.has(item.id))
  known = new Set(found.items.map((item) => item.id))
  if (latest) fresh.value = latest
}
export async function readNews() {
  if (!unread.value) return
  unread.value = 0
  await api('/news/me/read', { method: 'POST' }).catch(() => undefined)
}

const look = () => document.visibilityState === 'visible' && void loadNews()
watch([isSignedIn, computed(() => lang.value)], ([signedIn], before) => {
  if (!before || signedIn !== before[0]) {
    news.value = []
    unread.value = 0
    fresh.value = null
    known = null
  }
  if (signedIn) void loadNews()
}, { immediate: true })
document.addEventListener('visibilitychange', look)
setInterval(look, EVERY)
