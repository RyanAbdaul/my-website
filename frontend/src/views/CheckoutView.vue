<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PaymentForm from '@/components/site/PaymentForm.vue'
import PaymentStatusCard from '@/components/site/PaymentStatusCard.vue'
import Phrase from '@/components/site/Phrase.vue'
import { api } from '@/lib/api'
import { price } from '@/lib/format'
import { t } from '@/lib/i18n'
import type { Course, MyPayment, PaymentOptions } from '@/lib/types'

const route = useRoute()
const router = useRouter()
const courseId = String(route.params.courseId)

const course = ref<Course | null>(null)
const options = ref<PaymentOptions | null>(null)
const error = ref('')
/** The student's latest payment for this course, if any. */
const payment = ref<MyPayment | null>(null)
const retrying = ref(false)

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
})

onMounted(async () => {
  try {
    const [details, paymentOptions, enrolled] = await Promise.all([
      api<Course>(`/courses/${courseId}`),
      api<PaymentOptions>('/payments/methods'),
      api<boolean>(`/enrollments/courses/${courseId}/me`).catch(() => false),
      refreshPayment(),
    ])
    // The first visit after the approval is for the treasure chest; after that the course page is more useful.
    const fresh = enrolled && payment.value?.status === 'APPROVED' && !opened(payment.value.id)
    if (!fresh && (enrolled || Number(details.price) === 0)) return void router.replace(`/courses/${courseId}`)
    // Approved once, but access was removed since: they can buy it again.
    if (!enrolled && payment.value?.status === 'APPROVED') payment.value = null
    // On hold: nobody new can buy it, and its page says so. A payment that waits is still shown.
    if (!fresh && details.status === 'ON_HOLD' && payment.value?.status !== 'PENDING') return void router.replace(`/courses/${courseId}`)
    course.value = details
    options.value = paymentOptions
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : t('Could not load the checkout.')
  }
})

const chestKey = (id: string) => `chest-opened:${id}`
function opened(id: string) {
  try {
    return localStorage.getItem(chestKey(id)) !== null
  } catch {
    return true
  }
}
watch(() => payment.value?.status === 'APPROVED' && course.value && payment.value.id, (id) => {
  if (!id) return
  try {
    localStorage.setItem(chestKey(id), 'yes')
  } catch {
    /* storage blocked: next time the course page opens */
  }
})

async function send(form: FormData) {
  form.append('courseId', courseId)
  payment.value = await api<MyPayment>('/payments', { method: 'POST', body: form })
  retrying.value = false
}
</script>

<template>
  <section class="s-section">
    <div class="s-narrow">
      <RouterLink :to="`/courses/${courseId}`" class="s-back"><PixelIcon name="left" />{{ t('Back to the course') }}</RouterLink>

      <!-- Sent: waiting for approval, or approved -->
      <PaymentStatusCard v-if="payment && (payment.status === 'PENDING' || payment.status === 'APPROVED')" :payment="payment" :cover="course?.thumbnailLink" :review-time="options?.reviewTime ?? '24–48 hours'" />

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

        <PaymentForm v-else-if="options && course" :options="options" :amount="Number(course.price)" ask-phone :send="send" />

        <div v-else-if="error" class="s-error" role="alert">{{ error }}</div>
        <div v-else class="s-skeleton" style="height: 420px; margin-top: 2rem" />
      </template>
    </div>
  </section>
</template>

<style scoped>
.price { color: var(--color-gold); }
.refused { display: grid; justify-items: start; gap: 1.1rem; margin-top: 1.75rem; }
.refused p { margin: 0; }
</style>
