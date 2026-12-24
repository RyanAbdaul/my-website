<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import ClosedSite from '@/components/site/ClosedSite.vue'
import { api } from '@/lib/api'
import { checkSite, type SiteStatus } from '@/lib/siteStatus'
import { formatDateTime } from '../format'
import { confirm, run } from '../ui'

/** One switch that stops the whole site for everyone else, and what visitors read meanwhile. */
const saved = ref<SiteStatus>()
const form = ref({ messageAr: '', messageEn: '', opensAt: '', opensByItself: false })
const busy = ref(false)
const preview = ref(false)

/** "2026-12-26T18:00", the way the date field writes it, in this device's time. */
const local = (iso: string) => {
  const time = new Date(iso)
  return new Date(time.getTime() - time.getTimezoneOffset() * 60_000).toISOString().slice(0, 16)
}
function show(status: SiteStatus) {
  saved.value = status
  // A time that has passed is no use for the next closing.
  const coming = status.opensAt && new Date(status.opensAt).getTime() > Date.now()
  form.value = { messageAr: status.messageAr ?? '', messageEn: status.messageEn ?? '', opensAt: coming ? local(status.opensAt!) : '', opensByItself: !!coming && status.opensByItself }
}
onMounted(async () => {
  const status = await run(() => api<SiteStatus>('/admin/site/status'))
  if (status) show(status)
})
const wanted = (closed: boolean): SiteStatus => ({
  closed,
  messageAr: form.value.messageAr.trim() || null,
  messageEn: form.value.messageEn.trim() || null,
  opensAt: form.value.opensAt ? new Date(form.value.opensAt).toISOString() : null,
  opensByItself: !!form.value.opensAt && form.value.opensByItself,
})
const shown = computed(() => wanted(true))

async function save(closed: boolean, message: string) {
  busy.value = true
  const status = await run(() => api<SiteStatus>('/admin/site/status', { method: 'PUT', body: JSON.stringify(wanted(closed)) }), message)
  busy.value = false
  if (!status) return
  show(status)
  await checkSite()
}
async function toggle() {
  if (saved.value?.closed) return save(false, 'The site is open again.')
  if (await confirm({ title: 'Close the site?', message: 'Visitors, students and clients can’t open or send anything until you open it again. You can still use everything.', confirmLabel: 'Close the site', danger: true })) await save(true, 'The site is closed. Only you can use it.')
}
</script>

<template>
  <div class="a-page page">
    <div class="a-page-head"><div><h1>Open or closed</h1><p>Close the site while you fix something, or while you find out what is going on.</p></div></div>
    <div v-if="!saved" class="a-skeleton" style="height: 220px" />
    <template v-else>
      <section class="a-card a-card-pad door" :class="{ shut: saved.closed }">
        <div>
          <h2>{{ saved.closed ? 'The site is closed' : 'The site is open' }}</h2>
          <p class="a-muted">{{ saved.closed ? (saved.opensByItself && saved.opensAt ? `It opens by itself on ${formatDateTime(saved.opensAt)}.` : 'It stays closed until you open it here.') : 'Everyone can use it.' }}</p>
        </div>
        <button class="switch" role="switch" :aria-checked="!saved.closed" aria-label="The site is open" :disabled="busy" @click="toggle"><span /></button>
      </section>

      <form class="a-card a-card-pad" style="margin-top: 14px" @submit.prevent="save(saved.closed, 'Saved.')">
        <h2>What visitors read</h2>
        <p class="a-hint" style="margin-bottom: 14px">All of it is optional. Without a message, the page says that you are fixing a few things and that everything is safe.</p>
        <div class="a-field"><label class="a-label" for="closed-ar">Message in Arabic</label><textarea id="closed-ar" v-model="form.messageAr" class="a-textarea" dir="rtl" maxlength="500" /></div>
        <div class="a-field"><label class="a-label" for="closed-en">Message in English</label><textarea id="closed-en" v-model="form.messageEn" class="a-textarea" maxlength="500" /></div>
        <div class="a-field"><label class="a-label" for="closed-until">Back on</label><input id="closed-until" v-model="form.opensAt" class="a-input" type="datetime-local" /><p class="a-hint">Visitors see this day and time in their own time zone.</p></div>
        <label v-if="form.opensAt" class="a-check" style="margin-top: 12px"><input v-model="form.opensByItself" type="checkbox" />Open the site by itself at that time</label>
        <div class="a-row" style="justify-content: flex-end; margin-top: 18px">
          <button type="button" class="a-btn" @click="preview = true">See the page</button>
          <button class="a-btn a-btn-primary" :disabled="busy">Save</button>
        </div>
      </form>

      <p class="a-hint">While it is closed, the server refuses every request that isn’t yours, so nobody gets around the page. During an update of the server, visitors see a similar page by themselves, and it goes away on its own.</p>
    </template>

    <Teleport to="body">
      <div v-if="preview"><ClosedSite :status="shown" /><button class="a-btn leave" @click="preview = false">✕ Close the preview</button></div>
    </Teleport>
  </div>
</template>

<style scoped>
.page { max-width: 720px; }
.door { display: flex; align-items: center; justify-content: space-between; gap: 18px; border-color: var(--a-ok); }
.door.shut { border-color: var(--a-danger); }
.door p { margin: 6px 0 0; }
.switch { position: relative; flex: none; width: 92px; height: 48px; padding: 0; border: 3px solid #000; background: #6d1f33; cursor: var(--cursor-pointer); }
.switch[aria-checked='true'] { background: #1a7048; }
.switch span { position: absolute; top: 3px; left: 3px; width: 36px; height: 36px; background: #fff; box-shadow: inset 0 -4px 0 #b9a7dd; transition: transform .15s steps(4); }
.switch[aria-checked='true'] span { transform: translateX(44px); }
.switch:focus-visible { outline: 2px solid var(--color-gold); outline-offset: 3px; }
.leave { position: fixed; z-index: 101; left: 50%; bottom: 18px; transform: translateX(-50%); padding: 10px 16px 12px; border: 2px solid #000; background: var(--color-gold); color: #000; font-family: var(--font-pixel); font-size: 19px; line-height: 1; }
@media (prefers-reduced-motion: reduce) { .switch span { transition: none; } }
</style>
