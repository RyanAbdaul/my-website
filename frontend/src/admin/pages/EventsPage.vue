<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '@/lib/api'
import PinButton from '../components/PinButton.vue'
import type { AdminEvent, AdminEventDetail } from '../types'
import { formatDate } from '../format'
import { confirm, deletedToast, run } from '../ui'

const route = useRoute()
const router = useRouter()
const events = ref<AdminEvent[]>()
const detail = ref<AdminEventDetail>()
const busy = ref(false)
const empty = () => ({ title: '', description: '', startsAtCairo: '', durationMinutes: 60, joinUrl: '', recordingUrl: '', capacity: '' as number | '', cancelled: false })
const form = ref(empty())

const eventId = computed(() => route.params.eventId as string | undefined)
const editing = computed(() => !!eventId.value || route.query.new === '1')
const over = (event: AdminEvent) => new Date(event.endsAt).getTime() < Date.now()

const cairo = new Intl.DateTimeFormat('en-GB', { timeZone: 'Africa/Cairo', weekday: 'short', day: 'numeric', month: 'short', year: 'numeric', hour: 'numeric', minute: '2-digit', hour12: true })

async function load() {
  events.value = (await run(() => api<AdminEvent[]>('/admin/events'))) ?? []
}
function show(found: AdminEventDetail | undefined) {
  detail.value = found
  const event = found?.event
  form.value = event
    ? { title: event.title, description: event.description ?? '', startsAtCairo: event.startsAtCairo.slice(0, 16), durationMinutes: event.durationMinutes, joinUrl: event.joinUrl ?? '', recordingUrl: event.recordingUrl ?? '', capacity: event.capacity ?? '', cancelled: event.cancelled }
    : empty()
}
async function open() {
  show(eventId.value ? await run(() => api<AdminEventDetail>(`/admin/events/${eventId.value}`)) : undefined)
}
onMounted(() => Promise.all([load(), open()]))
watch(eventId, open)

async function save(draft: boolean) {
  busy.value = true
  const body = { ...form.value, capacity: form.value.capacity || null, draft }
  const saved = await run(
    () => api<AdminEventDetail>(eventId.value ? `/admin/events/${eventId.value}` : '/admin/events', { method: eventId.value ? 'PUT' : 'POST', body: JSON.stringify(body) }),
    draft ? 'Draft saved.' : 'Saved. The event is on the site.',
  )
  busy.value = false
  if (!saved) return
  show(saved)
  void load()
  if (!eventId.value) void router.replace(`/admin/events/${saved.event.id}`)
}
async function remove() {
  const event = detail.value!.event
  if (!(await confirm({ title: `Delete “${event.title}”?`, message: 'You can bring it back from the trash for 30 days, with its sign-ups. To tell people it is off, mark it as cancelled instead.', confirmLabel: 'Delete event', danger: true }))) return
  if (!(await run(() => api(`/admin/events/${event.id}`, { method: 'DELETE' }).then(() => true)))) return
  deletedToast('Event deleted.', 'event', event.id, load)
  void router.push('/admin/events')
  void load()
}
</script>

<template>
  <div class="a-page">
    <template v-if="!editing">
      <div class="a-page-head">
        <div><h1>Events</h1><p>Live sessions. Students sign up, get the join link, and find the recording afterwards.</p></div>
        <RouterLink to="/admin/events?new=1" class="a-btn a-btn-primary">+ New event</RouterLink>
      </div>
      <section class="a-card">
        <div v-if="!events" class="a-card-pad"><div class="a-skeleton" style="height: 120px" /></div>
        <div v-else-if="!events.length" class="a-empty"><b>No events yet</b>Plan your first live session.</div>
        <table v-else class="a-table">
          <thead><tr><th>Event</th><th>When (Cairo)</th><th>Signed up</th><th>Status</th></tr></thead>
          <tbody>
            <tr v-for="event in events" :key="event.id" class="a-clickable" @click="router.push(`/admin/events/${event.id}`)">
              <td><b dir="auto">{{ event.title }}</b></td>
              <td class="a-muted">{{ cairo.format(new Date(event.startsAt)) }}</td>
              <td>{{ event.signups }}{{ event.capacity ? ` of ${event.capacity}` : '' }} <span class="a-muted">signed up</span></td>
              <td>
                <span v-if="event.draft" class="a-badge a-badge-warn">Draft</span>
                <span v-else-if="event.cancelled" class="a-badge a-badge-danger">Cancelled</span>
                <span v-else-if="over(event)" class="a-badge">{{ event.recordingUrl ? 'Recording added' : 'Over, add the recording' }}</span>
                <span v-else class="a-badge a-badge-ok">Upcoming</span>
              </td>
            </tr>
          </tbody>
        </table>
      </section>
    </template>

    <template v-else>
      <RouterLink to="/admin/events" class="a-small a-muted">← All events</RouterLink>
      <div class="a-page-head" style="margin-top: 8px">
        <h1>{{ eventId ? 'Edit event' : 'New event' }} <span v-if="detail?.event.draft" class="a-badge a-badge-warn" style="vertical-align: middle">Draft</span></h1>
        <div v-if="detail" class="a-row">
          <template v-if="!detail.event.draft">
            <PinButton :key="detail.event.id" kind="EVENT" :target-id="detail.event.id" where="the Events page" />
            <a :href="`/events/${detail.event.id}`" target="_blank" rel="noopener" class="a-btn">View ↗</a>
          </template>
          <button class="a-btn a-btn-danger" @click="remove">Delete</button>
        </div>
      </div>
      <form class="a-card a-card-pad" @submit.prevent="save(false)">
        <div class="a-field"><label class="a-label" for="event-title">Title</label><input id="event-title" v-model="form.title" class="a-input" maxlength="200" dir="auto" required /></div>
        <div class="a-grid-2 a-field">
          <div><label class="a-label" for="event-start">Starts at, Cairo time</label><input id="event-start" v-model="form.startsAtCairo" class="a-input" type="datetime-local" required /></div>
          <div><label class="a-label" for="event-length">Length in minutes</label><input id="event-length" v-model.number="form.durationMinutes" class="a-input" type="number" inputmode="numeric" min="5" max="1440" required /></div>
          <div><label class="a-label" for="event-seats">Seats (empty: no limit)</label><input id="event-seats" v-model.number="form.capacity" class="a-input" type="number" inputmode="numeric" min="1" /></div>
        </div>
        <div class="a-field"><label class="a-label" for="event-text">What it's about (Markdown)</label><textarea id="event-text" v-model="form.description" class="a-textarea" rows="6" dir="auto" /></div>
        <div class="a-field">
          <label class="a-label" for="event-join">Join link (Zoom, Meet, YouTube Live…)</label><input id="event-join" v-model="form.joinUrl" class="a-input" type="url" placeholder="https://…" />
          <p class="a-hint">Only students who signed up can see it.</p>
        </div>
        <div class="a-field"><label class="a-label" for="event-recording">Recording link, after the event</label><input id="event-recording" v-model="form.recordingUrl" class="a-input" type="url" placeholder="https://youtu.be/…" /></div>
        <label v-if="eventId" class="a-check" style="margin-top: 12px"><input v-model="form.cancelled" type="checkbox" />Cancelled: stays on the site, marked as cancelled</label>
        <div class="a-row" style="margin-top: 16px">
          <button class="a-btn a-btn-primary" :disabled="busy">{{ detail && !detail.event.draft ? 'Save changes' : 'Publish' }}</button>
          <button type="button" class="a-btn" :disabled="busy || !form.title.trim() || !form.startsAtCairo" @click="save(true)">{{ detail && !detail.event.draft ? 'Unpublish' : 'Save draft' }}</button>
        </div>
      </form>

      <section v-if="detail" class="a-card" style="margin-top: 16px">
        <div class="a-card-head"><h2>Signed up</h2><span class="a-count">{{ detail.guests.length }}</span></div>
        <p v-if="!detail.remindersReady" class="a-card-pad a-small warn">Email isn't set up on the server, so nobody gets a reminder. Add the mail settings from deploy/README.md. Students can still add the event to their calendar.</p>
        <p v-else class="a-card-pad a-small a-muted" style="margin: 0">Everyone gets an email an hour before the start.</p>
        <table v-if="detail.guests.length" class="a-table">
          <tbody>
            <tr v-for="guest in detail.guests" :key="guest.studentId" class="a-clickable" @click="router.push(`/admin/students/${guest.studentId}`)">
              <td><b>{{ guest.name }}</b><div class="a-small a-muted">{{ guest.email }}</div></td>
              <td class="a-muted">{{ formatDate(guest.signedUpAt) }}</td>
              <td><span v-if="guest.reminded" class="a-badge a-badge-ok">Reminded</span></td>
            </tr>
          </tbody>
        </table>
      </section>
    </template>
  </div>
</template>

<style scoped>
form { max-width: 760px; }
.warn { margin: 0; color: var(--a-warn); line-height: 1.5; }
</style>
