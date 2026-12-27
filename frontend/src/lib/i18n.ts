import { computed, ref, shallowRef } from 'vue'

/**
 * The public site in English and Arabic. The English text is the key: `t('Browse courses')`.
 * Translations live in ar.ts; anything missing there shows in English. `npm test` finds the gaps.
 * Only visitors who read Arabic download that file. vite.config.ts starts it together with the app.
 */
type Arabic = typeof import('./ar')
export type Lang = 'en' | 'ar'
export type Noun = keyof Arabic['arPlurals']

const STORAGE_KEY = 'site-language'

/** Arabic, until a visitor picks English. */
function initial(): Lang {
  try {
    const saved = localStorage.getItem(STORAGE_KEY)
    if (saved === 'en' || saved === 'ar') return saved
  } catch {
    /* storage blocked: the default it is */
  }
  return 'ar'
}

const chosen = ref<Lang>(initial())
const arabic = shallowRef<Arabic>()
async function loadArabic() {
  arabic.value ??= await import('./ar')
}
/** The first page waits for this, so it never shows in the wrong language. */
export const languageReady = chosen.value === 'ar' ? loadArabic() : Promise.resolve()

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
let wanted = chosen.value
export async function setLang(next: Lang) {
  wanted = next
  try {
    localStorage.setItem(STORAGE_KEY, next)
  } catch {
    /* the choice lasts until the page closes */
  }
  if (next === 'ar') {
    try {
      await loadArabic()
    } catch {
      return void window.reloadForUpdate?.() // Gone after an update: the new version opens in Arabic.
    }
    if (wanted !== next) return // Switched back while it was loading.
  }
  chosen.value = next
  applyToPage()
}
export function enterArea(admin: boolean) {
  inAdmin.value = admin
  applyToPage()
}

type Values = Record<string, string | number>
const own = (map: Record<string, string>, text: string) => (Object.hasOwn(map, text) ? map[text]! : undefined)

export function translate(text: string) {
  if (lang.value === 'en' || !arabic.value) return text
  return own(arabic.value.ar, text) ?? own(arabic.value.arServer, text) ?? text
}
export function t(text: string, values: Values = {}) {
  return translate(text).replace(/\{(\w+)}/g, (whole, name: string) => String(values[name] ?? whole))
}
/** Marks text that is translated later, where it is shown: `label: key('Courses')` and then `t(link.label)`. */
export const key = (text: string) => text

/** "1 video", "15 videos"; Arabic has its own forms for one, two, a few and many. */
export function plural(count: number, noun: Noun) {
  if (lang.value === 'en' || !arabic.value) return `${count} ${noun}${count === 1 ? '' : 's'}`
  const forms: Partial<Record<Intl.LDMLPluralRule, string>> & { other: string } = arabic.value.arPlurals[noun]
  return (forms[new Intl.PluralRules('ar').select(count)] ?? forms.other).replace('{n}', String(count))
}
/** Arabic dates and numbers keep the digits 0-9, which prices and phone numbers here use too. */
export const locale = computed(() => (lang.value === 'ar' ? 'ar-EG-u-nu-latn' : 'en'))
