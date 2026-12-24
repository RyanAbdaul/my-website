<script setup lang="ts">
import { reactive, ref } from 'vue'
import { api } from '@/lib/api'
import { lineName, PLAN_TEXTS } from '@/lib/services'
import type { ChangeStatus, ProjectChange } from '@/lib/types'
import { formatDateTime, money } from '../format'
import { confirm, run, toast } from '../ui'
import TemplateField from './TemplateField.vue'

/** What the client asked to add, and what you offered them. */
const props = defineProps<{ requestId: string; clientName: string; changes: ProjectChange[] }>()
const emit = defineEmits<{ update: [changes: ProjectChange[]] }>()

const STATUS: Record<ChangeStatus, { label: string; tone: string }> = {
  REQUESTED: { label: 'They ask', tone: 'a-badge-warn' }, OFFERED: { label: 'Waiting for their yes', tone: 'a-badge-accent' },
  BUILDING: { label: 'Building', tone: 'a-badge-accent' }, DELIVERED: { label: 'Delivered', tone: 'a-badge-ok' }, DECLINED: { label: 'Declined', tone: '' },
}
const PERIOD = { MONTH: 'a month', YEAR: 'a year', ONCE: 'once' }
const busy = ref(false)
/** The change that gets a price, or 'new' for an offer of your own. */
const writing = ref<string | null>(null)
const form = reactive({ title: '', text: '', once: '' as number | '', monthly: '' as number | '', everyone: false })

function open(target: string | null, title = '') {
  writing.value = target
  Object.assign(form, { title, text: '', once: '', monthly: '', everyone: false })
}
async function post(path: string, body: object, success: string) {
  busy.value = true
  const changes = await run(() => api<ProjectChange[]>(`/admin/service-requests/${props.requestId}${path}`, { method: 'POST', body: JSON.stringify(body) }), success)
  busy.value = false
  if (changes) emit('update', changes)
  return !!changes
}
const move = (change: ProjectChange, status: ChangeStatus, success: string) => post(`/changes/${change.id}/status`, { status }, success)
async function send() {
  const offer = { title: form.title, text: form.text, once: form.once === '' ? null : form.once, monthly: form.monthly === '' ? null : form.monthly }
  if (writing.value !== 'new') {
    if (await post(`/changes/${writing.value}/price`, offer, 'Price sent. They can say yes on their page.')) open(null)
    return
  }
  if (!form.everyone) {
    if (await post('/offers', offer, 'Offer sent. They see it on their page.')) open(null)
    return
  }
  if (!(await confirm({ title: 'Send this offer to every client?', message: `“${form.title}” shows on the newest project of each client. You can only take it back one by one.`, confirmLabel: 'Send to everyone' }))) return
  busy.value = true
  const sent = await run(() => api<{ clients: number }>('/admin/service-offers', { method: 'POST', body: JSON.stringify(offer) }))
  busy.value = false
  if (!sent) return
  toast(`Offer sent to ${sent.clients} client${sent.clients === 1 ? '' : 's'}.`)
  open(null)
  emit('update', await api<ProjectChange[]>(`/admin/service-requests/${props.requestId}/changes`).catch(() => props.changes))
}
</script>

<template>
  <div class="a-card a-card-pad">
    <div class="a-row"><h3>Additions and offers</h3><span class="a-spacer" /><button v-if="writing !== 'new'" class="a-btn a-btn-sm" @click="open('new')">Make an offer</button></div>
    <p v-if="!changes.length && !writing" class="a-muted" style="margin: 6px 0 0">Nothing yet. They can ask for extras and a bigger server on their page.</p>

    <article v-for="change in changes" :key="change.id">
      <div class="a-row"><span class="a-badge" :class="STATUS[change.status].tone">{{ STATUS[change.status].label }}</span><small class="a-muted">{{ formatDateTime(change.createdAt) }}</small></div>
      <b v-if="change.title" dir="auto">{{ change.title }}</b>
      <p v-if="change.note" dir="auto">{{ change.note }}</p>
      <div v-if="change.plan" class="line"><span>Move to the {{ PLAN_TEXTS[change.plan]?.name ?? change.plan }} server</span></div>
      <div v-for="line in change.lines" :key="line.code + line.period" class="line"><span>{{ lineName(line) }}</span><span>{{ money(line.egp) }} {{ PERIOD[line.period] }}</span></div>
      <p v-if="change.dueNow != null && change.lines.length" class="a-hint">If it goes ahead, {{ money(change.dueNow) }} is added to what they owe, and their month costs {{ money(change.monthly) }}.</p>
      <div v-if="writing !== change.id" class="a-row">
        <template v-if="change.status === 'REQUESTED'">
          <button v-if="change.lines.length" class="a-btn a-btn-sm a-btn-ok" :disabled="busy" @click="move(change, 'BUILDING', 'Accepted. The price is on their bill.')">Accept and start</button>
          <button v-else class="a-btn a-btn-sm a-btn-ok" :disabled="busy" @click="move(change, 'BUILDING', 'Accepted for free.')">Do it for free</button>
          <button v-if="change.note" class="a-btn a-btn-sm" :disabled="busy" @click="open(change.id, change.note.slice(0, 80))">{{ change.lines.length ? 'Add a price for the note' : 'Send a price' }}</button>
          <button class="a-btn a-btn-sm a-btn-ghost" :disabled="busy" @click="move(change, 'DECLINED', 'Declined.')">Decline</button>
        </template>
        <button v-if="change.status === 'OFFERED'" class="a-btn a-btn-sm a-btn-ghost" :disabled="busy" @click="move(change, 'DECLINED', 'Offer taken back.')">Take it back</button>
        <button v-if="change.status === 'BUILDING'" class="a-btn a-btn-sm a-btn-ok" :disabled="busy" @click="move(change, 'DELIVERED', 'Marked as delivered.')">Mark as delivered</button>
      </div>
    </article>

    <form v-if="writing" @submit.prevent="send">
      <label><span class="a-label">{{ writing === 'new' ? 'What do you offer?' : 'What is it called?' }}</span><input v-model="form.title" class="a-input" dir="auto" required maxlength="200" /></label>
      <TemplateField v-if="writing === 'new'" v-slot="{ id }" v-model="form.text" label="More about it (optional)" box="offer" :max="5000"><textarea :id="id" v-model="form.text" class="a-textarea" dir="auto" maxlength="5000" /></TemplateField>
      <div class="a-grid-2">
        <label><span class="a-label">Price once, in EGP</span><input v-model.number="form.once" class="a-input" type="number" min="0" max="1000000" step="0.01" placeholder="0" /></label>
        <label><span class="a-label">Price a month, in EGP</span><input v-model.number="form.monthly" class="a-input" type="number" min="0" max="1000000" step="0.01" placeholder="0" /></label>
      </div>
      <label v-if="writing === 'new'" class="a-check"><input v-model="form.everyone" type="checkbox" />Send it to every client, not only to {{ clientName }}</label>
      <div class="a-row">
        <button class="a-btn a-btn-primary" :disabled="busy">{{ writing === 'new' ? 'Send the offer' : 'Send the price' }}</button>
        <button type="button" class="a-btn a-btn-ghost" @click="open(null)">Cancel</button>
      </div>
    </form>
  </div>
</template>

<style scoped>
article { display: grid; gap: 8px; margin-top: 12px; padding: 12px; background: var(--a-raised); }
article p { margin: 0; white-space: pre-wrap; overflow-wrap: anywhere; }
.line { display: flex; justify-content: space-between; gap: 12px; }
form { display: grid; gap: 12px; margin-top: 14px; }
</style>
