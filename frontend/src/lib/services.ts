import { price } from './format'
import { inLanguage, key, t } from './i18n'
import { SERVICE_ITEMS, type ItemName, type ServiceItem } from './sprites'
import type { Bill, ClientProject, ExtraGroup, ExtraOffer, PriceLine, PricePeriod, ServiceKind, ServiceOffers, ServicePackage, ServicePayment } from './types'

/**
 * The Services page: how it is organised, and what a choice costs. Ready-made services and extras come from the server
 * in both languages, because they are edited in the admin panel.
 */

export type ServiceArea = 'WEBSITE' | 'BUSINESS' | 'HOST' | 'CODE'
/** The boxes on the page. `kinds` are the fixed choices inside, next to the ready-made ones. */
export const SERVICE_AREAS: { id: ServiceArea; item: ItemName; title: string; text: string; kinds: ServiceKind[] }[] = [
  { id: 'WEBSITE', item: 'web', title: key('I want a website'), text: key('A store, a personal site, an educational centre, or your own idea.'), kinds: ['WEBSITE_HANDOVER'] },
  { id: 'BUSINESS', item: 'trophy', title: key('I want work to be easier'), text: key('See all your customers and job applicants in one place, and let programs do what you repeat every day.'), kinds: [] },
  { id: 'HOST', item: 'cloud', title: key('I have a website, put it online'), text: key('Your website is ready, but only you can see it? I put it on the internet, so anyone can open it from their phone.'), kinds: ['HOST_FRONTEND', 'HOST_WEBSITE', 'HOST_DATABASE'] },
  { id: 'CODE', item: 'bug', title: key('I want to fix or add something'), text: key('Your website or app has a problem, or needs something new.'), kinds: ['BUG_FIX', 'FEATURE'] },
]
export const KIND_TEXTS: Record<ServiceKind, { title: string; text: string }> = {
  WEBSITE_CODE: { title: key('Nobody, just give me the code'), text: key('You get all the code, and you put it online yourself.') },
  WEBSITE_HANDOVER: { title: key('A website you run'), text: key('I build it, put it online, and show you how to look after it.') },
  WEBSITE_MANAGED: { title: key('A website I run for you'), text: key('I build it, then keep it working and up to date. You only use it.') },
  HOST_FRONTEND: { title: key('Pages to look at'), text: key('I put your pages on the internet, so anyone can open them. They show things, and don\'t save anything.') },
  HOST_WEBSITE: { title: key('A whole website'), text: key('I put your website on the internet, with its accounts, orders and everything it saves. It needs a server.') },
  HOST_DATABASE: { title: key('Only a database'), text: key('A place where your website or app keeps its data. I prepare it, and you connect to it from anywhere.') },
  BUG_FIX: { title: key('Fix a problem'), text: key('Something doesn\'t work? I find out why and fix it.') },
  FEATURE: { title: key('Add something new'), text: key('One specific thing you want in your app or website.') },
  CUSTOM: { title: key('A service'), text: '' },
}
type Advice = { text: string; example: string }
/** The question mark on each choice: when it fits, and the same for an online clothes shop. */
export const KIND_ADVICE: Partial<Record<ServiceKind, Advice>> = {
  WEBSITE_CODE: { text: key('Good if you know a programmer who can put it online. If you don\'t, choose one of the others, because nobody can open a website that is only code.'), example: key('Like getting everything that goes inside the shop, without the shop itself. Customers can\'t come in until someone puts it on the internet.') },
  WEBSITE_HANDOVER: { text: key('Good if you can look after it, or want to learn. You pay for the server only, and nothing to me every month.'), example: key('Like getting the shop with its keys. I show you how everything works, and from then on it\'s yours to look after.') },
  WEBSITE_MANAGED: { text: key('Good if nobody around you knows servers, or you have no time for it.'), example: key('Like a manager for your shop. The website stops, or needs an update? That\'s my job, while you photograph the new collection.') },
  HOST_FRONTEND: { text: key('Enough if people only look at your website, and don\'t sign in or order on it.'), example: key('A page with photos of the collection, your address and a WhatsApp button. The customer looks around, then orders from you on WhatsApp.') },
  HOST_WEBSITE: { text: key('You need this if people sign in, order, or send you anything through the website.'), example: key('A shop with a cart: the customer picks a size and orders, and you see the order. All of this has to be saved, and the server saves it.') },
  HOST_DATABASE: { text: key('Choose it if your website or app already works, and only needs a place for its data. Not sure? You probably need the whole website.'), example: key('Like the notebook of the shop: the names of your customers, what they ordered, and how many pieces you have left in each size.') },
  BUG_FIX: { text: key('Tell me what you did and what you saw. A screenshot helps a lot.'), example: key('A customer presses “Order now”, and nothing happens. I find out why, and fix it.') },
  FEATURE: { text: key('Start with the thing your customers ask for most.'), example: key('Customers keep asking “do you have it in large?”. I add the sizes to every product, so they see for themselves.') },
}
export const DATABASE_ADVICE: Record<'COMPANY' | 'SERVER', Advice> = {
  COMPANY: { text: key('This is what I\'d choose. If your server stops, or the hosting company closes it, your data is somewhere else and safe. 1 GB is free, and that is a lot: most small businesses never fill it, and even a big website rarely needs more than 5 GB. Pictures and files aren\'t kept here, so don\'t count them. After a quiet hour, the first page can take a second longer.'), example: key('Like keeping the books of the shop in a bank safe. Whatever happens to the shop, your customers and their orders are still there.') },
  SERVER: { text: key('I don\'t recommend it for most people. You get much more room, 100 GB and up, but if the server stops or gets closed, your data goes with it. Choose it when your data is really big, and take the daily copy with it.'), example: key('Like keeping the books in a drawer in the shop. If something happens to the shop, the books are gone too.') },
}
/** The names of technical things, for those who look for them. */
export const KIND_TECH: Partial<Record<ServiceKind, string>> = { HOST_FRONTEND: 'Front end', HOST_WEBSITE: 'Front end, back end', HOST_DATABASE: 'Database', BUG_FIX: 'Bug fix', FEATURE: 'New feature' }
export const projectTitle = (project: { service: ServiceKind; packageEn?: string | null; packageAr?: string | null }) =>
  inLanguage(project.packageEn, project.packageAr) || t(KIND_TEXTS[project.service]?.title ?? project.service)
export const serviceOffer = (offers: ServiceOffers | null, kind: ServiceKind) => offers?.services.find((service) => service.kind === kind)
export const packageIcon = (item: ServicePackage): ServiceItem => (Object.hasOwn(SERVICE_ITEMS, item.icon) ? (item.icon as ServiceItem) : 'web')

export const PLAN_TEXTS: Record<string, { name: string; text: string }> = {
  SMALL: { name: key('Small'), text: key('A personal site, your CV, or a page for your business.') },
  MEDIUM: { name: key('Medium'), text: key('A shop that is just starting, or a blog with many readers.') },
  LARGE: { name: key('Large'), text: key('A busy shop, or a website where people have accounts.') },
  XLARGE: { name: key('Extra large'), text: key('A website that thousands of people use every day.') },
  HUGE: { name: key('Huge'), text: key('Heavy work: a lot of data, or several systems on one server.') },
}

export const DATABASE = 'DATABASE'
export const NEON_SIZES = [1, 5, 10, 50, 100].map((gb) => ({ code: `NEON_${gb}`, gb }))
export const isExternalDatabase = (code: string) => code.startsWith('NEON_')
export const isDatabase = (code: string) => code === DATABASE || isExternalDatabase(code)
export const MANAGED = 'MANAGED'
/** What everyone should have: it costs nothing. */
export const FREE_PROTECTION = ['FIREWALL', 'DDOS_CDN']
/** Where the extras stand. The database has its own place, because it is one choice. */
export const EXTRA_GROUPS: { id: ExtraGroup; title: string }[] = [
  { id: 'CARE', title: key('Leave it to me') },
  { id: 'SAFETY', title: key('Keep it safe') },
  { id: 'VISITORS', title: key('When many people visit') },
  { id: 'FEATURES', title: key('Add to the website') },
]
export const lineName = (line: { en: string; ar: string }) => inLanguage(line.en, line.ar)

/** Worth it with this server, or for this kind of website. */
export function isRecommended(offers: ServiceOffers, extra: ExtraOffer, planCode: string, chosen?: ServicePackage | null) {
  if (chosen?.recommended.includes(extra.code)) return true
  const size = (code: string | null) => offers.plans.findIndex((plan) => plan.code === code)
  return !!extra.recommendedFrom && size(planCode) >= 0 && size(planCode) >= size(extra.recommendedFrom)
}

/** The offers with some extras for free, as a ready-made service promises. */
export function withFree(offers: ServiceOffers, codes: string[]): ServiceOffers {
  if (!codes.length) return offers
  const free = (prices: Record<string, number>) => Object.fromEntries(Object.entries(prices).map(([code, amount]) => [code, codes.includes(code) ? 0 : amount]))
  return { ...offers, withoutServer: free(offers.withoutServer), plans: offers.plans.map((plan) => ({ ...plan, extras: free(plan.extras) })) }
}

/** What the choice costs, line by line. The server counts the same again when the request arrives. */
export function quote(offers: ServiceOffers, kind: ServiceKind, planCode: string, extras: string[]): PriceLine[] {
  const service = serviceOffer(offers, kind)
  const plan = service?.server === 'NONE' ? undefined : offers.plans.find((item) => item.code === planCode)
  if (!service || (service.server === 'REQUIRED' && !plan)) return []
  const prices = plan?.extras ?? offers.withoutServer
  const wanted = kind === 'WEBSITE_MANAGED' ? [MANAGED, ...extras] : extras
  const lines: PriceLine[] = []
  if (plan) lines.push({ code: 'SERVER', period: 'MONTH', egp: plan.monthly, en: 'Server', ar: 'السيرفر' })
  // The load balancer's second server has to be started too.
  if (plan?.setup) lines.push({ code: 'SETUP', period: 'ONCE', egp: wanted.includes('LOAD_BALANCER') ? plan.setup * 2 : plan.setup, en: 'Starting the server', ar: 'تجهيز السيرفر' })
  for (const { code, period, nameEn, nameAr } of offers.extras) {
    if (wanted.includes(code) && service.extras.includes(code) && prices[code] != null) lines.push({ code, period, egp: prices[code], en: nameEn, ar: nameAr })
  }
  return lines
}
export const total = (lines: PriceLine[], period?: PricePeriod) => lines.filter((line) => !period || line.period === period).reduce((sum, line) => sum + line.egp, 0)

/** A rack with room for five servers, `filled` of them running. */
export function rack(filled: number) {
  const slot = (on: boolean) => (on
    ? ['K11111111111111K', 'K1L1G1222222221K', 'K12222222222221K', 'KKKKKKKKKKKKKKKK']
    : ['KQQQQQQQQQQQQQQK', 'KQQQQQQQQQQQQQQK', 'KQQQQQQQQQQQQQQK', 'KKKKKKKKKKKKKKKK'])
  return ['KKKKKKKKKKKKKKKK', ...[5, 4, 3, 2, 1].flatMap((place) => slot(place <= filled)), '.KK..........KK.']
}
export const itemSprite = (item: ServiceItem) => SERVICE_ITEMS[item]

const PERIODS: Record<PricePeriod, string> = { MONTH: key('{price} a month'), YEAR: key('{price} a year'), ONCE: key('{price} once') }
export const pricePer = (amount: number | null | undefined, period: PricePeriod) => (amount ? t(PERIODS[period], { price: price(amount) }) : t('Free'))

/** The bill of a project, up to date with every approved payment. Null before the first one. */
export function projectBill(project: ClientProject, payment: ServicePayment): Bill | null {
  const payments = payment.payments.filter((paid) => paid.status === 'APPROVED')
  if (!payments.length) return null
  const size = PLAN_TEXTS[project.plan ?? '']?.name
  return {
    title: projectTitle(project), payments, due: payment.amount,
    lines: project.lines.map((line) => ({ name: line.code === 'SERVER' && size ? t('{size} server', { size: t(size) }) : lineName(line), cost: pricePer(line.egp, line.period) })),
  }
}

/** The bill someone last downloaded on this device, to notice a newer one. */
const billKey = (requestId: string) => `bill-${requestId}`
export function lastBill(requestId: string) {
  try {
    return localStorage.getItem(billKey(requestId))
  } catch {
    return null // Storage is blocked: the page then keeps offering the bill.
  }
}
export function rememberBill(requestId: string, bill: Bill) {
  try {
    localStorage.setItem(billKey(requestId), bill.payments[0]!.id)
  } catch {
    /* the same */
  }
}
