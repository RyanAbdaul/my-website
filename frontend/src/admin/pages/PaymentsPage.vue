<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '@/lib/api'
import AModal from '../components/AModal.vue'
import AuthImage from '../components/AuthImage.vue'
import PaymentTabs from '../components/PaymentTabs.vue'
import { billNumber } from '@/lib/format'
import { formatDateTime, methodLabel, money, statusLabel, timeAgo, whatsappLink } from '../format'
import { paymentsVersion, refreshPending } from '../notifications'
import type { AdminPayment, Page, PaymentStatus } from '../types'
import { confirm, copy, run } from '../ui'

type Filter = PaymentStatus | 'ALL'
const tabs: { id: Filter; label: string }[] = [
  { id: 'PENDING', label: 'To review' },
  { id: 'REJECTED', label: 'Refund due' },
  { id: 'APPROVED', label: 'Approved' },
  { id: 'REFUNDED', label: 'Refunded' },
  { id: 'ALL', label: 'All' },
]
const rejectReasons = [
  "The amount doesn't match the price.",
  "The screenshot doesn't show the date and the amount.",
  'The receipt screenshot is unclear or incomplete.',
  "We couldn't find this transfer on our side.",
]

const route = useRoute()
const router = useRouter()
const filter = ref<Filter>((route.query.status as Filter) || 'PENDING')
const query = ref('')
const page = ref(0)
const result = ref<Page<AdminPayment>>()
const counts = ref<Record<string, number>>({})
const loading = ref(false)

const selected = ref<AdminPayment>()
const mode = ref<'view' | 'reject' | 'refund'>('view')
const note = ref('')
const busy = ref(false)

const selectedId = computed(() => route.params.paymentId as string | undefined)

async function load() {
  loading.value = true
  const params = new URLSearchParams({ page: String(page.value), size: '20' })
  if (filter.value !== 'ALL') params.set('status', filter.value)
  if (query.value.trim()) params.set('q', query.value.trim())
  await run(async () => {
    const [list, pending, rejected] = await Promise.all([
      api<Page<AdminPayment>>(`/admin/payments?${params}`),
      api<Page<AdminPayment>>('/admin/payments?status=PENDING&size=1'),
      api<Page<AdminPayment>>('/admin/payments?status=REJECTED&size=1'),
    ])
    result.value = list
    counts.value = { PENDING: pending.totalItems, REJECTED: rejected.totalItems }
  })
  loading.value = false
}

async function openSelected() {
  document.querySelector('.a-dialog-body')?.scrollTo(0, 0)
  mode.value = 'view'
  note.value = ''
  selected.value = selectedId.value
    ? await run(() => api<AdminPayment>(`/admin/payments/${selectedId.value}`))
    : undefined
}

let searchTimer: ReturnType<typeof setTimeout>
watch(query, () => {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(() => ((page.value = 0), load()), 250)
})
watch(filter, () => {
  page.value = 0
  void router.replace({ query: filter.value === 'PENDING' ? {} : { status: filter.value } })
  void load()
})
watch(page, load)
watch(selectedId, openSelected)
watch(paymentsVersion, load)
onMounted(() => Promise.all([load(), openSelected()]))

function open(payment: AdminPayment) {
  void router.push({ path: `/admin/payments/${payment.id}`, query: route.query })
}
function close() {
  void router.push({ path: '/admin/payments', query: route.query })
}

async function act(path: string, body: object | undefined, success: string) {
  if (!selected.value) return
  busy.value = true
  const updated = await run(
    () => api<AdminPayment>(`/admin/payments/${selected.value!.id}/${path}`, { method: 'POST', body: body ? JSON.stringify(body) : undefined }),
    success,
  )
  busy.value = false
  if (!updated) return
  selected.value = updated
  mode.value = 'view'
  note.value = ''
  void refreshPending()
  await load()
  // Straight to the next one waiting.
  const next = result.value?.items[0]
  if (filter.value === 'PENDING' && updated.status !== 'REFUNDED' && next && next.id !== updated.id) open(next)
}

const approve = () => act('approve', { note: note.value || null }, selected.value?.serviceRequestId ? 'Approved. The client sees it on their payment page.' : selected.value?.pathId ? 'Approved. Its courses are now open for the student.' : 'Approved — the course is now open for the student.')
const reject = () => act('reject', { reason: note.value }, 'Payment rejected. Remember to return the money.')
async function refund() {
  if (selected.value?.status === 'APPROVED' && !selected.value.serviceRequestId) {
    const ok = await confirm({
      title: 'Refund and remove access?',
      message: `${selected.value.studentName} will lose access to “${selected.value.courseTitle}”.${selected.value.pathId ? ' Courses they got in another way stay open.' : ''}`,
      confirmLabel: 'Refund & remove access',
      danger: true,
    })
    if (!ok) return
  }
  await act('refund', { reference: note.value || null }, 'Marked as refunded.')
}

function badgeClass(status: PaymentStatus) {
  return { PENDING: 'a-badge-warn', APPROVED: 'a-badge-ok', REJECTED: 'a-badge-danger', REFUNDED: '' }[status]
}
function senderLabel(payment: AdminPayment) {
  return payment.method === 'VODAFONE_CASH' ? 'Vodafone Cash wallet' : 'InstaPay account'
}
</script>

<template>
  <div class="a-page">
    <div class="a-page-head">
      <div>
        <h1>Payments</h1>
        <p>Check each receipt, then approve to open the course — or reject and send the money back.</p>
      </div>
      <PaymentTabs current="list" />
    </div>

    <div class="a-row" style="margin-bottom: 14px">
      <div class="a-tabs" role="tablist">
        <button v-for="tab in tabs" :key="tab.id" class="a-tab" role="tab" :aria-selected="filter === tab.id" @click="filter = tab.id">
          {{ tab.label }} <span v-if="counts[tab.id]" class="a-count">{{ counts[tab.id] }}</span>
        </button>
      </div>
      <div class="a-spacer" />
      <input v-model="query" class="a-input search" type="search" placeholder="Search name, email, phone, course…" />
    </div>

    <section class="a-card">
      <div v-if="loading && !result" class="a-card-pad a-stack">
        <div v-for="n in 4" :key="n" class="a-skeleton" style="height: 38px" />
      </div>
      <div v-else-if="!result?.items.length" class="a-empty">
        <b>{{ filter === 'PENDING' ? 'Nothing to review' : 'No payments here' }}</b>
        {{ filter === 'PENDING' ? 'When a student submits a receipt, it lands here and you get a notification.' : 'Try another tab or search.' }}
      </div>
      <div v-else class="a-table-wrap">
        <table class="a-table">
          <thead>
            <tr><th>From</th><th>For</th><th>Amount</th><th>Method</th><th>Submitted</th><th>Status</th></tr>
          </thead>
          <tbody>
            <tr v-for="payment in result.items" :key="payment.id" class="a-clickable" @click="open(payment)">
              <td><b>{{ payment.studentName }}</b><div class="a-small a-muted">{{ payment.studentEmail }}</div></td>
              <td>{{ payment.courseTitle }}<div v-if="payment.status === 'APPROVED'" class="a-small a-muted a-mono">{{ billNumber(payment.id) }}</div></td>
              <td><b>{{ money(payment.amount, payment.currency) }}</b></td>
              <td>{{ methodLabel[payment.method] }}</td>
              <td class="a-muted" :title="formatDateTime(payment.createdAt)">{{ timeAgo(payment.createdAt) }}</td>
              <td><span class="a-badge" :class="badgeClass(payment.status)">{{ statusLabel[payment.status] }}</span></td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-if="result && result.totalPages > 1" class="a-row a-card-pad" style="justify-content: flex-end">
        <span class="a-muted a-small">Page {{ result.page + 1 }} of {{ result.totalPages }}</span>
        <button class="a-btn a-btn-sm" :disabled="page === 0" @click="page--">Previous</button>
        <button class="a-btn a-btn-sm" :disabled="page + 1 >= result.totalPages" @click="page++">Next</button>
      </div>
    </section>

    <AModal v-if="selected" :title="`Payment from ${selected.studentName}`" width="min(980px, 100vw)" side @close="close">
      <div class="review">
        <div class="receipt">
          <p class="a-label">Receipt screenshot (tap to enlarge)</p>
          <AuthImage :src="selected.receiptUrl" alt="Payment receipt" />
          <p v-if="selected.status === 'PENDING'" class="a-hint">Check that it shows <b>{{ money(selected.amount, selected.currency) }}</b> and a date close to {{ formatDateTime(selected.createdAt) }}.</p>
        </div>
        <div class="a-stack">
          <div class="a-row">
            <span class="a-badge" :class="badgeClass(selected.status)">{{ statusLabel[selected.status] }}</span>
            <span class="a-muted a-small">submitted {{ formatDateTime(selected.createdAt) }}</span>
          </div>
          <div class="amount">{{ money(selected.amount, selected.currency) }}</div>
          <p class="a-muted" style="margin: 0">for <b style="color: var(--color-ink)">{{ selected.courseTitle }}</b><template v-if="selected.pathId"> (<RouterLink :to="`/admin/paths/${selected.pathId}`" style="color: var(--color-accent)">several courses</RouterLink>)</template> via {{ methodLabel[selected.method] }}</p>

          <div class="a-card a-card-pad">
            <p class="a-label" style="margin-bottom: 10px">Sent from — use this to verify or refund</p>
            <dl class="a-kv">
              <dt>{{ senderLabel(selected) }}</dt>
              <dd class="a-row"><b class="a-mono">{{ selected.senderAccount }}</b><button class="a-btn a-btn-ghost a-btn-sm" @click="copy(selected.senderAccount)">Copy</button></dd>
              <dt>Contact phone</dt>
              <dd class="a-row"><span class="a-mono">{{ selected.contactPhone }}</span><button class="a-btn a-btn-ghost a-btn-sm" @click="copy(selected.contactPhone)">Copy</button>
                <a class="a-btn a-btn-ghost a-btn-sm" :href="whatsappLink(selected.contactPhone)" target="_blank" rel="noopener">WhatsApp</a></dd>
              <dt>{{ selected.serviceRequestId ? 'Client' : 'Student' }}</dt>
              <dd>
                <RouterLink v-if="selected.studentId" :to="`/admin/students/${selected.studentId}`" style="color: var(--color-accent)">{{ selected.studentName }}</RouterLink>
                <RouterLink v-else-if="selected.serviceRequestId" :to="`/admin/requests/${selected.serviceRequestId}`" style="color: var(--color-accent)">{{ selected.studentName }}: see the request</RouterLink>
                <span v-else>{{ selected.studentName }} (account deleted)</span>
                <div class="a-small a-muted">{{ selected.studentEmail }}</div>
              </dd>
              <template v-if="selected.status === 'APPROVED'"><dt>Bill number</dt><dd class="a-mono">{{ billNumber(selected.id) }}</dd></template>
              <template v-if="selected.studentNote"><dt>Their note</dt><dd>{{ selected.studentNote }}</dd></template>
              <template v-if="selected.adminNote"><dt>Your note</dt><dd>{{ selected.adminNote }}</dd></template>
              <template v-if="selected.refundReference"><dt>Refund ref.</dt><dd class="a-mono">{{ selected.refundReference }}</dd></template>
              <template v-if="selected.reviewedAt"><dt>Reviewed</dt><dd>{{ formatDateTime(selected.reviewedAt) }}</dd></template>
              <template v-if="selected.refundedAt"><dt>Refunded</dt><dd>{{ formatDateTime(selected.refundedAt) }}</dd></template>
            </dl>
          </div>

          <!-- Actions -->
          <div v-if="mode === 'reject'" class="a-card a-card-pad a-stack">
            <label class="a-label" for="reject-reason">Why are you rejecting it? They will see this.</label>
            <div class="a-row">
              <button v-for="reason in rejectReasons" :key="reason" class="a-btn a-btn-sm" @click="note = reason">{{ reason }}</button>
            </div>
            <textarea id="reject-reason" v-model="note" class="a-textarea" placeholder="Reason" />
            <div class="a-row">
              <button class="a-btn a-btn-danger" :disabled="busy || !note.trim()" @click="reject">Reject payment</button>
              <button class="a-btn a-btn-ghost" @click="mode = 'view'">Cancel</button>
            </div>
          </div>

          <template v-if="(selected.status === 'REJECTED' || selected.status === 'APPROVED') && mode === 'view'">
            <div v-if="selected.status === 'REJECTED'" class="callout">
              Send {{ money(selected.amount, selected.currency) }} back to <b class="a-mono">{{ selected.senderAccount }}</b> via {{ methodLabel[selected.method] }}, then mark it as refunded.
            </div>
            <button class="a-btn" :class="selected.status === 'REJECTED' ? 'a-btn-primary big' : 'a-btn-danger'" @click="mode = 'refund'">
              {{ selected.status === 'REJECTED' ? 'I sent the money back…' : selected.serviceRequestId ? 'Refund…' : 'Refund & remove access…' }}
            </button>
          </template>

          <div v-if="mode === 'refund'" class="a-card a-card-pad a-stack">
            <label class="a-label" for="paymentspage-f1">Transaction reference (optional)</label>
            <input id="paymentspage-f1" v-model="note" class="a-input" placeholder="e.g. the reference from your Vodafone Cash / InstaPay app" />
            <div class="a-row">
              <button class="a-btn a-btn-primary" :disabled="busy" @click="refund">Mark as refunded</button>
              <button class="a-btn a-btn-ghost" @click="mode = 'view'">Cancel</button>
            </div>
          </div>
        </div>
      </div>
      <template v-if="selected.status === 'PENDING' && mode === 'view'" #footer>
        <button class="a-btn a-btn-danger" :disabled="busy" @click="mode = 'reject'">Reject…</button>
        <button class="a-btn a-btn-ok approve" :disabled="busy" @click="approve">✓ {{ selected.serviceRequestId ? 'Approve' : selected.pathId ? 'Approve & open its courses' : 'Approve & open the course' }}</button>
      </template>
    </AModal>
  </div>
</template>

<style scoped>
.review { display: grid; gap: 22px; grid-template-columns: minmax(0, 1.1fr) minmax(0, 1fr); align-items: start; }
@media (max-width: 860px) {
  .review { grid-template-columns: 1fr; gap: 14px; }
  /* Amount and sender first, then the screenshot to compare them with, all on one screen. */
  .receipt { order: 1; }
  .receipt :deep(img) { max-height: 46svh; }
  .approve { flex: 1; }
}
.search { width: 320px; }
@media (max-width: 640px) { .search { width: 100%; } .a-spacer { display: none; } }
.amount { font-size: 2rem; font-weight: 750; letter-spacing: -0.02em; }
.big { width: 100%; padding: 12px; font-size: 15px; }
.callout { padding: 12px 14px; border: 1px solid color-mix(in srgb, var(--a-warn) 40%, transparent); background: color-mix(in srgb, var(--a-warn) 8%, transparent); line-height: 1.5; }
</style>
