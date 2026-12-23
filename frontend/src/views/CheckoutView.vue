<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PaymentStatusCard from '@/components/site/PaymentStatusCard.vue'
import Phrase from '@/components/site/Phrase.vue'
import { api } from '@/lib/api'
import { formatDate, price } from '@/lib/format'
import { t } from '@/lib/i18n'
import type { Course, MyPayment, PaymentMethodInfo, PaymentOptions } from '@/lib/types'

const EGYPT_MOBILE = /^(\+20|0020)?0?1[0125]\d{8}$/
const MAX_BYTES = 5 * 1024 * 1024

const route = useRoute()
const router = useRouter()
const courseId = String(route.params.courseId)

const course = ref<Course | null>(null)
const options = ref<PaymentOptions | null>(null)
const method = ref<PaymentMethodInfo | null>(null)
const senderAccount = ref('')
const contactPhone = ref('')
const note = ref('')
const receipt = ref<File | null>(null)
const receiptPreview = ref('')
const dragging = ref(false)
const busy = ref(false)
const error = ref('')
/** The student's latest payment for this course, if any. */
const payment = ref<MyPayment | null>(null)
const confirmed = ref(false)
const retrying = ref(false)
const copied = ref('')
const receivers = computed(() => [method.value?.receiver, method.value?.receiverPhone].filter((value): value is string => !!value))

const clean = (value: string) => value.replace(/[\s-]/g, '')
const senderValid = computed(() => {
  if (!senderAccount.value.trim()) return false
  return method.value?.method === 'VODAFONE_CASH' ? EGYPT_MOBILE.test(clean(senderAccount.value)) : true
})
const phoneValid = computed(() => EGYPT_MOBILE.test(clean(contactPhone.value)))
const ready = computed(() => !!method.value && senderValid.value && phoneValid.value && !!receipt.value && confirmed.value && !busy.value)
/** What still stops the form from being sent, in the order of the steps. */
const missing = computed(() => {
  if (!method.value) return t('Choose how you will pay.')
  if (!receipt.value) return t('Upload the screenshot of your transfer.')
  if (!confirmed.value) return t('Confirm that the screenshot shows the date and the amount.')
  if (!senderValid.value) return t('Enter the account you paid from.')
  if (!phoneValid.value) return t('Enter your phone number.')
  return ''
})

// Waiting for approval: look for news every 30 seconds while the tab is open.
const POLL_MS = 30_000
let timer: ReturnType<typeof setInterval> | undefined
async function refreshPayment() {
  const mine = await api<MyPayment[]>('/payments/me').catch(() => null)
  if (mine) payment.value = mine.find((item) => item.courseId === courseId) ?? null
}
function onVisible() {
  if (document.visibilityState === 'visible' && payment.value?.status === 'PENDING') void refreshPayment()
}
onMounted(() => {
  timer = setInterval(onVisible, POLL_MS)
  document.addEventListener('visibilitychange', onVisible)
})
onBeforeUnmount(() => {
  clearInterval(timer)
  document.removeEventListener('visibilitychange', onVisible)
  if (receiptPreview.value) URL.revokeObjectURL(receiptPreview.value)
})

onMounted(async () => {
  try {
    const [details, paymentOptions, enrolled] = await Promise.all([
      api<Course>(`/courses/${courseId}`),
      api<PaymentOptions>('/payments/methods'),
      api<boolean>(`/enrollments/courses/${courseId}/me`).catch(() => false),
      refreshPayment(),
    ])
    if (enrolled || Number(details.price) === 0) return void router.replace(`/courses/${courseId}`)
    // Approved once, but access was removed since: they can buy it again.
    if (payment.value?.status === 'APPROVED') payment.value = null
    course.value = details
    options.value = paymentOptions
    method.value = paymentOptions.methods[0] ?? null
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : t('Could not load the checkout.')
  }
})

function pick(file: File | undefined | null) {
  error.value = ''
  if (!file) return
  if (!['image/png', 'image/jpeg', 'image/webp'].includes(file.type)) return void (error.value = t('Please upload a JPG, PNG or WebP screenshot.'))
  if (file.size > MAX_BYTES) return void (error.value = t('The screenshot must be 5 MB or smaller.'))
  if (receiptPreview.value) URL.revokeObjectURL(receiptPreview.value)
  receipt.value = file
  confirmed.value = false
  receiptPreview.value = URL.createObjectURL(file)
}
function onDrop(event: DragEvent) {
  dragging.value = false
  pick(event.dataTransfer?.files[0])
}
async function copyReceiver(value: string) {
  try {
    await navigator.clipboard.writeText(value)
  } catch {
    return // Not allowed by the browser: the text can still be selected by hand.
  }
  copied.value = value
  setTimeout(() => (copied.value = ''), 2000)
}

async function submit() {
  if (!ready.value || !method.value || !receipt.value) return
  busy.value = true
  error.value = ''
  const form = new FormData()
  form.append('courseId', courseId)
  form.append('method', method.value.method)
  form.append('senderAccount', senderAccount.value.trim())
  form.append('contactPhone', clean(contactPhone.value))
  if (note.value.trim()) form.append('note', note.value.trim())
  form.append('receipt', receipt.value)
  try {
    payment.value = await api<MyPayment>('/payments', { method: 'POST', body: form })
    retrying.value = false
    window.scrollTo({ top: 0 })
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : t('Your payment could not be sent. Please try again.')
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <section class="s-section">
    <div class="s-narrow">
      <RouterLink :to="`/courses/${courseId}`" class="s-back"><PixelIcon name="left" />{{ t('Back to the course') }}</RouterLink>

      <!-- Sent: waiting for approval, or approved -->
      <PaymentStatusCard v-if="payment && (payment.status === 'PENDING' || payment.status === 'APPROVED')" :payment="payment" :review-time="options?.reviewTime ?? '24–48 hours'" />

      <!-- Not accepted: say why before asking again -->
      <div v-else-if="payment && !retrying" class="s-card s-card-pad refused">
        <h1 class="s-h2">{{ payment.status === 'REFUNDED' ? t('Your payment was returned') : t('Your payment wasn\'t accepted') }}</h1>
        <p v-if="payment.adminNote" class="s-notice s-notice-danger" dir="auto">{{ payment.adminNote }}</p>
        <p class="s-muted">{{ payment.status === 'REFUNDED' ? t('We sent your money back.') : t('If the money left your account, we will send it back to you.') }} {{ t('You can send a new payment when you\'re ready.') }}</p>
        <button class="s-btn s-btn-primary" @click="retrying = true">{{ t('Pay again') }}</button>
      </div>

      <template v-else>
        <h1 class="s-h1" style="margin-top: 1.5rem; font-size: clamp(2.75rem, 6vw, 4.25rem)">{{ t('Buy {course}', { course: course?.title ?? '…' }) }}</h1>
        <p v-if="course" class="s-lead"><Phrase text="Pay {price} by transfer, send us a screenshot, and wait for approval. The course opens within {time}.">
          <template #price><b class="price">{{ price(course.price, options?.currency) }}</b></template>
          <template #time>{{ t(options?.reviewTime ?? '24–48 hours') }}</template>
        </Phrase></p>

        <div v-if="options && !options.methods.length" class="s-card s-empty" style="margin-top: 2rem">
          <b>{{ t('Payments are paused right now') }}</b>{{ t('Please message us on WhatsApp and we\'ll help you get access.') }}
        </div>

        <form v-else-if="options && course" class="steps" @submit.prevent="submit">
          <!-- Step 1 -->
          <fieldset class="s-card s-card-pad step">
            <legend><span class="n">1</span>{{ t('Choose how you\'ll pay') }}</legend>
            <div class="methods">
              <label v-for="option in options.methods" :key="option.method" class="method" :class="{ on: method?.method === option.method }">
                <input v-model="method" type="radio" name="method" :value="option" class="s-sr-only" />
                <span class="logo" :class="option.method === 'INSTAPAY' ? 'instapay' : 'vodafone'">{{ option.method === 'INSTAPAY' ? 'IP' : 'VF' }}</span>
                <b>{{ t(option.label) }}</b>
              </label>
            </div>
          </fieldset>

          <!-- Step 2 -->
          <fieldset v-if="method" class="s-card s-card-pad step">
            <legend><span class="n">2</span>{{ t('Transfer exactly {price}', { price: price(course.price, options.currency) }) }}</legend>
            <p class="s-muted" style="margin: 0 0 1rem">{{ t(method.instructions) }}</p>
            <div class="receiver">
              <figure v-if="method.qrUrl" class="qr">
                <a :href="method.qrUrl" target="_blank" rel="noopener"><img :src="method.qrUrl" :alt="t('{app} QR code', { app: t(method.label) })" /></a>
                <figcaption class="s-small s-muted">{{ t('Scan it with your {app} app.', { app: t(method.label) }) }}<template v-if="receivers.length">{{ ` ${t('Paying from this phone? Copy the details instead.')}` }}</template></figcaption>
              </figure>
              <div class="accounts">
                <div v-for="(value, index) in receivers" :key="value" class="account">
                  <div>
                    <span class="s-small s-muted">{{ index ? t('Or to this phone number') : method.method === 'INSTAPAY' ? t('Send to (InstaPay)') : t('Vodafone Cash number') }}</span>
                    <b class="mono" dir="ltr">{{ value }}</b>
                  </div>
                  <button type="button" class="s-btn s-btn-sm" :aria-label="t('Copy {value}', { value })" @click="copyReceiver(value)">{{ copied === value ? t('Copied') : t('Copy') }}</button>
                </div>
                <span v-if="method.accountName" class="s-small s-muted">{{ t('Name: {name}', { name: method.accountName }) }}</span>
              </div>
            </div>
          </fieldset>

          <!-- Step 3 -->
          <fieldset v-if="method" class="s-card s-card-pad step">
            <legend><span class="n">3</span>{{ t('Upload a screenshot of the transfer') }}</legend>
            <div class="proof">
              <figure class="sample">
                <div class="phone" aria-hidden="true">
                  <PixelIcon name="check" class="tick" />
                  <span>{{ t('Transfer sent') }}</span>
                  <b class="mark">{{ price(course.price, options.currency) }}</b>
                  <span class="mark">{{ formatDate(new Date().toISOString()) }}</span>
                  <i /><i />
                </div>
                <figcaption class="s-hint"><Phrase text="It must show the {amount} and the {date}."><template #amount><b>{{ t('amount') }}</b></template><template #date><b>{{ t('date') }}</b></template></Phrase></figcaption>
              </figure>
              <div class="upload">
                <label class="drop" :class="{ dragging, has: !!receipt }" @dragover.prevent="dragging = true" @dragleave="dragging = false" @drop.prevent="onDrop">
                  <input type="file" accept="image/png,image/jpeg,image/webp" class="s-sr-only" :aria-label="t('Screenshot of the transfer')" @change="pick(($event.target as HTMLInputElement).files?.[0])" />
                  <img v-if="receiptPreview" :src="receiptPreview" :alt="t('Your screenshot')" />
                  <span v-else><b>{{ t('Click to upload') }}</b> {{ t('or drag the screenshot here') }}<br /><small class="s-muted">{{ t('JPG, PNG or WebP, up to 5 MB') }}</small></span>
                </label>
                <span v-if="receipt" class="s-hint"><bdi>{{ receipt.name }}</bdi>. {{ t('Click the image to choose another.') }}</span>
                <label v-if="receipt" class="s-check">
                  <input v-model="confirmed" type="checkbox" />
                  <span>{{ t('I can read the date and {price} in this screenshot', { price: price(course.price, options.currency) }) }}</span>
                </label>
              </div>
            </div>
          </fieldset>

          <!-- Step 4 -->
          <fieldset v-if="method" class="s-card s-card-pad step">
            <legend><span class="n">4</span>{{ t('Tell us who paid') }}</legend>
            <label class="s-field">
              <span class="s-label">{{ t(method.senderAccountLabel) }}</span>
              <input v-model="senderAccount" class="s-input" :placeholder="t(method.senderAccountHint)" required :inputmode="method.method === 'VODAFONE_CASH' ? 'tel' : 'text'" autocomplete="off" />
              <span v-if="senderAccount && !senderValid" class="s-hint" style="color: var(--color-danger)">{{ t('Enter the Egyptian mobile number of the wallet you paid from.') }}</span>
              <span v-else class="s-hint">{{ t('We use this to find your transfer, and to send the money back if something goes wrong.') }}</span>
            </label>
            <label class="s-field">
              <span class="s-label">{{ t('Your phone number') }}</span>
              <input v-model="contactPhone" class="s-input" type="tel" inputmode="tel" placeholder="01xxxxxxxxx" required autocomplete="tel" />
              <span v-if="contactPhone && !phoneValid" class="s-hint" style="color: var(--color-danger)">{{ t('Enter an Egyptian mobile number, e.g. 01012345678.') }}</span>
              <span v-else class="s-hint">{{ t('In case we need to reach you about this payment.') }}</span>
            </label>
            <label class="s-field">
              <span class="s-label">{{ t('Note (optional)') }}</span>
              <textarea v-model="note" class="s-textarea" dir="auto" maxlength="1000" :placeholder="t('Anything we should know? e.g. paid from a family member\'s wallet')" />
            </label>
          </fieldset>

          <p v-if="error" class="s-error" role="alert">{{ error }}</p>
          <button class="s-btn s-btn-primary s-btn-block big" :disabled="!ready">{{ busy ? t('Sending…') : t('Send for approval') }}</button>
          <p class="s-hint next" aria-live="polite">{{ missing || t('Ready to send. We check every payment by hand, within {time}.', { time: t(options.reviewTime) }) }}</p>
        </form>

        <div v-else-if="error" class="s-error" role="alert">{{ error }}</div>
        <div v-else class="s-skeleton" style="height: 420px; margin-top: 2rem" />
      </template>
    </div>
  </section>
</template>

<style scoped>
.price { color: var(--color-gold); }
.steps { display: grid; gap: 1.5rem; margin: 2.25rem 0 0; }
.step { border: 0; margin: 0; min-width: 0; }
legend { display: flex; align-items: center; gap: .9rem; padding: 0; margin-bottom: 1.1rem; font-family: var(--font-pixel); font-weight: 500; font-size: 1.75rem; line-height: 1; float: left; width: 100%; }
legend + * { clear: both; }
.n { --px: 3px; display: inline-grid; place-items: center; flex: none; width: 2.1rem; height: 2.1rem; margin: 3px; background: var(--color-gold); box-shadow: var(--outline), inset 0 -3px 0 #c07a12; color: #000; font-weight: 700; font-size: 1.5rem; line-height: 1; }
.methods { display: grid; gap: 1rem; grid-template-columns: repeat(auto-fit, minmax(12rem, 1fr)); padding: 4px; }
.method { display: flex; align-items: center; gap: .9rem; padding: .9rem 1rem; background: var(--color-well); box-shadow: var(--outline); font-family: var(--font-pixel); font-size: 1.5rem; line-height: 1; cursor: var(--cursor-pointer); }
.method b { font-weight: 500; }
.method:hover { background: var(--color-surface-raised); }
.method.on { --line-color: var(--color-gold); background: var(--color-surface-raised); }
.method:has(input:focus-visible) { outline: 3px solid var(--color-gold); outline-offset: 7px; }
.logo { display: grid; place-items: center; width: 2.6rem; height: 2.6rem; font-weight: 700; font-size: 1.5rem; color: #fff; }
.logo.instapay { background: #6a35dd; }
.logo.vodafone { background: #e60000; }
.receiver { display: flex; flex-wrap: wrap; align-items: center; gap: 1.25rem 1.5rem; padding: 1rem 1.1rem; background: var(--color-well); border: 3px dashed var(--color-accent); }
.qr { flex: none; width: 12.5rem; margin: 4px; }
.qr img { display: block; box-sizing: border-box; width: 100%; max-height: 18rem; padding: .6rem; object-fit: contain; background: #fff; box-shadow: var(--outline); }
.qr figcaption { margin-top: .8rem; line-height: 1.5; }
.accounts { flex: 1 1 14rem; display: grid; gap: 1.1rem; min-width: 0; }
.account { display: flex; align-items: center; justify-content: space-between; gap: 1rem; }
.account > div { display: grid; gap: .2rem; min-width: 0; }
.mono { font-family: var(--font-code); font-size: 1.25rem; overflow-wrap: anywhere; }
.drop { display: grid; place-items: center; min-height: 9rem; margin-top: 3px; padding: 1rem; text-align: center; cursor: var(--cursor-pointer); background: var(--color-well); border: 3px dashed #6d55a3; line-height: 1.6; }
.drop:hover, .drop.dragging { border-color: var(--color-gold); }
.drop:has(input:focus-visible) { outline: 3px solid var(--color-gold); outline-offset: 3px; }
.drop img { max-height: 18rem; max-width: 100%; }
.big { padding-block: 1rem 1.2rem; font-size: 1.7rem; }
.next { text-align: center; }
.proof { display: grid; grid-template-columns: 11rem 1fr; gap: 1.5rem; align-items: start; }
.sample { margin: 4px; }
.phone { display: grid; justify-items: center; gap: .5rem; padding: 1.1rem .75rem 1.25rem; background: #f2ecff; color: #2b1759; box-shadow: var(--outline), inset 0 8px 0 #565d73; font-family: var(--font-pixel); font-weight: 450; font-size: 1.2rem; line-height: 1; }
.phone .tick { margin-top: .5rem; color: #25855a; }
.phone .mark { padding: .25rem .5rem; box-shadow: 0 0 0 3px #8328e6; background: #fff; font-weight: 500; }
.phone b.mark { font-size: 1.6rem; }
.phone i { width: 80%; height: 6px; background: #cbbce6; }
.upload { min-width: 0; }
.s-check { display: flex; align-items: flex-start; gap: .6rem; margin-top: 1rem; font-size: .95rem; line-height: 1.5; cursor: var(--cursor-pointer); }
.refused { display: grid; justify-items: start; gap: 1.1rem; margin-top: 1.75rem; }
.refused p { margin: 0; }
@media (max-width: 560px) { .account .mono { font-size: 1.05rem; } .proof { grid-template-columns: 1fr; } .sample { display: grid; grid-template-columns: 10rem 1fr; gap: 1rem; align-items: center; } }
</style>
