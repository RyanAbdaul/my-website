<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '@/lib/api'
import { downloadWithAuth, fileSize } from '@/lib/download'
import { lineName, PLAN_TEXTS, projectTitle, total } from '@/lib/services'
import type { ProjectChange, ProjectMessage, ProjectUpdate, RequestStatus, ServicePayment } from '@/lib/types'
import AModal from '../components/AModal.vue'
import ClientChanges from '../components/ClientChanges.vue'
import ClientMessages from '../components/ClientMessages.vue'
import ClientUpdates from '../components/ClientUpdates.vue'
import TemplateField from '../components/TemplateField.vue'
import { formatDateTime, money, statusLabel, timeAgo, whatsappLink } from '../format'
import { paymentsVersion, refreshPending, requestsVersion } from '../notifications'
import { usualTerms } from '../terms'
import type { Page, ServiceRequest } from '../types'
import { copy, deletedToast, run } from '../ui'

const STATUSES: { id: RequestStatus; label: string; tone: string }[] = [
  { id: 'NEW', label: 'New', tone: 'a-badge-warn' },
  { id: 'CONTACTED', label: 'Talking', tone: 'a-badge-accent' },
  { id: 'AGREED', label: 'Agreed', tone: 'a-badge-accent' },
  { id: 'IN_PROGRESS', label: 'Building', tone: 'a-badge-accent' },
  { id: 'REVIEW', label: 'Client reviews', tone: 'a-badge-accent' },
  { id: 'DONE', label: 'Delivered', tone: 'a-badge-ok' },
  { id: 'DECLINED', label: 'Declined', tone: '' },
]
const statusOf = (id: RequestStatus) => STATUSES.find((status) => status.id === id)!
const PERIOD = { MONTH: 'a month', YEAR: 'a year', ONCE: 'once' }

const route = useRoute()
const router = useRouter()
const filter = ref<RequestStatus | 'ALL'>('ALL')
const page = ref(0)
const result = ref<Page<ServiceRequest>>()
const selected = ref<ServiceRequest>()
const payment = ref<ServicePayment>()
const messages = ref<ProjectMessage[]>([])
const changes = ref<ProjectChange[]>([])
const updates = ref<ProjectUpdate[]>([])
const toForm = (r?: ServiceRequest) => ({
  status: r?.status ?? ('NEW' as RequestStatus), amountDue: r?.amountDue ?? ('' as number | ''), adminNote: r?.adminNote ?? '', previewUrl: r?.previewUrl ?? '', waitingFor: r?.waitingFor ?? '',
  included: r?.included ?? '', changeRounds: r?.changeRounds ?? ('' as number | ''), changeRoundsUsed: r?.changeRoundsUsed ?? 0, deliveryDate: r?.deliveryDate ?? '', refundRule: r?.refundRule ?? '',
  onHold: r?.onHold ?? false, holdReason: r?.holdReason ?? '', plannedUpdates: r?.plannedUpdates ?? 10,
})
const form = reactive(toForm())
const busy = ref(false)
const selectedId = computed(() => route.params.requestId as string | undefined)

async function load() {
  const status = filter.value === 'ALL' ? '' : `&status=${filter.value}`
  result.value = await run(() => api<Page<ServiceRequest>>(`/admin/service-requests?page=${page.value}${status}`))
}
/** Shows a request. News about the one that is already open leaves alone what you are typing. */
function show(request: ServiceRequest | undefined, all = true) {
  const before = toForm(selected.value)
  const next = toForm(request)
  const same = selected.value?.id === request?.id
  for (const key of Object.keys(next) as (keyof typeof next)[]) {
    if (all || !same || form[key] === before[key]) Object.assign(form, { [key]: next[key] })
  }
  selected.value = request
}
function fillTerms(language: 'en' | 'ar') {
  if (selected.value) Object.assign(form, usualTerms(selected.value.service, language, selected.value.lines))
}
async function openSelected() {
  const id = selectedId.value
  if (id !== selected.value?.id) {
    payment.value = undefined
    messages.value = []
    changes.value = []
    updates.value = []
  }
  if (!id) return show(undefined)
  const [request, paid, talk, added, done] = await Promise.all([
    run(() => api<ServiceRequest>(`/admin/service-requests/${id}`)),
    api<ServicePayment>(`/payments/services/${id}`).catch(() => undefined),
    api<ProjectMessage[]>(`/admin/service-requests/${id}/messages`).catch(() => []),
    api<ProjectChange[]>(`/admin/service-requests/${id}/changes`).catch(() => []),
    api<ProjectUpdate[]>(`/admin/service-requests/${id}/updates`).catch(() => []),
  ])
  if (id !== selectedId.value) return
  show(request, false)
  payment.value = paid
  messages.value = talk
  changes.value = added
  updates.value = done
}
watch(filter, () => (page.value ? (page.value = 0) : load()))
watch(page, load)
watch(requestsVersion, load)
watch([selectedId, paymentsVersion, requestsVersion], openSelected)
onMounted(() => Promise.all([load(), openSelected()]))

const close = () => router.push('/admin/requests')
const projectLink = computed(() => `${location.origin}/services/project/${selected.value?.id}`)
/** Starting something changes what they have and owe. */
async function decided(next: ProjectChange[]) {
  changes.value = next
  void refreshPending()
  await Promise.all([load(), openSelected()])
}
async function answered(talk: ProjectMessage[]) {
  messages.value = talk
  void refreshPending()
  await load()
}

async function save() {
  if (!selected.value) return
  busy.value = true
  const orNull = <T,>(value: T | '') => (value === '' ? null : value)
  const body = JSON.stringify({ ...form, amountDue: orNull(form.amountDue), changeRounds: orNull(form.changeRounds), changeRoundsUsed: form.changeRoundsUsed || 0, deliveryDate: orNull(form.deliveryDate), plannedUpdates: orNull(form.plannedUpdates) })
  const saved = await run(() => api<ServiceRequest>(`/admin/service-requests/${selected.value!.id}`, { method: 'PUT', body }), 'Saved.')
  busy.value = false
  if (!saved) return
  show(saved)
  void refreshPending()
  await load()
}
async function remove() {
  const request = selected.value
  if (!request || !(await run(() => api(`/admin/service-requests/${request.id}`, { method: 'DELETE' }).then(() => true)))) return
  await close()
  await load()
  void refreshPending()
  deletedToast(`Deleted the request from ${request.fullName}.`, 'service-request', request.id, load)
}
</script>

<template>
  <div class="a-page">
    <div class="a-page-head">
      <div><h1>Clients</h1><p>Everyone who asked for a service. Each has a private project page, where they see the progress, agree to your terms, write to you and pay.</p></div>
      <RouterLink to="/admin/service-prices" class="a-btn">Edit the services</RouterLink>
    </div>

    <div class="a-tabs" role="tablist" style="margin-bottom: 14px">
      <button class="a-tab" role="tab" :aria-selected="filter === 'ALL'" @click="filter = 'ALL'">All</button>
      <button v-for="status in STATUSES" :key="status.id" class="a-tab" role="tab" :aria-selected="filter === status.id" @click="filter = status.id">{{ status.label }}</button>
    </div>

    <section class="a-card">
      <div v-if="!result" class="a-card-pad"><div class="a-skeleton" style="height: 120px" /></div>
      <div v-else-if="!result.items.length" class="a-empty"><b>No requests here</b>When someone fills in the form on the Services page, it lands here and you get a notification.</div>
      <RouterLink v-for="request in result?.items" :key="request.id" :to="`/admin/requests/${request.id}`" class="item">
        <span class="states"><span class="a-badge" :class="statusOf(request.status).tone">{{ statusOf(request.status).label }}</span><span v-if="request.onHold" class="a-badge a-badge-warn">On hold</span><span v-if="request.late" class="a-badge a-badge-danger">Late</span></span>
        <span class="text"><b dir="auto">{{ request.fullName }}<span v-if="request.unanswered" class="a-badge a-badge-warn" style="margin-inline-start: 8px">Waiting for you</span></b><small class="a-muted">{{ projectTitle(request) }}{{ request.plan ? `, ${PLAN_TEXTS[request.plan]?.name ?? request.plan}` : '' }}</small></span>
        <span class="a-muted a-small">{{ timeAgo(request.createdAt) }}</span>
      </RouterLink>
      <div v-if="result && result.totalPages > 1" class="a-row a-card-pad" style="justify-content: flex-end">
        <span class="a-muted a-small">Page {{ result.page + 1 }} of {{ result.totalPages }}</span>
        <button class="a-btn a-btn-sm" :disabled="page === 0" @click="page--">Previous</button>
        <button class="a-btn a-btn-sm" :disabled="page + 1 >= result.totalPages" @click="page++">Next</button>
      </div>
    </section>

    <AModal v-if="selected" :title="`Request from ${selected.fullName}`" width="min(680px, 100vw)" side @close="close">
      <div class="a-stack">
        <div class="a-row">
          <a class="a-btn a-btn-ok" :href="whatsappLink(selected.phone)" target="_blank" rel="noopener">WhatsApp</a>
          <a class="a-btn" :href="`tel:${selected.phone}`">Call</a>
          <a class="a-btn" :href="`mailto:${selected.email}`">Email</a>
        </div>
        <dl class="a-kv">
          <dt>Wants</dt><dd><b>{{ projectTitle(selected) }}</b>{{ selected.plan ? `, ${PLAN_TEXTS[selected.plan]?.name ?? selected.plan} server` : '' }}</dd>
          <dt>Phone</dt><dd class="a-mono">{{ selected.phone }}</dd>
          <dt>Email</dt><dd>{{ selected.email }}</dd>
          <dt>Sent</dt><dd>{{ formatDateTime(selected.createdAt) }}</dd>
          <template v-if="selected.sampleUrl"><dt>Sample</dt><dd><a :href="selected.sampleUrl" target="_blank" rel="noopener noreferrer" style="color: var(--color-accent)">{{ selected.sampleUrl }}</a></dd></template>
        </dl>
        <div class="a-card a-card-pad words" dir="auto">{{ selected.description }}</div>
        <div v-if="selected.files.length" class="a-row">
          <button v-for="file in selected.files" :key="file.url" class="a-btn a-btn-sm" @click="run(() => downloadWithAuth(file.url, file.name))">↓ {{ file.name }} ({{ fileSize(file.size) }})</button>
        </div>
        <p v-if="selected.files.length" class="a-hint">Files come from strangers. Open only what you expect.</p>

        <div v-if="selected.lines.length" class="a-card a-card-pad">
          <p class="a-label">What they have, and what was paid once</p>
          <div v-for="line in selected.lines" :key="line.code + line.period + line.en" class="line"><span>{{ lineName(line) }}</span><span>{{ money(line.egp) }} {{ PERIOD[line.period] }}</span></div>
          <div class="line"><b>Each month</b><b>{{ money(total(selected.lines, 'MONTH')) }}</b></div>
        </div>

        <div class="a-card a-card-pad">
          <p class="a-label">Their project page</p>
          <div class="a-row">
            <a class="a-btn a-btn-sm" :href="projectLink" target="_blank" rel="noopener">Open it</a>
            <button class="a-btn a-btn-sm" @click="copy(projectLink)">Copy the link</button>
            <a class="a-btn a-btn-sm" :href="whatsappLink(selected.phone, `صفحة مشروعك / Your project page:\n${projectLink}`)" target="_blank" rel="noopener">Send it on WhatsApp</a>
          </div>
          <p class="a-hint">They don't get an email when you change something, so send them the link when there is news.</p>
        </div>

        <ClientUpdates :key="`updates-${selected.id}`" :request-id="selected.id" :updates="updates" :planned="selected.plannedUpdates" @update="updates = $event" />
        <ClientMessages :key="selected.id" :request-id="selected.id" :messages="messages" @update="answered" />
        <ClientChanges :key="`changes-${selected.id}`" :request-id="selected.id" :client-name="selected.fullName" :changes="changes" @update="decided" />

        <form @submit.prevent="save">
          <div class="a-card a-card-pad">
            <div class="a-row" style="margin-bottom: 10px"><h3>Progress</h3><span v-if="selected.onHold" class="a-badge a-badge-warn">On hold</span><span v-if="selected.late" class="a-badge a-badge-danger">Late: it was promised for {{ selected.deliveryDate }}</span></div>
            <div class="a-grid-2">
              <label><span class="a-label">Status</span><select v-model="form.status" class="a-select"><option v-for="status in STATUSES" :key="status.id" :value="status.id">{{ status.label }}</option></select></label>
              <label><span class="a-label">To pay now, in EGP</span><input v-model.number="form.amountDue" class="a-input" type="number" min="1" max="1000000" step="0.01" placeholder="Nothing" /></label>
            </div>
            <p class="a-hint">Change the amount to ask for another payment, for example the next month. It goes away once you approve the payment. They can only pay after they agreed to the list below.</p>
            <div class="field"><label class="a-check"><input v-model="form.onHold" type="checkbox" />On hold: they see that the work is paused</label></div>
            <TemplateField v-if="form.onHold" v-slot="{ id }" v-model="form.holdReason" class="field" label="Why, in a few words (they read this)" box="hold" :max="500"><input :id="id" v-model="form.holdReason" class="a-input" dir="auto" maxlength="500" placeholder="e.g. I'm waiting for your domain" /></TemplateField>
            <TemplateField v-slot="{ id }" v-model="form.waitingFor" class="field" label="What you need from them" box="waitingFor" :max="500"><input :id="id" v-model="form.waitingFor" class="a-input" dir="auto" maxlength="500" placeholder="e.g. your logo and the text for the first page" /></TemplateField>
            <label class="field"><span class="a-label">About how many parts does the work have?</span><input v-model.number="form.plannedUpdates" class="a-input" type="number" min="2" max="40" required style="max-width: 120px" /></label>
            <p class="a-hint">Each thing you finish fills one part of their progress bar. The last part fills when you mark the project as delivered.</p>
            <label class="field"><span class="a-label">Link to try it</span><input v-model="form.previewUrl" class="a-input" type="url" maxlength="500" placeholder="https://" /></label>
          </div>

          <div class="a-card a-card-pad">
            <div class="a-row"><h3>What you agreed</h3><span v-if="selected.agreedAt" class="a-badge a-badge-ok">They agreed on {{ formatDateTime(selected.agreedAt) }}</span><span v-else-if="selected.included" class="a-badge a-badge-warn">Waiting for their yes</span></div>
            <p class="a-hint">They see this once you write what is included, and say yes to it before they can pay. With a server, they also tick that its money doesn't come back after 7 days. Changing it asks for their yes again.</p>
            <div class="a-row" style="margin: 10px 0"><button type="button" class="a-btn a-btn-sm" @click="fillTerms('ar')">Fill in the usual terms, in Arabic</button><button type="button" class="a-btn a-btn-sm" @click="fillTerms('en')">In English</button></div>
            <TemplateField v-slot="{ id }" v-model="form.included" class="field" label="What is included, and what isn't" box="included" :max="5000"><textarea :id="id" v-model="form.included" class="a-textarea" dir="auto" rows="6" maxlength="5000" /></TemplateField>
            <div class="a-grid-2 field">
              <label><span class="a-label">Rounds of changes</span><input v-model.number="form.changeRounds" class="a-input" type="number" min="0" max="99" /></label>
              <label><span class="a-label">Rounds used</span><input v-model.number="form.changeRoundsUsed" class="a-input" type="number" min="0" max="99" /></label>
              <label><span class="a-label">Delivery date</span><input v-model="form.deliveryDate" class="a-input" type="date" /></label>
            </div>
            <TemplateField v-slot="{ id }" v-model="form.refundRule" class="field" label="When they get their money back" box="refundRule" :max="2000"><textarea :id="id" v-model="form.refundRule" class="a-textarea" dir="auto" maxlength="2000" /></TemplateField>
          </div>

          <div class="a-card a-card-pad">
            <TemplateField v-slot="{ id }" v-model="form.adminNote" label="Your notes (only you see them)" box="adminNote" :max="5000"><textarea :id="id" v-model="form.adminNote" class="a-textarea" dir="auto" maxlength="5000" /></TemplateField>
          </div>
          <button class="a-btn a-btn-primary" :disabled="busy">Save</button>
        </form>

        <div class="a-card a-card-pad">
          <p class="a-label">Payments</p>
          <p v-if="!payment?.payments.length" class="a-muted" style="margin: 0">They haven't paid anything yet.</p>
          <div v-for="paid in payment?.payments" :key="paid.id" class="line"><RouterLink :to="`/admin/payments/${paid.id}`" style="color: var(--color-accent)">{{ formatDateTime(paid.createdAt) }}, {{ statusLabel[paid.status] }}</RouterLink><span>{{ money(paid.amount) }}</span></div>
        </div>
      </div>
      <template #footer><button class="a-btn a-btn-danger" @click="remove">Delete</button></template>
    </AModal>
  </div>
</template>

<style scoped>
.item { display: grid; grid-template-columns: 104px minmax(0, 1fr) auto; align-items: center; gap: 12px; min-height: 60px; padding: 10px 16px; border-bottom: 1px solid var(--a-border); }
.item:last-child { border-bottom: 0; }
.item:hover { background: var(--a-raised); }
.states { display: grid; justify-items: start; gap: 4px; }
.text { display: grid; gap: 2px; min-width: 0; }
.text b { overflow-wrap: anywhere; }
form > .a-card { margin-bottom: 12px; }
h3 { margin: 0 0 10px; }
.a-row > h3 { margin: 0; }
.field { display: block; margin-top: 12px; }
.a-grid-2.field { display: grid; grid-template-columns: repeat(auto-fit, minmax(130px, 1fr)); }
.words { white-space: pre-wrap; overflow-wrap: anywhere; line-height: 1.6; }
.line { display: flex; justify-content: space-between; gap: 12px; padding: 5px 0; }
</style>
