<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '@/lib/api'
import { price } from '@/lib/format'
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
const done = ref<MyPayment | null>(null)
const copied = ref(false)

const clean = (value: string) => value.replace(/[\s-]/g, '')
const senderValid = computed(() => {
  if (!senderAccount.value.trim()) return false
  return method.value?.method === 'VODAFONE_CASH' ? EGYPT_MOBILE.test(clean(senderAccount.value)) : true
})
const phoneValid = computed(() => EGYPT_MOBILE.test(clean(contactPhone.value)))
const ready = computed(() => !!method.value && senderValid.value && phoneValid.value && !!receipt.value && !busy.value)

onMounted(async () => {
  try {
    const [details, paymentOptions, enrolled] = await Promise.all([
      api<Course>(`/courses/${courseId}`),
      api<PaymentOptions>('/payments/methods'),
      api<boolean>(`/enrollments/courses/${courseId}/me`).catch(() => false),
    ])
    if (enrolled || Number(details.price) === 0) return void router.replace(`/courses/${courseId}`)
    course.value = details
    options.value = paymentOptions
    method.value = paymentOptions.methods[0] ?? null
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : 'Could not load the checkout.'
  }
})

function pick(file: File | undefined | null) {
  error.value = ''
  if (!file) return
  if (!['image/png', 'image/jpeg', 'image/webp'].includes(file.type)) return void (error.value = 'Please upload a JPG, PNG or WebP screenshot.')
  if (file.size > MAX_BYTES) return void (error.value = 'The screenshot must be 5 MB or smaller.')
  if (receiptPreview.value) URL.revokeObjectURL(receiptPreview.value)
  receipt.value = file
  receiptPreview.value = URL.createObjectURL(file)
}
function onDrop(event: DragEvent) {
  dragging.value = false
  pick(event.dataTransfer?.files[0])
}
async function copyReceiver() {
  if (!method.value?.receiver) return
  await navigator.clipboard.writeText(method.value.receiver).catch(() => undefined)
  copied.value = true
  setTimeout(() => (copied.value = false), 2000)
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
    done.value = await api<MyPayment>('/payments', { method: 'POST', body: form })
    window.scrollTo({ top: 0 })
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : 'Your payment could not be sent. Please try again.'
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <section class="s-section">
    <div class="s-narrow">
      <RouterLink :to="`/courses/${courseId}`" class="s-small s-muted" style="text-decoration: none">← Back to the course</RouterLink>

      <!-- Success -->
      <div v-if="done" class="s-card s-card-pad success">
        <div class="check" aria-hidden="true">✓</div>
        <h1 class="s-h2">Payment sent — thank you!</h1>
        <p class="s-lead" style="margin-inline: auto">
          We'll check your {{ done.method === 'INSTAPAY' ? 'InstaPay' : 'Vodafone Cash' }} payment of <b>{{ price(done.amount, done.currency) }}</b>
          and open <b>{{ done.courseTitle }}</b> for you within {{ options?.reviewTime ?? '24–48 hours' }}.
        </p>
        <div class="row" style="justify-content: center; margin-top: 1.5rem">
          <RouterLink to="/learn#payments" class="s-btn s-btn-primary">Track my payment</RouterLink>
          <RouterLink to="/courses" class="s-btn">Browse more courses</RouterLink>
        </div>
      </div>

      <template v-else>
        <h1 class="s-h1" style="font-size: clamp(2.2rem, 5vw, 3.4rem)">Buy “{{ course?.title ?? '…' }}”</h1>
        <p v-if="course" class="s-lead">Pay <b class="price">{{ price(course.price, options?.currency) }}</b> with InstaPay or Vodafone Cash, upload a screenshot, and you'll get access within {{ options?.reviewTime ?? '24–48 hours' }}.</p>

        <div v-if="options && !options.methods.length" class="s-card s-empty" style="margin-top: 2rem">
          <b>Payments are paused right now</b>Please message us on WhatsApp and we'll help you get access.
        </div>

        <form v-else-if="options && course" class="steps" @submit.prevent="submit">
          <!-- Step 1 -->
          <fieldset class="s-card s-card-pad step">
            <legend><span class="n">1</span>Choose how you'll pay</legend>
            <div class="methods">
              <label v-for="option in options.methods" :key="option.method" class="method" :class="{ on: method?.method === option.method }">
                <input v-model="method" type="radio" name="method" :value="option" class="s-sr-only" />
                <span class="logo" :class="option.method === 'INSTAPAY' ? 'instapay' : 'vodafone'">{{ option.method === 'INSTAPAY' ? 'IP' : 'VF' }}</span>
                <b>{{ option.label }}</b>
              </label>
            </div>
          </fieldset>

          <!-- Step 2 -->
          <fieldset v-if="method" class="s-card s-card-pad step">
            <legend><span class="n">2</span>Send exactly {{ price(course.price, options.currency) }}</legend>
            <p class="s-muted" style="margin: 0 0 1rem">{{ method.instructions }}</p>
            <div class="receiver">
              <div>
                <span class="s-small s-muted">{{ method.method === 'INSTAPAY' ? 'Send to (InstaPay)' : 'Vodafone Cash number' }}</span>
                <b class="mono">{{ method.receiver ?? method.receiverPhone }}</b>
                <span v-if="method.receiver && method.receiverPhone" class="s-small s-muted">or phone {{ method.receiverPhone }}</span>
                <span v-if="method.accountName" class="s-small s-muted">Name: {{ method.accountName }}</span>
              </div>
              <button type="button" class="s-btn s-btn-sm" @click="copyReceiver">{{ copied ? 'Copied ✓' : 'Copy' }}</button>
            </div>
          </fieldset>

          <!-- Step 3 -->
          <fieldset v-if="method" class="s-card s-card-pad step">
            <legend><span class="n">3</span>Tell us about your payment</legend>
            <label class="s-field">
              <span class="s-label">{{ method.senderAccountLabel }}</span>
              <input v-model="senderAccount" class="s-input" :placeholder="method.senderAccountHint" required :inputmode="method.method === 'VODAFONE_CASH' ? 'tel' : 'text'" autocomplete="off" />
              <span v-if="senderAccount && !senderValid" class="s-hint" style="color: #fca5a5">Enter the Egyptian mobile number of the wallet you paid from.</span>
              <span v-else class="s-hint">We use this to find your transfer — and to send the money back if something goes wrong.</span>
            </label>
            <label class="s-field">
              <span class="s-label">Your phone number</span>
              <input v-model="contactPhone" class="s-input" type="tel" inputmode="tel" placeholder="01xxxxxxxxx" required autocomplete="tel" />
              <span v-if="contactPhone && !phoneValid" class="s-hint" style="color: #fca5a5">Enter an Egyptian mobile number, e.g. 01012345678.</span>
              <span v-else class="s-hint">In case we need to reach you about this payment.</span>
            </label>

            <div class="s-field">
              <span class="s-label">Screenshot of the successful payment</span>
              <label class="drop" :class="{ dragging, has: !!receipt }" @dragover.prevent="dragging = true" @dragleave="dragging = false" @drop.prevent="onDrop">
                <input type="file" accept="image/png,image/jpeg,image/webp" class="s-sr-only" @change="pick(($event.target as HTMLInputElement).files?.[0])" />
                <img v-if="receiptPreview" :src="receiptPreview" alt="Your receipt" />
                <span v-else><b>Click to upload</b> or drag the screenshot here<br /><small class="s-muted">JPG, PNG or WebP · up to 5 MB</small></span>
              </label>
              <span v-if="receipt" class="s-hint">{{ receipt.name }} — click the image to choose another.</span>
            </div>

            <label class="s-field">
              <span class="s-label">Note (optional)</span>
              <textarea v-model="note" class="s-textarea" maxlength="1000" placeholder="Anything we should know? e.g. paid from a family member's wallet" />
            </label>
          </fieldset>

          <p v-if="error" class="s-error" role="alert">{{ error }}</p>
          <button class="s-btn s-btn-primary s-btn-block big" :disabled="!ready">{{ busy ? 'Sending…' : 'Send payment for review' }}</button>
          <p class="s-hint" style="text-align: center">We review every payment by hand, usually much sooner than {{ options.reviewTime }}.</p>
        </form>

        <div v-else-if="error" class="s-error" role="alert">{{ error }}</div>
        <div v-else class="s-skeleton" style="height: 420px; margin-top: 2rem" />
      </template>
    </div>
  </section>
</template>

<style scoped>
.price { color: var(--color-ink); }
.steps { display: grid; gap: 1rem; margin-top: 2rem; }
.step { border: 1px solid color-mix(in srgb, var(--color-ink) 11%, transparent); margin: 0; min-width: 0; }
legend { display: flex; align-items: center; gap: .7rem; padding: 0; margin-bottom: 1rem; font-family: var(--font-serif); font-weight: 700; font-size: 1.2rem; float: left; width: 100%; }
legend + * { clear: both; }
.n { display: inline-grid; place-items: center; width: 1.9rem; height: 1.9rem; border-radius: .6rem; background: var(--color-primary); color: #fff; font-family: var(--font-sans); font-size: .9rem; }
.methods { display: grid; gap: .75rem; grid-template-columns: repeat(auto-fit, minmax(12rem, 1fr)); }
.method { display: flex; align-items: center; gap: .8rem; padding: 1rem; border-radius: 1rem; border: 1.5px solid color-mix(in srgb, var(--color-ink) 14%, transparent); cursor: pointer; transition: border-color .2s, background .2s; }
.method.on { border-color: var(--color-accent); background: color-mix(in srgb, var(--color-primary) 12%, transparent); }
.method:has(input:focus-visible) { outline: 2px solid var(--color-accent); outline-offset: 2px; }
.logo { display: grid; place-items: center; width: 2.6rem; height: 2.6rem; border-radius: .75rem; font-weight: 800; font-size: .85rem; color: #fff; }
.logo.instapay { background: linear-gradient(135deg, #4b2bd9, #8b3fe0); }
.logo.vodafone { background: #e60000; }
.receiver { display: flex; align-items: center; justify-content: space-between; gap: 1rem; padding: 1rem 1.1rem; border-radius: 1rem; background: var(--color-canvas); border: 1px dashed color-mix(in srgb, var(--color-accent) 50%, transparent); }
.receiver > div { display: grid; gap: .2rem; }
.mono { font-family: ui-monospace, Menlo, monospace; font-size: 1.25rem; letter-spacing: .02em; }
.drop { display: grid; place-items: center; min-height: 9rem; padding: 1rem; border-radius: 1rem; text-align: center; cursor: pointer; border: 1.5px dashed color-mix(in srgb, var(--color-ink) 22%, transparent); line-height: 1.6; transition: border-color .2s, background .2s; }
.drop:hover, .drop.dragging { border-color: var(--color-accent); background: color-mix(in srgb, var(--color-primary) 8%, transparent); }
.drop:has(input:focus-visible) { outline: 2px solid var(--color-accent); }
.drop img { max-height: 18rem; max-width: 100%; border-radius: .7rem; }
.big { padding: 1rem; font-size: 1.05rem; margin-top: .5rem; }
.success { margin-top: 1.5rem; text-align: center; padding: clamp(2rem, 6vw, 3.5rem); }
.check { width: 4rem; height: 4rem; margin: 0 auto 1rem; display: grid; place-items: center; border-radius: 50%; font-size: 2rem; background: color-mix(in srgb, #34d399 18%, transparent); color: #6ee7b7; }
.row { display: flex; flex-wrap: wrap; gap: .75rem; }
</style>
