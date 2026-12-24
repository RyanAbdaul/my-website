<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import BillDownload from '@/components/site/BillDownload.vue'
import FilePicker from '@/components/site/FilePicker.vue'
import ProjectAdd from '@/components/site/ProjectAdd.vue'
import ProjectOffers from '@/components/site/ProjectOffers.vue'
import ProjectProgress from '@/components/site/ProjectProgress.vue'
import ProjectSteps from '@/components/site/ProjectSteps.vue'
import ProjectUpdates from '@/components/site/ProjectUpdates.vue'
import { api, ApiError } from '@/lib/api'
import { fileSize } from '@/lib/download'
import { formatDate, price } from '@/lib/format'
import { key, locale, t } from '@/lib/i18n'
import { lastBill, lineName, pricePer, projectBill, projectTitle, rememberBill, total } from '@/lib/services'
import type { ClientProject, MyPayment, ServicePayment } from '@/lib/types'

/** A client's own page: progress, what was agreed, payments and messages. Whoever has the link can open it. */
const requestId = String(useRoute().params.requestId)
const path = `/services/requests/${requestId}`
const project = ref<ClientProject | null>(null)
const payment = ref<ServicePayment | null>(null)
const failure = ref<'missing' | 'offline' | null>(null)

async function load() {
  ;[project.value, payment.value] = await Promise.all([api<ClientProject>(path), api<ServicePayment>(`/payments/services/${requestId}`)])
}
// News while the page is open: an answer, a new step, an approved payment.
let timer: ReturnType<typeof setInterval> | undefined
function refresh() {
  if (document.visibilityState === 'visible' && project.value && !busy.value) void load().catch(() => undefined)
}
onMounted(async () => {
  timer = setInterval(refresh, 10_000)
  document.addEventListener('visibilitychange', refresh)
  try {
    await load()
  } catch (reason) {
    failure.value = reason instanceof ApiError && reason.status < 500 ? 'missing' : 'offline'
  }
})
onBeforeUnmount(() => {
  clearInterval(timer)
  document.removeEventListener('visibilitychange', refresh)
})

const now = computed(() => {
  const terms = project.value?.terms
  if (project.value?.onHold && project.value.status !== 'DECLINED') return t('The work is paused for now.')
  switch (project.value?.status) {
    case 'NEW':
    case 'CONTACTED':
      if (terms && !terms.agreedAt) return t('Read the list of what you get below. Once you agree to it, you can pay.')
      return project.value.status === 'NEW' ? t('I got your request. Next I send you the list of what you get. Once you agree to it, you can pay.') : t('We\'re agreeing on the details.')
    case 'AGREED': return t('Everything is agreed. Building starts next.')
    case 'IN_PROGRESS': return t('I\'m building it now.')
    case 'REVIEW': return t('It\'s ready for you to look at. Tell me what to change, or that it\'s good.')
    case 'DONE': return t('It\'s delivered. If something breaks, report it here.')
    default: return t('I can\'t take this project. Write to me if you have a question.')
  }
})
/** A calendar day, the same one everywhere. */
const day = (value: string) => new Intl.DateTimeFormat(locale.value, { dateStyle: 'long', timeZone: 'UTC' }).format(new Date(value))
const time = (value: string) => new Intl.DateTimeFormat(locale.value, { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(value))

const PAYMENT_TEXT: Record<MyPayment['status'], string> = { PENDING: key('Under review'), APPROVED: key('Approved'), REJECTED: key('Not accepted'), REFUNDED: key('Refunded') }
const PAYMENT_TONE: Record<MyPayment['status'], string> = { PENDING: 's-chip-warn', APPROVED: 's-chip-ok', REJECTED: 's-chip-danger', REFUNDED: 's-chip-plain' }
const checking = computed(() => payment.value?.payments[0]?.status === 'PENDING')
/** What is owed now, unless a payment for it is on its way. */
const toPay = computed(() => (checking.value ? null : payment.value?.amount ?? null))
const bill = computed(() => project.value && payment.value && projectBill(project.value, payment.value))
/** The newest payment on the bill they have; a later one makes a new bill. */
const hasBill = ref(lastBill(requestId))
const newBill = computed(() => !!bill.value && bill.value.payments[0]!.id !== hasBill.value)
function billed() {
  rememberBill(requestId, bill.value!)
  hasBill.value = bill.value!.payments[0]!.id
}

/** The bar and the list belong to work that has begun, or has something to show. Right after a release the server can still be the older one, without updates. */
const building = computed(() => !!project.value?.updates && project.value.status !== 'DECLINED' && (project.value.status === 'IN_PROGRESS' || project.value.updates.length > 0))
const tab = ref<'MESSAGES' | 'ADD'>('MESSAGES')
const talk = ref<HTMLElement>()
/** What keeps running and costs something each month or year. */
const running = computed(() => project.value?.lines.filter((line) => line.period !== 'ONCE') ?? [])
const asked = computed(() => project.value?.changes.filter((change) => change.status === 'REQUESTED' || change.status === 'BUILDING').length ?? 0)
/** An answer can bring a new amount to pay. */
function changed(next: ClientProject) {
  project.value = next
  void load().catch(() => undefined)
}
async function showAdd() {
  tab.value = 'ADD'
  await nextTick()
  talk.value?.scrollIntoView({ block: 'start' })
}

// ------------------------------------------------------------ actions
const busy = ref(false)
const error = ref('')
const body = ref('')
const files = ref<File[]>([])
const problem = ref(false)
const composer = ref<HTMLTextAreaElement>()
const copied = ref(false)

async function act(action: () => Promise<ClientProject>) {
  busy.value = true
  error.value = ''
  try {
    project.value = await action()
    return true
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : t('Something went wrong.')
    return false
  } finally {
    busy.value = false
  }
}
/** Both have to be ticked before the yes: the list, and with a server the rule about its money. */
const readList = ref(false)
const knowsServer = ref(false)
const agreeError = ref('')
async function agree() {
  const agreed = await act(() => api<ClientProject>(`${path}/agree`, { method: 'POST' }))
  agreeError.value = error.value
  error.value = ''
  if (agreed) void load().catch(() => undefined) // Now there can be something to pay.
}
async function send() {
  const form = new FormData()
  form.append('body', body.value)
  form.append('problem', String(problem.value))
  for (const file of files.value) form.append('files', file)
  if (!(await act(() => api<ClientProject>(`${path}/messages`, { method: 'POST', body: form })))) return
  body.value = ''
  files.value = []
  problem.value = false
}
/** Before there is anything to try, there is nothing to report. */
const started = computed(() => ['IN_PROGRESS', 'REVIEW', 'DONE'].includes(project.value?.status ?? ''))
async function write(aboutProblem: boolean) {
  tab.value = 'MESSAGES'
  problem.value = aboutProblem
  await nextTick()
  composer.value?.scrollIntoView({ block: 'center' })
  composer.value?.focus({ preventScroll: true })
}
async function copyLink() {
  try {
    await navigator.clipboard.writeText(location.href)
  } catch {
    return // Not allowed by the browser: the address bar has the same link.
  }
  copied.value = true
  setTimeout(() => (copied.value = false), 2000)
}
</script>

<template>
  <section class="s-section">
    <div v-if="failure" class="s-narrow">
      <div class="s-card s-empty">
        <PixelMascot />
        <template v-if="failure === 'missing'"><b>{{ t('This project link doesn\'t work') }}</b>{{ t('Check that you copied all of it, or message me on WhatsApp.') }}</template>
        <template v-else><b>{{ t('The page couldn\'t be loaded') }}</b>{{ t('Check your connection and refresh the page.') }}</template>
      </div>
    </div>
    <div v-else-if="!project" class="s-container"><div class="s-skeleton" style="height: 420px" /></div>

    <div v-else class="s-container">
      <div class="s-head-row">
        <div>
          <h1 class="s-h1 title">{{ projectTitle(project) }}</h1>
          <p class="s-muted sent">{{ project.inAccount ? t('Requested on {date}. You find this page under My projects too, in the account that sent it.', { date: formatDate(project.createdAt) }) : t('Requested on {date}. This link is the only way back to this page, so keep it.', { date: formatDate(project.createdAt) }) }}</p>
        </div>
        <button class="s-btn s-btn-sm" @click="copyLink">{{ copied ? t('Copied') : t('Copy the link') }}</button>
      </div>

      <div class="s-card s-card-pad now">
        <ProjectSteps v-if="project.status !== 'DECLINED'" :status="project.status" :on-hold="project.onHold" :say="project.onHold ? undefined : project.updates?.[0]?.text" />
        <ProjectProgress v-if="building" :project="project" />
        <p class="s-h3 say" aria-live="polite">{{ now }}</p>
        <p v-if="project.onHold && project.holdReason && project.status !== 'DECLINED'" class="s-notice s-notice-warn"><b>{{ t('Why it\'s paused') }}</b><span dir="auto">{{ project.holdReason }}</span></p>
        <p v-if="project.waitingFor" class="s-notice s-notice-warn"><b>{{ t('I need this from you') }}</b><span dir="auto">{{ project.waitingFor }}</span></p>
        <div v-if="toPay" class="s-notice s-notice-warn"><b>{{ t('Waiting for your payment') }}</b><span>{{ t('You have {price} to pay. Once I approve your payment, you can download your bill here.', { price: price(toPay, payment!.currency) }) }}</span>
          <RouterLink :to="`/services/pay/${requestId}`" class="s-btn s-btn-primary s-btn-sm in-notice">{{ t('Pay now') }}</RouterLink></div>
        <p v-else-if="checking" class="s-notice s-notice-warn"><b>{{ t('Checking your payment') }}</b><span>{{ t('I got your {price}. Once I approve it, you can download your bill here.', { price: price(payment!.payments[0]!.amount, payment!.payments[0]!.currency) }) }}</span></p>
        <div v-if="bill && newBill && !checking && !toPay" class="s-notice s-notice-ok"><b>{{ bill.payments.length > 1 ? t('Your bill has changed') : t('Your bill is ready') }}</b><span>{{ bill.payments.length > 1 ? t('Download the new one and keep it with you, in case there is ever a problem.') : t('Download it and keep it with you, in case there is ever a problem.') }}</span>
          <BillDownload class="in-notice" :bill="bill" primary @done="billed" /></div>
        <div class="row">
          <a v-if="project.previewUrl" :href="project.previewUrl" target="_blank" rel="noopener noreferrer" class="s-btn s-btn-primary"><PixelIcon name="external" />{{ t('Try it') }}</a>
          <button class="s-btn" @click="write(started)"><PixelIcon name="chat" />{{ started ? t('Report a problem') : t('Write to me') }}</button>
          <button v-if="project.status !== 'DECLINED'" class="s-btn" @click="showAdd"><PixelIcon name="up" />{{ project.plan ? t('Add or upgrade') : t('Add something') }}</button>
        </div>
      </div>

      <ProjectOffers v-if="project.status !== 'DECLINED'" :path="path" :project="project" @update="changed" />

      <div class="columns">
        <div class="side">
          <ProjectUpdates v-if="building" :updates="project.updates" />
          <section v-if="project.terms" class="s-card s-card-pad">
            <h2 class="s-h3">{{ t('What we agreed on') }}</h2>
            <p class="words" dir="auto">{{ project.terms.included }}</p>
            <dl>
              <template v-if="project.terms.changeRounds != null"><dt>{{ t('Rounds of changes') }}</dt><dd>{{ t('{used} of {all} used', { used: project.terms.changeRoundsUsed, all: project.terms.changeRounds }) }}</dd></template>
              <template v-if="project.terms.deliveryDate"><dt>{{ t('Ready by') }}</dt><dd>{{ day(project.terms.deliveryDate) }}</dd></template>
              <template v-if="project.terms.refundRule"><dt>{{ t('Money back') }}</dt><dd dir="auto">{{ project.terms.refundRule }}</dd></template>
            </dl>
            <p v-if="project.terms.agreedAt" class="s-success"><PixelIcon name="check" /> {{ t('You agreed on {date}.', { date: formatDate(project.terms.agreedAt) }) }}</p>
            <template v-else-if="project.status !== 'DECLINED'">
              <label class="s-check tick"><input v-model="readList" type="checkbox" /><span>{{ t('I read the list, and I agree to all of it.') }}</span></label>
              <label v-if="project.plan" class="s-check tick"><input v-model="knowsServer" type="checkbox" /><span>{{ t('I know that the server money doesn\'t come back after 7 days.') }}</span></label>
              <button class="s-btn s-btn-primary s-btn-block agree" :disabled="busy || !readList || (!!project.plan && !knowsServer)" @click="agree">{{ t('I agree') }}</button>
              <p v-if="agreeError" class="s-error" role="alert">{{ agreeError }}</p>
              <p class="s-hint">{{ t('Something isn\'t right? Write to me instead, and I\'ll change it.') }}</p>
            </template>
          </section>

          <section v-if="payment && (project.payment !== 'NONE' || payment.amount != null || payment.payments.length)" class="s-card s-card-pad">
            <h2 class="s-h3">{{ t('Payments') }}</h2>
            <template v-if="payment.amount != null && !checking">
              <p class="due">{{ price(payment.amount, payment.currency) }}</p>
              <RouterLink :to="`/services/pay/${requestId}`" class="s-btn s-btn-primary s-btn-block">{{ t('Pay now') }}</RouterLink>
            </template>
            <template v-else-if="project.payment === 'LOCKED'">
              <p v-if="project.lockedAmount" class="due locked">{{ price(project.lockedAmount, payment.currency) }}</p>
              <button class="s-btn s-btn-block lock" disabled aria-describedby="payment-note"><PixelIcon name="lock" />{{ t('Pay now') }}</button>
              <p id="payment-note" class="s-hint">{{ project.lockedAmount ? t('Payment opens once we agree on the list.') : t('Payment opens once we agree on the list and the price.') }}</p>
            </template>
            <p v-else-if="!checking" class="s-hint">{{ t('There is nothing to pay now.') }}</p>
            <ul v-if="payment.payments.length">
              <li v-for="paid in payment.payments" :key="paid.id"><span>{{ price(paid.amount, paid.currency) }}<small class="s-muted">{{ formatDate(paid.createdAt) }}</small></span><span class="s-chip" :class="PAYMENT_TONE[paid.status]">{{ t(PAYMENT_TEXT[paid.status]) }}</span></li>
            </ul>
            <template v-if="bill">
              <BillDownload class="bill" :bill="bill" @done="billed" />
              <p class="s-hint">{{ t('Keep the bill with you, in case there is ever a problem.') }}</p>
            </template>
          </section>

          <section v-if="running.length" class="s-card s-card-pad">
            <h2 class="s-h3">{{ t('What you have') }}</h2>
            <ul>
              <li v-for="line in running" :key="line.code + line.en"><span dir="auto">{{ lineName(line) }}</span><span class="s-muted s-small">{{ pricePer(line.egp, line.period) }}</span></li>
            </ul>
            <p class="monthly"><span>{{ t('Every month') }}</span><b>{{ price(total(running, 'MONTH')) }}</b></p>
          </section>

          <details class="s-card s-card-pad">
            <summary class="s-h3">{{ t('Your request') }}</summary>
            <p class="words" dir="auto">{{ project.description }}</p>
          </details>
        </div>

        <section ref="talk" class="s-card s-card-pad talk">
          <div class="tabs" role="tablist">
            <button role="tab" :aria-selected="tab === 'MESSAGES'" @click="tab = 'MESSAGES'">{{ t('Messages') }}</button>
            <button v-if="project.status !== 'DECLINED' || project.changes.length" role="tab" :aria-selected="tab === 'ADD'" @click="tab = 'ADD'">{{ project.plan ? t('Add or upgrade') : t('Add something') }}<span v-if="asked" class="count">{{ asked }}</span></button>
          </div>
          <ProjectAdd v-if="tab === 'ADD'" :path="path" :project="project" :payment="payment" @update="changed" />
          <template v-else>
            <p class="s-hint">{{ t('I answer within one working day. My answer shows here.') }}</p>
            <ol v-if="project.messages.length">
              <li v-for="message in project.messages" :key="message.id" :class="{ mine: message.fromClient }">
                <span class="who">{{ message.fromClient ? t('You') : t('Ryan') }}<small class="s-muted">{{ time(message.createdAt) }}</small><span v-if="message.problem" class="s-chip s-chip-danger">{{ t('Problem') }}</span></span>
                <p v-if="message.body" class="words" dir="auto">{{ message.body }}</p>
                <a v-for="file in message.files" :key="file.url" :href="file.url" :download="file.name" class="file"><PixelIcon name="download" /><bdi>{{ file.name }}</bdi><small class="s-muted" dir="ltr">{{ fileSize(file.size) }}</small></a>
              </li>
            </ol>
            <form class="compose" @submit.prevent="send">
              <div class="kinds">
                <button type="button" class="s-chip" :aria-pressed="!problem" @click="problem = false">{{ t('Message') }}</button>
                <button type="button" class="s-chip" :aria-pressed="problem" @click="problem = true">{{ t('Problem') }}</button>
              </div>
              <textarea ref="composer" v-model="body" class="s-textarea" dir="auto" rows="4" maxlength="5000" :aria-label="t('Your message')" :placeholder="problem ? t('What did you do, what happened, and what did you expect?') : t('Write to me')" />
              <FilePicker v-model="files" />
              <p v-if="error" class="s-error" role="alert">{{ error }}</p>
              <button class="s-btn s-btn-primary" :disabled="busy || (!body.trim() && !files.length)">{{ problem ? t('Report the problem') : t('Send the message') }}</button>
            </form>
          </template>
        </section>
      </div>
    </div>
  </section>
</template>

<style scoped>
.title { font-size: clamp(2.75rem, 6vw, 4.25rem); }
.sent { margin: .9rem 0 0; max-width: 40rem; line-height: 1.6; }
.now { display: grid; justify-items: center; gap: 1.5rem; margin-top: 2rem; }
.now .steps { width: 100%; }
.say { max-width: 36rem; text-align: center; line-height: 1.2; }
.now .s-notice { margin: 0; width: min(36rem, 100%); box-sizing: border-box; }
.row { display: flex; flex-wrap: wrap; justify-content: center; gap: .75rem; }
.columns { display: grid; grid-template-columns: minmax(0, 1fr) 23rem; gap: 1.75rem; align-items: start; margin-top: 1.75rem; }
.side { order: 1; display: grid; gap: 1.75rem; }
.words { margin: 1rem 0 0; white-space: pre-wrap; overflow-wrap: anywhere; line-height: 1.65; }
dl { margin: 1.1rem 0 0; display: grid; gap: .25rem; line-height: 1.55; }
dt { font-family: var(--font-pixel); font-size: 1.2rem; line-height: 1.1; color: var(--color-muted-ink); }
dd { margin: 0 0 .7rem; overflow-wrap: anywhere; }
.agree { margin-top: 1rem; }
.tick { display: flex; align-items: flex-start; gap: .75rem; margin-top: 1rem; line-height: 1.55; cursor: var(--cursor-pointer); }
.due { margin: .9rem 0; font-family: var(--font-pixel); font-weight: 600; font-size: 2.5rem; line-height: 1; color: var(--color-gold); }
.locked { color: var(--color-muted-ink); }
.lock { margin-top: 1rem; }
.side ul { list-style: none; margin: 1.1rem 0 0; padding: 0; display: grid; gap: .8rem; }
.side li { display: flex; align-items: center; justify-content: space-between; gap: 1rem; }
.side li small { display: block; }
.bill { margin-top: 1.1rem; }
.in-notice { justify-self: start; margin-top: .5rem; }
summary { cursor: var(--cursor-pointer); }

.monthly { display: flex; justify-content: space-between; align-items: baseline; gap: 1rem; margin: 1rem 0 0; padding-top: .9rem; border-top: 3px solid var(--color-tertiary); }
.monthly b { font-family: var(--font-pixel); font-weight: 600; font-size: 1.7rem; line-height: 1; color: var(--color-gold); }
.talk { min-width: 0; scroll-margin-top: 5.5rem; }
.tabs { display: flex; flex-wrap: wrap; gap: 0 1.75rem; margin-bottom: 1.5rem; border-bottom: 3px solid var(--color-tertiary); }
.tabs button { position: relative; padding: 0 0 .9rem; background: none; border: 0; color: var(--color-muted-ink); font-family: var(--font-pixel); font-weight: 450; font-size: 1.7rem; line-height: 1.1; }
.tabs button:hover, .tabs button[aria-selected='true'] { color: var(--color-ink); }
.tabs button[aria-selected='true']::after { content: ''; position: absolute; inset: auto 0 -3px; height: 4px; background: var(--color-gold); }
.count { margin-inline-start: .5rem; padding: 0 .4rem; background: var(--color-gold); color: #000; font-size: 1.2rem; }
.talk ol { list-style: none; margin: 1.5rem 0 0; padding: 0; display: grid; gap: 1rem; }
.talk li { justify-self: start; max-width: min(34rem, 88%); padding: .8rem 1rem .95rem; background: var(--color-well); }
.talk li.mine { justify-self: end; background: var(--color-surface-raised); }
.who { display: flex; flex-wrap: wrap; align-items: center; gap: .3rem .7rem; font-weight: 600; }
.who small { font-weight: 400; }
.talk li .words { margin-top: .35rem; }
.file { display: flex; align-items: center; gap: .6rem; margin-top: .6rem; color: var(--color-accent); overflow-wrap: anywhere; }
.file:hover { color: var(--color-gold); }
.compose { display: grid; justify-items: start; gap: 1rem; margin-top: 1.75rem; padding-top: 1.5rem; border-top: 3px solid var(--color-tertiary); }
.compose > :not(.s-textarea) { width: 100%; box-sizing: border-box; }
.compose > .s-btn, .compose > .kinds { width: auto; }
.kinds { display: flex; gap: .5rem; }
@media (max-width: 960px) { .columns { grid-template-columns: minmax(0, 1fr); } .side { order: 0; } }
</style>
