import { computed, ref } from 'vue'
import { ar, arPlurals, arServer } from './ar'

/**
 * The public site in English and Arabic. The English text is the key: `t('Browse courses')`.
 * Translations live in ar.ts; anything missing there shows in English. `npm test` finds the gaps.
 */
export type Lang = 'en' | 'ar'
export type Noun = keyof typeof arPlurals

const STORAGE_KEY = 'site-language'

function initial(): Lang {
  try {
    const saved = localStorage.getItem(STORAGE_KEY)
    if (saved === 'en' || saved === 'ar') return saved
  } catch {
    /* storage blocked: fall through to the browser's language */
  }
  return navigator.language?.toLowerCase().startsWith('ar') ? 'ar' : 'en'
}

const chosen = ref<Lang>(initial())
const inAdmin = ref(false)
/** What the page shows now. The admin panel is always in English. */
export const lang = computed<Lang>(() => (inAdmin.value ? 'en' : chosen.value))

/** What the server should send its own content in. The admin panel edits the originals, so it asks for no language. */
export const contentLanguage = computed(() => (inAdmin.value ? '*' : chosen.value))
/** For content that arrives in both languages. */
export const inLanguage = (en: string | null | undefined, ar: string | null | undefined) => (lang.value === 'ar' ? ar || en : en || ar) || ''

function applyToPage() {
  document.documentElement.lang = lang.value
  document.documentElement.dir = lang.value === 'ar' ? 'rtl' : 'ltr'
}
export function setLang(next: Lang) {
  chosen.value = next
  try {
    localStorage.setItem(STORAGE_KEY, next)
  } catch {
    /* the choice lasts until the page closes */
  }
  applyToPage()
}
export function enterArea(admin: boolean) {
  inAdmin.value = admin
  applyToPage()
}

type Values = Record<string, string | number>
const own = (map: Record<string, string>, text: string) => (Object.hasOwn(map, text) ? map[text]! : undefined)

export function translate(text: string) {
  return lang.value === 'ar' ? own(ar, text) ?? own(arServer, text) ?? text : text
}
export function t(text: string, values: Values = {}) {
  return translate(text).replace(/\{(\w+)}/g, (whole, name: string) => String(values[name] ?? whole))
}
/** Marks text that is translated later, where it is shown: `label: key('Courses')` and then `t(link.label)`. */
export const key = (text: string) => text

/** "1 video", "15 videos"; Arabic has its own forms for one, two, a few and many. */
export function plural(count: number, noun: Noun) {
  if (lang.value === 'en') return `${count} ${noun}${count === 1 ? '' : 's'}`
  const forms: Partial<Record<Intl.LDMLPluralRule, string>> & { other: string } = arPlurals[noun]
  return (forms[new Intl.PluralRules('ar').select(count)] ?? forms.other).replace('{n}', String(count))
}
/** Arabic dates and numbers keep the digits 0-9, which prices and phone numbers here use too. */
export const locale = computed(() => (lang.value === 'ar' ? 'ar-EG-u-nu-latn' : 'en'))
