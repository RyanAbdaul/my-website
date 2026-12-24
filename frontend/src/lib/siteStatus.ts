import { computed, ref } from 'vue'

/**
 * Whether visitors can use the site. Two things can stop them: the admin closed it (the server says so), or the server
 * itself doesn't answer, which is normal for a minute during an update. Both show the same page over the site.
 */
export type SiteStatus = { closed: boolean; messageEn: string | null; messageAr: string | null; opensAt: string | null; opensByItself: boolean }

export const siteStatus = ref<SiteStatus | null>(null)
export const serverDown = ref(false)
export const siteClosed = computed(() => siteStatus.value?.closed ?? false)

const wait = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms))
/** The site was open at some moment since this page loaded, so the page behind has its content, and maybe a half-written form. */
let wasOpen = false
let stopped = false
let timer: ReturnType<typeof setTimeout> | undefined
let suspecting = false

/** What the server's gateway answers when the server behind it is gone. */
export const isGatewayError = (status: number) => status === 502 || status === 503 || status === 504 || (status >= 520 && status <= 530)

/** Asks the server. Returns false when it is down; a visitor without internet says nothing about the server. */
export async function checkSite(): Promise<boolean> {
  let response: Response
  try {
    response = await fetch('/api/site/status', { cache: 'no-store' })
  } catch {
    return true
  }
  if (isGatewayError(response.status)) return false
  siteStatus.value = response.ok ? await response.json().catch(() => null) : null
  serverDown.value = false
  settle()
  return true
}

/** Looks whether the site is closed or down: at the start, and when a request fails at the gateway. One failure can be a hiccup, so it asks twice. */
export async function suspectDown() {
  if (suspecting || serverDown.value) return
  suspecting = true
  try {
    if (await checkSite()) return
    await wait(2000)
    if (await checkSite()) return
    serverDown.value = true
    settle()
  } finally {
    suspecting = false
  }
}

/** Keeps asking while the site is stopped, and brings visitors back on its own. */
function settle() {
  clearTimeout(timer)
  if (siteClosed.value || serverDown.value) {
    stopped = true
    timer = setTimeout(async () => {
      if (!(await checkSite())) settle()
    }, serverDown.value ? 8_000 : 20_000)
  } else {
    if (stopped && !wasOpen && !location.pathname.startsWith('/admin')) location.reload()
    stopped = false
    wasOpen = true
  }
}
