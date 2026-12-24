<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { api } from '@/lib/api'
import { formatDate, price } from '@/lib/format'
import { key, t } from '@/lib/i18n'
import { isExternalDatabase, lineName, PLAN_TEXTS, serviceOffer, total, withFree } from '@/lib/services'
import type { ChangePreview, ChangeStatus, ClientProject, ProjectChange, ServiceOffers, ServicePayment } from '@/lib/types'
import ExtrasPicker from './ExtrasPicker.vue'
import PlanPicker from './PlanPicker.vue'

/** Adding to a project: extras, a bigger server, or anything in the client's own words. Shows what was asked before too. */
const props = defineProps<{ path: string; project: ClientProject; payment?: ServicePayment | null }>()
const emit = defineEmits<{ update: [project: ClientProject] }>()

const offers = ref<ServiceOffers | null>(null)
const plan = ref(props.project.plan ?? '')
const extras = ref<string[]>([])
const note = ref('')
const preview = ref<ChangePreview | null>(null)
const busy = ref(false)
const error = ref('')

onMounted(async () => {
  const found = await api<ServiceOffers>('/services').catch(() => null)
  offers.value = found && withFree(found, props.project.freeExtras)
})

const service = computed(() => serviceOffer(offers.value, props.project.service))
const owned = computed(() => props.project.lines.map((line) => line.code))
const moves = computed(() => !!plan.value && plan.value !== props.project.plan)
const codes = computed(() => (service.value?.extras ?? []).filter((code) => !owned.value.includes(code)
  // A database on its own server needs no external one.
  && !(props.project.service === 'HOST_DATABASE' && plan.value && isExternalDatabase(code))))
const chosen = computed(() => extras.value.filter((code) => codes.value.includes(code)))
const picked = computed(() => moves.value || chosen.value.length > 0)

/** The server counts the price, so it is the same one that gets saved. */
let latest = 0
watch([plan, chosen], async () => {
  const mine = ++latest
  if (!picked.value) return void (preview.value = null)
  const answer = await api<ChangePreview>(`${props.path}/changes/preview`, { method: 'POST', body: body() }).catch(() => null)
  if (mine === latest) preview.value = answer
})
const body = () => JSON.stringify({ plan: moves.value ? plan.value : null, extras: chosen.value, note: note.value })

/** Moved to another server: that is now the one they have. */
watch(() => props.project.plan, (code) => (plan.value = code ?? ''))
function clear() {
  plan.value = props.project.plan ?? ''
  extras.value = []
  note.value = ''
}
async function act(action: () => Promise<ClientProject>) {
  busy.value = true
  error.value = ''
  try {
    emit('update', await action())
    return true
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : t('Something went wrong.')
    return false
  } finally {
    busy.value = false
  }
}
async function send() {
  if (await act(() => api<ClientProject>(`${props.path}/changes`, { method: 'POST', body: body() }))) clear()
}
const takeBack = (change: ProjectChange) => act(() => api<ClientProject>(`${props.path}/changes/${change.id}/answer`, { method: 'POST', body: JSON.stringify({ accept: false }) }))

const STATUS: Record<ChangeStatus, { text: string; tone: string }> = {
  REQUESTED: { text: key('Waiting for my answer'), tone: 's-chip-warn' }, OFFERED: { text: key('Waiting for you'), tone: 's-chip-warn' },
  BUILDING: { text: key('Building'), tone: '' }, DELIVERED: { text: key('Delivered'), tone: 's-chip-ok' }, DECLINED: { text: key('Not going ahead'), tone: 's-chip-plain' },
}
/** Confirmed, but not paid: the newest ones, until they make up what is owed. */
const unpaid = computed(() => {
  let owed = props.payment?.amount ?? 0
  return props.project.changes.filter((change) => {
    if (owed <= 0 || (change.status !== 'BUILDING' && change.status !== 'DELIVERED') || !total(change.lines)) return false
    owed -= total(change.lines)
    return true
  }).map((change) => change.id)
})
const checking = computed(() => props.payment?.payments[0]?.status === 'PENDING')
const state = (change: ProjectChange) => (!unpaid.value.includes(change.id) ? STATUS[change.status]
  : { text: checking.value ? key('Checking your payment') : key('Waiting for your payment'), tone: 's-chip-warn' })
/** What a change is about, in a few words. */
function names(change: ProjectChange) {
  if (change.title) return t(change.title)
  const parts = change.lines.filter((line) => line.code !== 'SETUP' && line.code !== 'SERVER').map(lineName)
  if (change.plan) parts.unshift(t('{size} server', { size: t(PLAN_TEXTS[change.plan]?.name ?? change.plan) }))
  return parts.join(t(', ')) || t('Something else')
}
</script>

<template>
  <div>
    <ul v-if="project.changes.length" class="asked">
      <li v-for="change in project.changes" :key="change.id">
        <div>
          <b dir="auto">{{ names(change) }}</b>
          <span v-if="change.note" class="s-small s-muted words" dir="auto">{{ change.note }}</span>
          <span class="s-small s-muted">{{ formatDate(change.createdAt) }}</span>
        </div>
        <span class="state">
          <span class="s-chip" :class="state(change).tone">{{ t(state(change).text) }}</span>
          <button v-if="change.status === 'REQUESTED'" class="take" :disabled="busy" @click="takeBack(change)">{{ t('Take it back') }}</button>
        </span>
      </li>
    </ul>

    <form v-if="project.status !== 'DECLINED'" @submit.prevent="send">
      <template v-if="offers && service">
        <ExtrasPicker v-if="codes.length" v-model="extras" class="extras" :offers="offers" :plan="plan" :codes="codes" adding />
        <details v-if="service.server !== 'NONE'">
          <summary class="s-h3">{{ project.plan ? t('Change the server') : t('Move to its own server') }}</summary>
          <PlanPicker v-model="plan" class="servers" :plans="offers.plans" :current="project.plan" />
        </details>
      </template>
      <label class="s-field">
        <span class="s-label">{{ t('Something else?') }}</span>
        <textarea v-model="note" class="s-textarea" dir="auto" rows="3" maxlength="5000" :placeholder="t('Describe what you want to add. I tell you the price first.')" />
      </label>

      <div v-if="preview" class="total" aria-live="polite">
        <span><small class="s-muted">{{ t('To pay when I start') }}</small><b>{{ price(preview.dueNow) }}</b></span>
        <span><small class="s-muted">{{ t('Your new monthly total') }}</small><b>{{ price(preview.monthly) }}</b></span>
      </div>
      <p v-if="error" class="s-error" role="alert">{{ error }}</p>
      <div class="row">
        <button class="s-btn s-btn-primary" :disabled="busy || (!picked && !note.trim())">{{ t('Send the request') }}</button>
        <button v-if="picked || note" type="button" class="s-btn" :disabled="busy" @click="clear">{{ t('Clear') }}</button>
      </div>
      <p class="s-hint">{{ t('Nothing changes and nothing is charged until I confirm it.') }}</p>
    </form>
  </div>
</template>

<style scoped>
.asked { list-style: none; margin: 0 0 2rem; padding: 0; display: grid; gap: 4px; }
.asked li { display: flex; justify-content: space-between; gap: 1rem; padding: .85rem 1rem; background: var(--color-well); }
.asked li > div { display: grid; gap: .2rem; min-width: 0; overflow-wrap: anywhere; }
.words { white-space: pre-wrap; }
.state { display: grid; justify-items: end; align-content: start; gap: .5rem; }
.take { padding: 0; background: none; border: 0; color: var(--color-muted-ink); font-size: .875rem; text-decoration: underline; text-underline-offset: 3px; }
.take:hover { color: var(--color-gold); }
form { display: grid; gap: 1.75rem; }
.extras :deep(fieldset:first-child) { margin-top: 0; }
summary { cursor: var(--cursor-pointer); }
summary:hover { color: var(--color-gold); }
.servers { margin-top: 1.25rem; }
.total { display: flex; flex-wrap: wrap; gap: 1rem 2.5rem; padding: 1rem 1.15rem; background: #f2ecff; color: #2b1759; }
.total span { display: grid; gap: .2rem; }
.total small { color: #56427f; }
.total b { font-family: var(--font-pixel); font-weight: 600; font-size: 1.9rem; line-height: 1; }
.row { display: flex; flex-wrap: wrap; gap: .75rem; }
.s-hint { margin: 0; }
</style>
