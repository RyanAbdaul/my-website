<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import PaymentForm from '@/components/site/PaymentForm.vue'
import PaymentStatusCard from '@/components/site/PaymentStatusCard.vue'
import Phrase from '@/components/site/Phrase.vue'
import { api, ApiError } from '@/lib/api'
import { WHATSAPP } from '@/lib/contact'
import { price } from '@/lib/format'
import { t } from '@/lib/i18n'
import { projectBill, projectTitle, rememberBill } from '@/lib/services'
import type { ClientProject, PaymentOptions, ServicePayment } from '@/lib/types'

/** Where a client pays for a service. The link is private: its id comes with the request, and no account is needed. */
const requestId = String(useRoute().params.requestId)
const path = `/payments/services/${requestId}`
const page = ref<ServicePayment | null>(null)
const options = ref<PaymentOptions | null>(null)
const project = ref<ClientProject | null>(null)
const bill = computed(() => project.value && page.value && projectBill(project.value, page.value))
const failure = ref<'missing' | 'offline' | null>(null)
const retrying = ref(false)

const last = computed(() => page.value?.payments[0] ?? null)
/** Being checked; or approved, with nothing new to pay since. */
const settled = computed(() => last.value?.status === 'PENDING' || (last.value?.status === 'APPROVED' && page.value?.amount == null))
const refused = computed(() => (last.value?.status === 'REJECTED' || last.value?.status === 'REFUNDED') && !retrying.value)

async function load() {
  ;[page.value, options.value, project.value] = await Promise.all([api<ServicePayment>(path), api<PaymentOptions>('/payments/methods'), api<ClientProject>(`/services/requests/${requestId}`)])
}
// Waiting for approval: look for news every 30 seconds while the tab is open.
let timer: ReturnType<typeof setInterval> | undefined
onMounted(async () => {
  timer = setInterval(() => {
    if (document.visibilityState === 'visible' && last.value?.status === 'PENDING') void load().catch(() => undefined)
  }, 30_000)
  try {
    await load()
  } catch (reason) {
    failure.value = reason instanceof ApiError && reason.status < 500 ? 'missing' : 'offline'
  }
})
onBeforeUnmount(() => clearInterval(timer))

async function send(form: FormData) {
  page.value = await api<ServicePayment>(path, { method: 'POST', body: form })
  retrying.value = false
}
</script>

<template>
  <section class="s-section">
    <div class="s-narrow">
      <RouterLink :to="failure === 'missing' ? '/services' : `/services/project/${requestId}`" class="s-back"><PixelIcon name="left" />{{ failure === 'missing' ? t('Services') : t('Your project') }}</RouterLink>

      <div v-if="failure" class="s-card s-empty note">
        <PixelMascot />
        <template v-if="failure === 'missing'"><b>{{ t('This payment link doesn\'t work') }}</b>{{ t('Check that you copied all of it, or message me on WhatsApp.') }}</template>
        <template v-else><b>{{ t('The page couldn\'t be loaded') }}</b>{{ t('Check your connection and refresh the page.') }}</template>
      </div>
      <div v-else-if="!page || !options" class="s-skeleton note" style="height: 420px" />

      <PaymentStatusCard v-else-if="settled && last" :payment="last" :review-time="options.reviewTime" service :bill="bill" @billed="bill && rememberBill(requestId, bill)" />

      <div v-else-if="refused && last" class="s-card s-card-pad refused">
        <h1 class="s-h2">{{ last.status === 'REFUNDED' ? t('Your payment was returned') : t('Your payment wasn\'t accepted') }}</h1>
        <p v-if="last.adminNote" class="s-notice s-notice-danger" dir="auto">{{ last.adminNote }}</p>
        <p class="s-muted">{{ last.status === 'REFUNDED' ? t('We sent your money back.') : t('If the money left your account, we will send it back to you.') }}</p>
        <button v-if="page.amount != null" class="s-btn s-btn-primary" @click="retrying = true">{{ t('Pay again') }}</button>
      </div>

      <div v-else-if="page.amount == null" class="s-card s-empty note">
        <PixelMascot />
        <b>{{ t('Nothing to pay yet') }}</b>{{ t('First you read the list of what you get and agree to it. Then you can pay here.') }}
        <RouterLink :to="`/services/project/${requestId}`" class="s-btn open">{{ t('Open the project page') }}</RouterLink>
      </div>

      <template v-else>
        <h1 class="s-h1 title">{{ projectTitle(page) }}</h1>
        <p class="s-lead"><Phrase text="Pay {price} by transfer and send a screenshot. I check it within {time}.">
          <template #price><b class="price">{{ price(page.amount, page.currency) }}</b></template>
          <template #time>{{ t(options.reviewTime) }}</template>
        </Phrase></p>
        <div v-if="!options.methods.length" class="s-card s-empty note">
          <b>{{ t('Payments are paused right now') }}</b><a :href="WHATSAPP.url" target="_blank" rel="noopener" class="s-accent">{{ t('Message me on WhatsApp') }}</a>
        </div>
        <PaymentForm v-else :options="options" :amount="page.amount" :send="send" />
      </template>
    </div>
  </section>
</template>

<style scoped>
.note { margin-top: 2rem; }
.open { width: fit-content; margin: 1.5rem auto 0; }
.title { margin-top: 1.5rem; font-size: clamp(2.75rem, 6vw, 4.25rem); }
.price { color: var(--color-gold); }
.refused { display: grid; justify-items: start; gap: 1.1rem; margin-top: 1.75rem; }
.refused p { margin: 0; }
</style>
