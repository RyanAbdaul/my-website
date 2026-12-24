<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import PixelSprite from '@/components/pixel/PixelSprite.vue'
import AdviceMark from '@/components/site/AdviceMark.vue'
import BrandBand from '@/components/site/BrandBand.vue'
import DatabaseSizes from '@/components/site/DatabaseSizes.vue'
import ExtrasPicker from '@/components/site/ExtrasPicker.vue'
import FilePicker from '@/components/site/FilePicker.vue'
import PlanPicker from '@/components/site/PlanPicker.vue'
import ServiceReceipt from '@/components/site/ServiceReceipt.vue'
import { api, ApiError } from '@/lib/api'
import { currentUser, isSignedIn, signOut } from '@/lib/auth'
import { WHATSAPP } from '@/lib/contact'
import { formatDate, price } from '@/lib/format'
import { inLanguage, t } from '@/lib/i18n'
import { DATABASE_ADVICE, FREE_PROTECTION, isExternalDatabase, itemSprite, KIND_ADVICE, KIND_TECH, KIND_TEXTS, MANAGED, NEON_SIZES, packageIcon, pricePer, quote, SERVICE_AREAS, serviceOffer, type ServiceArea, withFree } from '@/lib/services'
import type { RequestReceipt, ServiceKind, ServiceOffers, ServicePackage } from '@/lib/types'

const loaded = ref<ServiceOffers | null>(null)
const failed = ref(false)
const details = ref<HTMLElement>()

// ------------------------------------------------------------ which service
const area = ref<ServiceArea>('WEBSITE')
/** The choice inside each box: a ready-made service, or one of the fixed kinds. It stays when looking at another box. */
const picks = reactive<Record<ServiceArea, string>>({ WEBSITE: 'WEBSITE_HANDOVER', BUSINESS: '', HOST: 'HOST_WEBSITE', CODE: 'BUG_FIX' })
const pick = computed(() => picks[area.value])
const readyMade = computed(() => loaded.value?.packages.filter((item) => item.area === area.value) ?? [])
/** "Fix or add something": what can be added shows once that is chosen, next to "something else". */
const adding = computed(() => area.value === 'CODE' && pick.value !== 'BUG_FIX' && readyMade.value.length > 0)
const isOn = (item: ServiceKind) => pick.value === item || (item === 'FEATURE' && adding.value)
const fixed = computed(() => SERVICE_AREAS.find((item) => item.id === area.value)!.kinds)
const chosenService = computed(() => readyMade.value.find((item) => item.id === pick.value) ?? null)
const features = computed(() => inLanguage(chosenService.value?.featuresEn, chosenService.value?.featuresAr).split('\n').filter(Boolean))
/** A new website or system: it is put online, or handed over as code. */
const building = computed(() => chosenService.value?.hosted || (area.value === 'WEBSITE' && !chosenService.value))
/** Known before I look: 0 is free. Null for everything else. */
const workPrice = computed(() => chosenService.value?.price ?? null)
const online = ref(true)
/** Once it is online: they look after it, or I do. */
const RUNNERS: ServiceKind[] = ['WEBSITE_HANDOVER', 'WEBSITE_MANAGED']
const runner = ref<ServiceKind>('WEBSITE_HANDOVER')
const kind = computed<ServiceKind>(() => (building.value ? (online.value ? runner.value : 'WEBSITE_CODE') : chosenService.value ? 'CUSTOM' : (pick.value as ServiceKind)))
/** With this service's own free extras. */
const offers = computed(() => loaded.value && withFree(loaded.value, chosenService.value?.free ?? []))

// ------------------------------------------------------------ server and extras
const plan = ref('')
const extras = ref<string[]>([])
/** Only a database: at a database company, or on a server of its own. */
const databaseOn = ref<'COMPANY' | 'SERVER'>('COMPANY')
const databaseSize = ref('')

onMounted(async () => {
  try {
    loaded.value = await api<ServiceOffers>('/services')
    for (const id of ['WEBSITE', 'BUSINESS'] as const) picks[id] = loaded.value.packages.find((item) => item.area === id)?.id ?? picks[id]
    databaseSize.value = sizes.value[0] ?? ''
    if (!sizes.value.length) databaseOn.value = 'SERVER'
    startWith()
    await comeBack()
  } catch {
    failed.value = true
  }
})
const areas = computed(() => SERVICE_AREAS.filter((item) => item.kinds.length || !loaded.value || loaded.value.packages.some((ready) => ready.area === item.id)))

const cheapest = computed(() => offers.value?.plans[0])
/** What I'd pick for this service. Everything can be changed. */
function startWith() {
  const item = chosenService.value
  plan.value = loaded.value?.plans.find((server) => server.code === item?.plan)?.code ?? cheapest.value?.code ?? ''
  extras.value = item ? [...item.selected] : [...FREE_PROTECTION, ...(building.value ? sizes.value.slice(0, 1) : [])]
}
watch(pick, startWith)

const service = computed(() => serviceOffer(offers.value, kind.value))
const sizes = computed(() => serviceOffer(loaded.value, 'HOST_DATABASE')?.extras.filter(isExternalDatabase) ?? [])
const atCompany = computed(() => kind.value === 'HOST_DATABASE' && databaseOn.value === 'COMPANY')
/** Needs a server to be chosen. */
const hosted = computed(() => ['WEBSITE_HANDOVER', 'WEBSITE_MANAGED', 'HOST_WEBSITE'].includes(kind.value) || (kind.value === 'HOST_DATABASE' && databaseOn.value === 'SERVER'))
/** The extras to tick. Who runs a new website is already chosen above. */
const codes = computed(() => {
  if (atCompany.value) return []
  const all = service.value?.extras ?? []
  if (kind.value === 'HOST_DATABASE') return all.filter((code) => !isExternalDatabase(code))
  return building.value ? all.filter((code) => code !== MANAGED) : all
})
const chosen = computed(() => (atCompany.value ? [databaseSize.value] : extras.value.filter((code) => codes.value.includes(code))))
const chosenPlan = computed(() => (hosted.value ? plan.value : ''))
const lines = computed(() => (offers.value ? quote(offers.value, kind.value, chosenPlan.value, chosen.value) : []))
const incomplete = computed(() => !kind.value || (hosted.value && !plan.value) || (atCompany.value && !databaseSize.value))
const configurable = computed(() => hosted.value || atCompany.value || kind.value === 'HOST_FRONTEND')

/** The line under each choice: free, the cheapest server, or that a price needs a look first. */
function startingPrice(item: ServiceKind) {
  if (item === 'WEBSITE_CODE' || item === 'HOST_FRONTEND') return t('Free')
  if (item === 'BUG_FIX' || item === 'FEATURE' || item === 'CUSTOM') return t('Price after I look at it')
  if (!offers.value || !cheapest.value) return ''
  if (item === 'HOST_DATABASE' && sizes.value.length) {
    const first = offers.value.withoutServer[sizes.value[0]!]
    return first ? t('From {price} a month', { price: price(first) }) : t('Free up to {n} GB', { n: NEON_SIZES.find(({ code }) => code === sizes.value[0])?.gb ?? 1 })
  }
  return t('From {price} a month', { price: price(cheapest.value.monthly + (item === 'WEBSITE_MANAGED' ? cheapest.value.extras[MANAGED] ?? 0 : 0)) })
}
function packagePrice(item: ServicePackage) {
  if (item.price == null) return startingPrice(item.hosted ? 'WEBSITE_HANDOVER' : 'CUSTOM')
  return item.price ? t('{price} once', { price: price(item.price) }) : t('Free')
}
async function choose(id: ServiceArea) {
  area.value = id
  await nextTick()
  details.value?.scrollIntoView({ block: 'start' })
}

// ------------------------------------------------------------ the request
const form = reactive({ fullName: currentUser.value?.name ?? '', phone: '', email: currentUser.value?.email ?? '', description: '', sampleUrl: '' })
/** A signed-in visitor's account can arrive after the page; what they typed meanwhile stays. */
watch(currentUser, (user) => {
  form.fullName ||= user?.name ?? ''
  form.email ||= user?.email ?? ''
})
const files = ref<File[]>([])
const busy = ref(false)
const error = ref('')
const sent = ref<RequestReceipt | null>(null)
const copied = ref(false)
const projectPath = computed(() => `/services/project/${sent.value?.id}`)
const projectLink = computed(() => location.origin + projectPath.value)

const describe = computed(() => {
  if (adding.value && chosenService.value) return { label: t('Tell me about your project'), hint: t('What is your project, and what is it built with? Who will use this, and what for?') }
  switch (kind.value) {
    case 'CUSTOM': return { label: t('Describe what you need'), hint: t('How do you do it now, step by step? Which programs do you use? How many people work with it?') }
    case 'BUG_FIX': return { label: t('Describe the problem'), hint: t('What should happen, and what happens instead? Which language or framework is it?') }
    case 'FEATURE': return { label: t('Describe what you want to add'), hint: t('What should it do, and for whom? What is your project built with?') }
    case 'HOST_DATABASE': return { label: t('Describe your database'), hint: t('Which one is it, for example PostgreSQL or MySQL? How big is it now, and which app uses it?') }
    case 'HOST_FRONTEND':
    case 'HOST_WEBSITE': return { label: t('Describe what you have'), hint: t('What is it built with? Is it online somewhere now? How many people use it?') }
    default: return { label: t('Describe the website'), hint: t('What is it for? Which pages does it need? Is there a website you like?') }
  }
})
const intro = computed(() => {
  if (workPrice.value === 0) return t('It\'s free. I look at your project first, then add this to it and explain how it works.')
  if (workPrice.value) return t('It costs {price}, once. I look at your project first, to be sure it fits.', { price: price(workPrice.value) })
  switch (kind.value) {
    case 'WEBSITE_CODE': return t('I build it and give you all the code, for free. Putting it online is up to you.')
    case 'CUSTOM':
    case 'BUG_FIX':
    case 'FEATURE': return t('I look at it first, then tell you the price. You decide after that.')
    case 'HOST_FRONTEND':
    case 'HOST_WEBSITE': return t('Add a link to your code, or send it as a ZIP file.')
    default: return ''
  }
})
const hosting = computed(() => area.value === 'HOST')
/** After sending: what there is to pay, if anything. */
const payText = computed(() => {
  if (sent.value?.amountDue) return t('First I send you the list of what you get, on your project page. Once you agree to it, you can pay with InstaPay or Vodafone Cash.')
  if (kind.value === 'WEBSITE_CODE') return t('When it\'s ready, I send you all the code. There is nothing to pay.')
  if (hosting.value || workPrice.value === 0) return t('There is nothing to pay.')
  return t('Once we agree on a price, you can pay with InstaPay or Vodafone Cash.')
})

// ------------------------------------------------------------ signing in on the way
/** A request needs an account. What was chosen and written waits in this tab while they sign in. */
const DRAFT = 'service-request-draft'
function keepDraft() {
  try {
    sessionStorage.setItem(DRAFT, JSON.stringify({ area: area.value, pick: pick.value, online: online.value, runner: runner.value, plan: plan.value, extras: extras.value, databaseOn: databaseOn.value, databaseSize: databaseSize.value, form }))
  } catch {
    /* storage blocked: they choose again */
  }
}
async function comeBack() {
  try {
    const draft = JSON.parse(sessionStorage.getItem(DRAFT) ?? 'null')
    sessionStorage.removeItem(DRAFT)
    if (!draft || !SERVICE_AREAS.some((item) => item.id === draft.area)) return
    area.value = draft.area
    picks[area.value] = draft.pick
    online.value = draft.online
    runner.value = draft.runner
    await nextTick() // Another service brings its own suggestions first; theirs go over them.
    if (loaded.value?.plans.some((server) => server.code === draft.plan)) plan.value = draft.plan
    extras.value = draft.extras
    databaseOn.value = draft.databaseOn
    databaseSize.value = draft.databaseSize
    for (const name of Object.keys(form) as (keyof typeof form)[]) form[name] = draft.form[name] || form[name]
    await nextTick()
    document.getElementById('request')?.scrollIntoView({ block: 'start' })
  } catch {
    /* nothing usable was kept */
  }
}

async function submit() {
  if (busy.value || incomplete.value) return
  busy.value = true
  error.value = ''
  const body = new FormData()
  body.append('service', kind.value)
  if (chosenService.value) body.append('packageId', chosenService.value.id)
  if (chosenPlan.value) body.append('plan', chosenPlan.value)
  for (const code of chosen.value) body.append('extras', code)
  for (const [name, value] of Object.entries(form)) if (value.trim()) body.append(name, value.trim())
  for (const file of files.value) body.append('files', file)
  try {
    sent.value = await api<RequestReceipt>('/services/requests', { method: 'POST', body })
    await nextTick()
    window.scrollTo({ top: 0, behavior: 'instant' })
  } catch (reason) {
    // The sign-in ran out while they were writing: ask for it again, and keep every word.
    if (reason instanceof ApiError && reason.status === 401) signOut()
    else error.value = reason instanceof Error ? reason.message : t('Your request could not be sent. Please try again.')
  } finally {
    busy.value = false
  }
}
async function copyLink() {
  try {
    await navigator.clipboard.writeText(projectLink.value)
  } catch {
    return // Not allowed by the browser: the link can still be selected by hand.
  }
  copied.value = true
  setTimeout(() => (copied.value = false), 2000)
}
</script>

<template>
  <!-- Sent -->
  <section v-if="sent" class="s-section">
    <div class="s-narrow">
      <div class="s-card thanks">
        <div class="s-perch"><PixelMascot pose="cheer" :scale="5" /></div>
        <h1 class="s-h2">{{ t('I got your request!') }}</h1>
        <p class="s-lead">{{ t('I\'ll read it and contact you by phone, WhatsApp or email.') }}</p>
        <ServiceReceipt v-if="sent.amountDue" :lines="sent.lines" class="slip" />
        <p class="s-muted">{{ payText }}</p>
        <p class="keep">{{ t('This is your project page. Follow the progress and write to me there. It\'s under My projects too:') }}</p>
        <div class="link"><code dir="ltr">{{ projectLink }}</code><button class="s-btn s-btn-sm" @click="copyLink">{{ copied ? t('Copied') : t('Copy') }}</button></div>
        <div class="row">
          <RouterLink :to="projectPath" class="s-btn s-btn-primary">{{ t('Open the project page') }}</RouterLink>
          <a :href="WHATSAPP.url" target="_blank" rel="noopener" class="s-btn">{{ t('Message me on WhatsApp') }}</a>
        </div>
      </div>
    </div>
  </section>

  <template v-else>
    <section class="s-section" style="padding-bottom: 2rem">
      <div class="s-container">
        <h1 class="s-h1">{{ t('What can I build for you?') }}</h1>
        <p class="s-lead">{{ t('Choose what you need, and I explain every step in simple words. You don\'t have to know anything about programming.') }}</p>
        <div class="services">
          <button v-for="item in areas" :key="item.id" class="s-card service" :class="{ on: area === item.id }" :aria-pressed="area === item.id" @click="choose(item.id)">
            <PixelSprite :sprite="itemSprite(item.item)" :scale="4" />
            <span class="s-h3">{{ t(item.title) }}</span>
            <span class="s-muted">{{ t(item.text) }}</span>
          </button>
        </div>
        <BrandBand />
      </div>
    </section>

    <div ref="details" class="details">
      <!-- Which service -->
      <section class="s-container block">
        <h2 class="s-h2">{{ hosting ? t('What do you have ready?') : t('What do you need?') }}</h2>
        <div class="kinds" role="radiogroup" :aria-label="t('What do you need?')">
          <label v-for="item in area === 'CODE' ? [] : readyMade" :key="item.id" class="s-card kind" :class="{ on: pick === item.id }">
            <input v-model="picks[area]" type="radio" name="service" :value="item.id" class="s-sr-only" />
            <PixelSprite :sprite="itemSprite(packageIcon(item))" :scale="3" />
            <span class="s-h3">{{ inLanguage(item.titleEn, item.titleAr) }}<small v-if="item.techName" class="tech">{{ item.techName }}</small></span>
            <span class="s-muted">{{ inLanguage(item.textEn, item.textAr) }}<span v-if="item.hosted" class="yours"><PixelIcon name="check" />{{ t('With your name, your colours and your own design') }}</span></span>
            <span class="from">{{ packagePrice(item) }}</span>
          </label>
          <label v-for="item in fixed" :key="item" class="s-card kind" :class="{ on: isOn(item) }">
            <input type="radio" name="service" :value="item" :checked="isOn(item)" class="s-sr-only" @change="picks[area] = item" />
            <PixelSprite v-if="area === 'WEBSITE'" :sprite="itemSprite('idea')" :scale="3" />
            <span class="s-h3">{{ area === 'WEBSITE' ? t('Something else') : t(KIND_TEXTS[item].title) }}<AdviceMark v-if="area !== 'WEBSITE' && KIND_ADVICE[item]" :text="t(KIND_ADVICE[item]!.text)" :example="t(KIND_ADVICE[item]!.example)" /><small v-if="KIND_TECH[item]" class="tech">{{ KIND_TECH[item] }}</small></span>
            <span class="s-muted">{{ area === 'WEBSITE' ? t('Any other website. Describe your idea, and I build it.') : t(KIND_TEXTS[item].text) }}</span>
            <span class="from">{{ item === 'FEATURE' && readyMade.some((ready) => ready.price === 0) ? t('Some things are free') : startingPrice(item) }}</span>
          </label>
        </div>

        <template v-if="adding">
          <h2 class="s-h2 later">{{ t('What do you want to add?') }}</h2>
          <div class="kinds" role="radiogroup" :aria-label="t('What do you want to add?')">
            <label v-for="item in readyMade" :key="item.id" class="s-card kind" :class="{ on: pick === item.id }">
              <input v-model="picks[area]" type="radio" name="addition" :value="item.id" class="s-sr-only" />
              <PixelSprite :sprite="itemSprite(packageIcon(item))" :scale="3" />
              <span class="s-h3">{{ inLanguage(item.titleEn, item.titleAr) }}<small v-if="item.techName" class="tech">{{ item.techName }}</small></span>
              <span class="s-muted">{{ inLanguage(item.textEn, item.textAr) }}</span>
              <span class="from">{{ packagePrice(item) }}</span>
            </label>
            <label class="s-card kind" :class="{ on: pick === 'FEATURE' }">
              <input v-model="picks[area]" type="radio" name="addition" value="FEATURE" class="s-sr-only" />
              <PixelSprite :sprite="itemSprite('idea')" :scale="3" />
              <span class="s-h3">{{ t('Something else') }}</span>
              <span class="s-muted">{{ t('Anything you have in mind. Describe it, and I tell you what it takes.') }}</span>
              <span class="from">{{ startingPrice('FEATURE') }}</span>
            </label>
          </div>
        </template>

        <div v-if="chosenService && (features.length || chosenService.explainEn)" class="s-card s-card-pad about-service">
          <div v-if="features.length">
            <h3 class="s-h3">{{ t('What you get') }}</h3>
            <ul><li v-for="feature in features" :key="feature"><PixelIcon name="check" />{{ feature }}</li></ul>
          </div>
          <div v-if="chosenService.explainEn || chosenService.explainAr">
            <h3 class="s-h3">{{ t('What is this, in simple words?') }}</h3>
            <p>{{ inLanguage(chosenService.explainEn, chosenService.explainAr) }}</p>
          </div>
        </div>
      </section>

      <!-- Online, or only the code -->
      <section v-if="building" class="s-container block">
        <h2 class="s-h2">{{ t('How do you want to get it?') }}</h2>
        <div class="kinds two" role="radiogroup" :aria-label="t('How do you want to get it?')">
          <label class="s-card kind" :class="{ on: online }">
            <input v-model="online" type="radio" name="online" :value="true" class="s-sr-only" />
            <PixelSprite :sprite="itemSprite('cloud')" :scale="3" />
            <span class="s-h3">{{ t('Put it online for me') }}</span>
            <span class="s-muted">{{ t('I build it and host it, so anyone can open it from their phone. You pay for the server, at its own price.') }}</span>
            <span class="from">{{ startingPrice('WEBSITE_HANDOVER') }}</span>
          </label>
          <label class="s-card kind" :class="{ on: !online }">
            <input v-model="online" type="radio" name="online" :value="false" class="s-sr-only" />
            <PixelSprite :sprite="itemSprite('chest')" :scale="3" />
            <span class="s-h3">{{ t('Build it and give it to me') }}<AdviceMark :text="t(KIND_ADVICE.WEBSITE_CODE!.text)" :example="t(KIND_ADVICE.WEBSITE_CODE!.example)" /></span>
            <span class="s-muted">{{ t(KIND_TEXTS.WEBSITE_CODE.text) }}</span>
            <span class="from">{{ startingPrice('WEBSITE_CODE') }}</span>
          </label>
        </div>
      </section>

      <!-- Who looks after it -->
      <section v-if="building && online" class="s-container block">
        <h2 class="s-h2">{{ t('Who looks after it when it\'s ready?') }}</h2>
        <div class="kinds two" role="radiogroup" :aria-label="t('Who looks after it when it\'s ready?')">
          <label v-for="item in RUNNERS" :key="item" class="s-card kind" :class="{ on: runner === item }">
            <input v-model="runner" type="radio" name="runner" :value="item" class="s-sr-only" />
            <span class="s-h3">{{ item === 'WEBSITE_HANDOVER' ? t('You') : t('Me') }}<AdviceMark v-if="KIND_ADVICE[item]" :text="t(KIND_ADVICE[item]!.text)" :example="t(KIND_ADVICE[item]!.example)" /></span>
            <span class="s-muted">{{ t(KIND_TEXTS[item].text) }}</span>
            <span class="from">{{ startingPrice(item) }}</span>
          </label>
        </div>
      </section>

      <!-- Server and extras -->
      <section v-if="configurable" class="s-container block">
        <div v-if="failed" class="s-card s-empty"><PixelMascot /><b>{{ t('The prices couldn\'t be loaded') }}</b>{{ t('Check your connection and refresh the page.') }}</div>
        <div v-else-if="!offers" class="s-skeleton" style="height: 320px" />
        <template v-else>
          <template v-if="kind === 'HOST_DATABASE'">
            <h2 class="s-h2">{{ t('Where should it live?') }}</h2>
            <div class="kinds two">
              <label v-if="sizes.length" class="s-card kind" :class="{ on: databaseOn === 'COMPANY' }">
                <input v-model="databaseOn" type="radio" name="database-on" value="COMPANY" class="s-sr-only" />
                <span class="mark">{{ t('Recommended') }}</span>
                <span class="s-h3">{{ t('With a company that only looks after data') }}<AdviceMark :text="t(DATABASE_ADVICE.COMPANY.text)" :example="t(DATABASE_ADVICE.COMPANY.example)" /><small class="tech">{{ 'Managed database' }}</small></span>
                <span class="s-muted">{{ t('Specialists look after your data, and 1 GB is enough for most businesses. It works with PostgreSQL only. A very busy month can cost more.') }}</span>
                <DatabaseSizes v-model="databaseSize" :codes="sizes" @click="databaseOn = 'COMPANY'" />
                <span class="from">{{ pricePer(offers.withoutServer[databaseSize], 'MONTH') }}</span>
              </label>
              <label class="s-card kind" :class="{ on: databaseOn === 'SERVER' }">
                <input v-model="databaseOn" type="radio" name="database-on" value="SERVER" class="s-sr-only" />
                <span class="s-h3">{{ t('On its own server') }}<AdviceMark :text="t(DATABASE_ADVICE.SERVER.text)" :example="t(DATABASE_ADVICE.SERVER.example)" /><small class="tech">{{ 'Self-hosted database' }}</small></span>
                <span class="s-muted">{{ t('Any kind of database, with much more room. Good for very big data. If the server stops, the data stops with it.') }}</span>
                <span class="from">{{ cheapest ? t('From {price} a month', { price: price(cheapest.monthly) }) : '' }}</span>
              </label>
            </div>
          </template>

          <template v-if="hosted">
            <h2 class="s-h2" :class="{ later: kind === 'HOST_DATABASE' }">{{ t('Choose a server') }}</h2>
            <p class="s-lead">{{ hosting ? t('You pay what the hosting company charges, VAT included. I add nothing to it, and setting it up is on me.') : t('You pay what the hosting company charges, VAT included. I add nothing to it, and building the website is on me.') }}</p>
            <details class="numbers">
              <summary>{{ t('What is a server, and what do the numbers mean?') }}</summary>
              <p>{{ t('A server is a computer that stays on all the time. Your website lives on it, so people can open it day and night. Think of a clothes shop: the server is the place you rent, only on the internet. Memory and processor cores are like the salespeople. The more there are, the more customers you can serve at once. Storage is the storeroom, for your pictures and files.') }}</p>
              <p>{{ t('Not sure? Start small. You can move to a bigger one whenever you want, from your project page.') }}</p>
            </details>
            <PlanPicker v-model="plan" class="plans" :plans="offers.plans" :managed="kind === 'WEBSITE_MANAGED'" :recommended="chosenService?.plan" />
            <p class="s-hint" style="margin-top: 1.1rem">
              {{ t('Prices follow the dollar: {rate} on {date}, rounded up to 5 pounds.', { rate: price(Math.round(offers.usdToEgp * 100) / 100), date: formatDate(offers.rateUpdatedAt) }) }}
              <a href="https://www.exchangerate-api.com" target="_blank" rel="noopener" class="s-accent">{{ t('Rates by Exchange Rate API') }}</a>
            </p>
          </template>

          <div class="build" :class="{ first: kind === 'HOST_FRONTEND' }">
            <div v-if="codes.length">
              <h2 class="s-h2">{{ t('Add what you need') }}</h2>
              <p class="s-lead">{{ t('I already ticked what I would choose. Change anything you like. Press the question mark to see when you need something, with an example. “At cost” is what another company charges, with nothing added.') }}</p>
              <ExtrasPicker v-model="extras" :offers="offers" :plan="chosenPlan" :codes="codes" :chosen-service="chosenService" />
            </div>
            <aside v-if="lines.length" :class="{ alone: !codes.length }" :aria-label="t('Your total')">
              <h2 class="s-h3">{{ t('Your total') }}</h2>
              <ServiceReceipt :lines="lines" />
              <a href="#request" class="s-btn s-btn-primary s-btn-block" @click.prevent="($refs.request as HTMLElement).scrollIntoView()">{{ t('Continue') }}</a>
            </aside>
          </div>
        </template>
      </section>

      <!-- Request -->
      <section id="request" ref="request" class="s-narrow block">
        <h2 class="s-h2">{{ building ? t('Tell me about your website') : t('Tell me about it') }}</h2>
        <p v-if="intro" class="s-lead">{{ intro }}</p>
        <div v-if="!isSignedIn" class="s-card s-card-pad request account">
          <PixelMascot />
          <h3 class="s-h3">{{ t('Sign in to send your request') }}</h3>
          <p class="s-muted">{{ t('Your project stays in your account, so you can always find it and follow it. I keep what you chose until you\'re back.') }}</p>
          <div class="row">
            <RouterLink :to="{ path: '/auth', query: { mode: 'register', redirect: '/services' } }" class="s-btn s-btn-primary" @click="keepDraft">{{ t('Create an account') }}</RouterLink>
            <RouterLink :to="{ path: '/auth', query: { mode: 'login', redirect: '/services' } }" class="s-btn" @click="keepDraft">{{ t('Sign in') }}</RouterLink>
          </div>
        </div>
        <form v-else class="s-card s-card-pad request" @submit.prevent="submit">
          <label class="s-field">
            <span class="s-label">{{ t('Full name') }}</span>
            <input v-model="form.fullName" class="s-input" dir="auto" required maxlength="120" autocomplete="name" />
          </label>
          <div class="pair">
            <label class="s-field">
              <span class="s-label">{{ t('Phone number') }}</span>
              <input v-model="form.phone" class="s-input" type="tel" required maxlength="30" autocomplete="tel" placeholder="01xxxxxxxxx" />
              <span class="s-hint">{{ t('Outside Egypt, start with the country code.') }}</span>
            </label>
            <label class="s-field">
              <span class="s-label">{{ t('Email') }}</span>
              <input v-model="form.email" class="s-input" type="email" required maxlength="255" autocomplete="email" />
            </label>
          </div>
          <label class="s-field">
            <span class="s-label">{{ describe.label }}</span>
            <textarea v-model="form.description" class="s-textarea" dir="auto" rows="7" required maxlength="10000" :placeholder="describe.hint" />
            <span v-if="hosting" class="s-hint">{{ t('Don\'t write passwords here. I ask for access later if I need it.') }}</span>
          </label>
          <label class="s-field">
            <span class="s-label">{{ t('Link to a sample (optional)') }}</span>
            <input v-model="form.sampleUrl" class="s-input" type="url" maxlength="500" :placeholder="'https://'" />
            <span class="s-hint">{{ t('A design from Claude Design or Figma, your current website, or your code on GitHub.') }}</span>
          </label>
          <div class="s-field">
            <span class="s-label">{{ t('Files (optional)') }}</span>
            <FilePicker v-model="files" />
          </div>
          <p v-if="error" class="s-error" role="alert">{{ error }}</p>
          <button class="s-btn s-btn-primary s-btn-block send" :disabled="busy || incomplete">{{ busy ? t('Sending…') : t('Send the request') }}</button>
          <p v-if="kind !== 'WEBSITE_CODE'" class="s-hint" style="text-align: center">{{ workPrice === 0 ? t('There is nothing to pay.') : t('Sending it is free. You pay later, and only if you want to go on.') }}</p>
        </form>
      </section>
    </div>
  </template>
</template>

<style scoped>
.services { display: grid; gap: 1.25rem; grid-template-columns: repeat(4, 1fr); margin-top: 2.5rem; }
.service { display: grid; grid-template-rows: auto auto 1fr; justify-items: start; gap: .8rem; padding: 1.4rem 1.25rem 1.5rem; border: 0; color: inherit; font: inherit; text-align: start; line-height: 1.5; cursor: var(--cursor-pointer); }
.service:hover, .kind:hover { background: #321c68; }
.service.on, .kind.on { --line-color: var(--color-gold); background: var(--color-surface-raised); }
.from { font-family: var(--font-pixel); font-size: 1.35rem; line-height: 1.1; color: var(--color-gold); }
.kinds { display: grid; gap: 1.25rem; grid-template-columns: repeat(auto-fit, minmax(min(100%, 16rem), 1fr)); margin-top: 1.75rem; }
.kind { position: relative; }
.kind > svg { margin-bottom: .2rem; }
.kind:has(> svg) { grid-template-rows: auto auto 1fr; }
.kind .advice { margin-inline-start: .5rem; font-size: 1rem; }
/* The bubble covers the cards below. */
.kind:has(.open), .kind:hover { z-index: 2; }
.mark { position: absolute; top: 0; inset-inline-end: 0; padding: .2rem .7rem .3rem; background: var(--color-gold); color: #000; font-family: var(--font-pixel); font-weight: 600; font-size: 1.1rem; line-height: 1.1; }
.kind:has(.mark) { padding-top: 2.2rem; }
.yours { display: flex; gap: .55rem; margin-top: .7rem; font-size: .92rem; color: var(--color-ok); }
.yours svg { margin-top: .3rem; }
.tech { display: block; direction: ltr; width: fit-content; margin-top: .3rem; font-family: var(--font-sans); font-size: .8rem; line-height: 1.4; color: var(--color-accent); }
.about-service { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 22rem), 1fr)); gap: 1.75rem 3rem; margin-top: 1.5rem; }
.about-service ul { list-style: none; margin: 1rem 0 0; padding: 0; display: grid; gap: .65rem; line-height: 1.6; }
.about-service li { display: flex; gap: .7rem; }
.about-service li svg { margin-top: .4rem; color: var(--color-ok); }
.about-service p { margin: .9rem 0 0; line-height: 1.75; color: var(--color-muted-ink); }
.numbers { margin-top: 1.1rem; max-width: 44rem; line-height: 1.7; }
.numbers summary { cursor: var(--cursor-pointer); color: var(--color-accent); text-decoration: underline; text-underline-offset: 4px; }
.numbers summary:hover { color: var(--color-gold); }
.numbers p { margin: .7rem 0 0; color: var(--color-muted-ink); }
.kinds.two { grid-template-columns: repeat(2, 1fr); }
.kind { display: grid; grid-template-rows: auto 1fr; justify-items: start; gap: .7rem; padding: 1.2rem 1.25rem 1.4rem; line-height: 1.5; cursor: var(--cursor-pointer); }
.kind:has(input:focus-visible) { outline: 3px solid var(--color-gold); outline-offset: 7px; }
.plans { margin-top: 2.25rem; }
.later { margin-top: clamp(2.25rem, 5vw, 3.5rem); }
.build.first { margin-top: 0; }
.alone { position: static; width: min(22rem, 100%); }
.details { scroll-margin-top: 4.5rem; }
.block { padding-top: clamp(2.25rem, 5vw, 3.5rem); scroll-margin-top: 3rem; }


.build { display: grid; grid-template-columns: minmax(0, 1fr) 21rem; gap: 3rem; align-items: start; margin-top: clamp(2.5rem, 6vw, 4rem); }
aside { position: sticky; top: 6rem; display: grid; gap: 1rem; }

.request { margin: 1.75rem 4px 0; }
.account { display: grid; justify-items: center; gap: 1rem; text-align: center; }
.account p { margin: 0; max-width: 28rem; line-height: 1.65; }
.account .row { margin-top: .5rem; }
.pair { display: grid; grid-template-columns: 1fr 1fr; gap: 1.1rem; margin-block: 1.1rem; }
.pair .s-field { margin: 0; }
.send { margin-top: 1.5rem; font-size: 1.6rem; }

.thanks { position: relative; margin-top: 9rem; padding: clamp(2rem, 6vw, 3rem) clamp(1.25rem, 5vw, 3rem); text-align: center; }
.thanks .s-perch { left: 50%; transform: translateX(-50%); }
.thanks .s-lead { margin-inline: auto; }
.slip { width: min(22rem, 100% - 8px); margin: 2rem auto 2.25rem; text-align: start; }
.link { display: flex; align-items: center; gap: .75rem; margin-top: 1rem; padding: .6rem .75rem; background: var(--color-well); border: 3px dashed var(--color-accent); }
.link code { flex: 1; min-width: 0; font-family: var(--font-code); font-size: .9rem; overflow-wrap: anywhere; }
.keep { margin: 1.75rem 0 0; }
.row { display: flex; flex-wrap: wrap; justify-content: center; gap: .75rem; margin-top: 1.75rem; }

/* Two even rows instead of four cards and two. */
@media (min-width: 1101px) { .kinds:has(> :nth-child(5)) { grid-template-columns: repeat(3, 1fr); } }
@media (max-width: 1100px) { .services { grid-template-columns: 1fr 1fr; } }
@media (max-width: 760px) { .kinds, .kinds.two { grid-template-columns: 1fr; } }
@media (max-width: 900px) { .build { grid-template-columns: 1fr; gap: 2rem; } aside { position: static; } }
@media (max-width: 560px) {
  .services { grid-template-columns: 1fr; }
  .service { grid-template-columns: auto 1fr; grid-template-rows: none; column-gap: 1.1rem; row-gap: .5rem; }
  .service > svg { grid-row: 1 / 3; }
  .pair { grid-template-columns: 1fr; }
}
</style>
