<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api } from '@/lib/api'
import { formatDate } from '../format'
import type { Pin, PinKind } from '../types'
import { run } from '../ui'

const pins = ref<Pin[]>()
const form = ref({ title: '', link: '', lastDay: '' })
const busy = ref(false)
const kindLabel: Record<PinKind, string> = { COURSE: 'Course', ARTICLE: 'Article', SHORT: 'Short', EVENT: 'Event', ANNOUNCEMENT: 'Announcement' }

onMounted(async () => (pins.value = (await run(() => api<Pin[]>('/admin/pins'))) ?? []))

async function announce() {
  busy.value = true
  const until = form.value.lastDay ? new Date(`${form.value.lastDay}T23:59:59`).toISOString() : null
  const saved = await run(() => api<Pin[]>('/admin/pins', { method: 'PUT', body: JSON.stringify({ kind: 'ANNOUNCEMENT', title: form.value.title, link: form.value.link.trim(), onHome: true, until }) }), 'The announcement is on the home page.')
  busy.value = false
  if (!saved) return
  pins.value = saved
  form.value = { title: '', link: '', lastDay: '' }
}
async function remove(pin: Pin) {
  if (await run(() => api(`/admin/pins/${pin.id}`, { method: 'DELETE' }).then(() => true), 'Pin removed.')) pins.value = pins.value?.filter((item) => item.id !== pin.id)
}
</script>

<template>
  <div class="a-page">
    <div class="a-page-head"><div><h1>Pinned on the site</h1><p>What visitors see first. Pin a course, article, short or event from its own page. Announcements are written here.</p></div></div>

    <form class="a-card a-card-pad" @submit.prevent="announce">
      <h2>New announcement</h2>
      <div class="a-field" style="margin-top: 12px"><label class="a-label" for="pin-title">Text, shown at the top of the home page</label><input id="pin-title" v-model="form.title" class="a-input" maxlength="200" dir="auto" required /></div>
      <div class="a-grid-2 a-field">
        <div><label class="a-label" for="pin-link">Link (optional)</label><input id="pin-link" v-model="form.link" class="a-input" placeholder="/courses or https://…" autocapitalize="off" /></div>
        <div><label class="a-label" for="pin-until">Last day (optional)</label><input id="pin-until" v-model="form.lastDay" class="a-input" type="date" /></div>
      </div>
      <button class="a-btn a-btn-primary" style="margin-top: 14px" :disabled="busy || !form.title.trim()">Pin announcement</button>
    </form>

    <section class="a-card" style="margin-top: 16px">
      <div v-if="!pins" class="a-card-pad"><div class="a-skeleton" style="height: 90px" /></div>
      <div v-else-if="!pins.length" class="a-empty"><b>Nothing is pinned</b>Use the “☆ Pin” button on a course, article, short or event.</div>
      <table v-else class="a-table">
        <thead><tr><th>What</th><th>Where</th><th>Until</th><th /></tr></thead>
        <tbody>
          <tr v-for="pin in pins" :key="pin.id">
            <td><b dir="auto">{{ pin.title }}</b><div class="a-small a-muted">{{ kindLabel[pin.kind] }}</div></td>
            <td><span v-if="!pin.visible" class="a-badge a-badge-warn">Not showing</span><span v-else class="a-muted">{{ pin.kind === 'ANNOUNCEMENT' ? 'Home page' : pin.onHome ? 'Its page and home' : 'Its page' }}</span></td>
            <td class="a-muted">{{ pin.until ? formatDate(pin.until) : 'No end date' }}</td>
            <td style="text-align: right"><button class="a-btn a-btn-ghost a-btn-sm" @click="remove(pin)">Remove</button></td>
          </tr>
        </tbody>
      </table>
    </section>
  </div>
</template>
