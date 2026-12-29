import type { AccessSource, AdminCourse, CourseStatus, PaymentMethod, PaymentStatus } from './types'

const dateTime = new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' })
const date = new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'short', year: 'numeric' })

export const formatDateTime = (value: string | null | undefined) => (value ? dateTime.format(new Date(value)) : '—')
export const formatDate = (value: string | null | undefined) => (value ? date.format(new Date(value)) : '—')

export function timeAgo(value: string | null | undefined) {
  if (!value) return '—'
  const seconds = Math.round((Date.now() - new Date(value).getTime()) / 1000)
  if (seconds < 60) return 'just now'
  const minutes = Math.round(seconds / 60)
  if (minutes < 60) return `${minutes} min ago`
  const hours = Math.round(minutes / 60)
  if (hours < 24) return `${hours} h ago`
  const days = Math.round(hours / 24)
  return days < 30 ? `${days} d ago` : formatDate(value)
}

export function money(amount: number | null | undefined, currency = 'EGP') {
  if (amount == null) return '—'
  return `${Number(amount).toLocaleString('en-US', { maximumFractionDigits: 2 })} ${currency}`
}

/** A course price: 0 reads as "Free". */
export const price = (amount: number | null | undefined) => (Number(amount) === 0 ? 'Free' : money(amount))

/** A course without a price of its own isn't free when it is in a paid path. */
export const coursePrice = (course: Pick<AdminCourse, 'price' | 'free'>) => (Number(course.price) === 0 && course.free === false ? 'With its path' : price(course.price))

export function minutes(total: number | null | undefined) {
  if (!total) return '—'
  const h = Math.floor(total / 60)
  const m = total % 60
  return h ? `${h}h ${m ? `${m}m` : ''}`.trim() : `${m}m`
}

export const methodLabel: Record<PaymentMethod, string> = { INSTAPAY: 'InstaPay', VODAFONE_CASH: 'Vodafone Cash' }
export const statusLabel: Record<PaymentStatus, string> = {
  PENDING: 'Waiting for review',
  APPROVED: 'Approved',
  REJECTED: 'Rejected — refund due',
  REFUNDED: 'Refunded',
}
export const sourceLabel: Record<AccessSource, string> = {
  FREE: 'Free enrollment',
  PAYMENT: 'Paid',
  ADMIN_GRANT: 'Granted by you',
  ACCESS_CODE: 'Access code',
  PATH: 'With a path or package',
}
export const courseStatusLabel: Record<CourseStatus, string> = {
  DRAFT: 'Draft',
  COMING_SOON: 'Coming soon',
  ACTIVE: 'On sale',
  PAUSED: 'Paused',
  ON_HOLD: 'On hold',
  COMPLETED: 'Completed',
  ARCHIVED: 'Archived',
}

/** Opens a chat with a number saved as 010…, +2010… or with another country's code. */
export function whatsappLink(phone: string, text = '') {
  const digits = phone.replace(/\D/g, '').replace(/^00/, '')
  const international = phone.trim().startsWith('+') || digits.startsWith('20') ? digits : `20${digits.replace(/^0/, '')}`
  return `https://wa.me/${international}${text ? `?text=${encodeURIComponent(text)}` : ''}`
}
