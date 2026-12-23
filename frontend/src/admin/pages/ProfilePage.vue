<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api } from '@/lib/api'
import { formatDate } from '../format'
import type { LinkedInConnection, OwnerProfile } from '../types'
import ImageUpload from '../components/ImageUpload.vue'
import { confirm, run } from '../ui'

const form = ref({ name: '', headline: '', biography: '', photoUrl: '', linkedinUrl: '', githubUrl: '' })
const cvUrl = ref<string | null>(null)
const cvBusy = ref(false)
const linkedIn = ref<LinkedInConnection>()
const busy = ref(false)

onMounted(async () => {
  const profile = await run(() => api<OwnerProfile>('/admin/profile'))
  cvUrl.value = profile?.cvUrl ?? null
  if (profile) form.value = { name: profile.name ?? '', headline: profile.headline ?? '', biography: profile.biography ?? '', photoUrl: profile.photoUrl ?? '', linkedinUrl: profile.linkedinUrl ?? '', githubUrl: profile.githubUrl ?? '' }
  linkedIn.value = await api<LinkedInConnection>('/linkedin/connection').catch(() => undefined)
})

async function save() {
  busy.value = true
  await run(() => api('/admin/profile', { method: 'PUT', body: JSON.stringify(form.value) }), 'Profile saved.')
  busy.value = false
}
/** A new photo is saved right away, like before. */
async function onPhoto(url: string) {
  form.value.photoUrl = url
  await run(() => api('/admin/profile', { method: 'PUT', body: JSON.stringify(form.value) }), 'Photo updated — it now shows on the About page.')
}
/** The CV is saved right away too, separately from the form. */
async function onCv(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  const body = new FormData()
  body.append('cv', file)
  cvBusy.value = true
  const profile = await run(() => api<OwnerProfile>('/admin/profile/cv', { method: 'POST', body }), 'CV uploaded. Visitors can now download it from the About page.')
  cvBusy.value = false
  input.value = ''
  if (profile) cvUrl.value = profile.cvUrl
}
async function removeCv() {
  if (!(await confirm({ title: 'Remove your CV?', message: 'The download button disappears from the About page and the file is deleted.', confirmLabel: 'Remove', danger: true }))) return
  const profile = await run(() => api<OwnerProfile>('/admin/profile/cv', { method: 'DELETE' }), 'CV removed.')
  if (profile) cvUrl.value = null
}
async function connectLinkedIn() {
  const result = await run(() => api<{ authorizationUrl: string }>('/linkedin/authorization-url', { method: 'POST' }))
  if (result) window.location.href = result.authorizationUrl
}
</script>

<template>
  <div class="a-page">
    <div class="a-page-head"><div><h1>Profile & LinkedIn</h1><p>Your public “about me” and the LinkedIn account new articles are shared to.</p></div></div>
    <div class="layout">
      <form class="a-card a-card-pad" @submit.prevent="save">
        <div style="margin-bottom: 18px; max-width: 220px">
          <ImageUpload :model-value="form.photoUrl" folder="site" label="Your photo (About page)" aspect="5 / 6" :removable="false" @uploaded="onPhoto" />
          <p class="a-hint">A PNG with the background cut out looks best. Without one, the About page uses your built-in photo.</p>
        </div>
        <div class="a-field"><label class="a-label" for="profilepage-f1">Name</label><input id="profilepage-f1" v-model="form.name" class="a-input" required /></div>
        <div class="a-field"><label class="a-label" for="profilepage-f2">Headline</label><input id="profilepage-f2" v-model="form.headline" class="a-input" placeholder="e.g. Software engineer & teacher" /></div>
        <div class="a-field"><label class="a-label" for="profilepage-f3">Biography</label><textarea id="profilepage-f3" v-model="form.biography" class="a-textarea" rows="8" /></div>
        <div class="a-field"><label class="a-label" for="profilepage-f4">LinkedIn profile</label><input id="profilepage-f4" v-model="form.linkedinUrl" class="a-input" type="url" placeholder="https://www.linkedin.com/in/…" /></div>
        <div class="a-field"><label class="a-label" for="profilepage-f5">GitHub profile</label><input id="profilepage-f5" v-model="form.githubUrl" class="a-input" type="url" placeholder="https://github.com/…" /></div>
        <div class="a-row" style="justify-content: flex-end; margin-top: 16px"><button class="a-btn a-btn-primary" :disabled="busy">Save profile</button></div>
      </form>
      <div class="a-stack">
      <section class="a-card a-card-pad a-stack">
        <h2>Your CV</h2>
        <span class="a-badge" :class="cvUrl ? 'a-badge-ok' : 'a-badge-warn'">{{ cvUrl ? 'On your About page' : 'Not uploaded' }}</span>
        <p class="a-muted a-small">PDF, up to 10 MB. Anyone visiting the site can download it, so check which phone number and address it shows.</p>
        <label class="a-btn cv" :class="{ 'a-btn-primary': !cvUrl }">
          <input type="file" accept="application/pdf,.pdf" class="cv-input" :disabled="cvBusy" @change="onCv" />
          {{ cvBusy ? 'Uploading…' : cvUrl ? 'Replace CV' : 'Upload CV' }}
        </label>
        <div v-if="cvUrl" class="a-row">
          <a class="a-btn a-btn-ghost a-btn-sm" :href="cvUrl" target="_blank" rel="noopener">Open</a>
          <button class="a-btn a-btn-ghost a-btn-sm" @click="removeCv">Remove</button>
        </div>
      </section>
      <section class="a-card a-card-pad a-stack">
        <h2>LinkedIn posting</h2>
        <p v-if="!linkedIn" class="a-muted">Loading…</p>
        <template v-else-if="!linkedIn.configured">
          <span class="a-badge a-badge-warn">Not set up</span>
          <p class="a-muted a-small">Add LINKEDIN_CLIENT_ID, LINKEDIN_CLIENT_SECRET and LINKEDIN_TOKEN_ENCRYPTION_KEY to the backend's environment.</p>
        </template>
        <template v-else>
          <span class="a-badge" :class="linkedIn.connected ? 'a-badge-ok' : 'a-badge-warn'">{{ linkedIn.connected ? 'Connected' : 'Not connected' }}</span>
          <p v-if="linkedIn.connected" class="a-muted a-small">Access expires {{ formatDate(linkedIn.expiresAt) }}. New articles are posted automatically.</p>
          <button class="a-btn" @click="connectLinkedIn">{{ linkedIn.connected ? 'Reconnect' : 'Connect LinkedIn' }}</button>
        </template>
      </section>
      </div>
    </div>
  </div>
</template>

<style scoped>
.cv { position: relative; justify-content: center; }
.cv:has(:focus-visible) { outline: 2px solid var(--color-accent); outline-offset: 2px; }
.cv-input { position: absolute; width: 1px; height: 1px; opacity: 0; }
.layout { display: grid; gap: 14px; grid-template-columns: minmax(0, 1fr) 320px; align-items: start; }
@media (max-width: 900px) { .layout { grid-template-columns: 1fr; } }
</style>
