<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api } from '@/lib/api'
import { formatDate } from '../format'
import type { LinkedInConnection, OwnerProfile } from '../types'
import { PHOTO_PLACE } from '@/lib/types'
import ImageUpload from '../components/ImageUpload.vue'
import PhotoPlacer from '../components/PhotoPlacer.vue'
import { confirm, run } from '../ui'

const form = ref({ name: '', headline: '', biography: '', photoUrl: '', photoPlace: { ...PHOTO_PLACE }, linkedinUrl: '', githubUrl: '' })
const savedPlace = ref('')
const moved = computed(() => !!savedPlace.value && savedPlace.value !== JSON.stringify(form.value.photoPlace))
const cvUrl = ref<string | null>(null)
const cvBusy = ref(false)
const linkedIn = ref<LinkedInConnection>()
const busy = ref(false)

onMounted(async () => {
  const profile = await run(() => api<OwnerProfile>('/admin/profile'))
  cvUrl.value = profile?.cvUrl ?? null
  if (profile) form.value = { name: profile.name ?? '', headline: profile.headline ?? '', biography: profile.biography ?? '', photoUrl: profile.photoUrl ?? '', photoPlace: profile.photoPlace, linkedinUrl: profile.linkedinUrl ?? '', githubUrl: profile.githubUrl ?? '' }
  animated.value = profile?.animatedTimeline
  if (profile) savedPlace.value = JSON.stringify(profile.photoPlace)
  linkedIn.value = await api<LinkedInConnection>('/linkedin/connection').catch(() => undefined)
})

async function save(success = 'Saved. The About page shows it now.') {
  busy.value = true
  const saved = await run(() => api<OwnerProfile>('/admin/profile', { method: 'PUT', body: JSON.stringify(form.value) }), success)
  if (saved) savedPlace.value = JSON.stringify(saved.photoPlace)
  busy.value = false
}
/** A new photo is saved right away. */
async function onPhoto(url: string) {
  form.value.photoUrl = url
  await save('Photo updated. The About page shows it now.')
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
/** Saved at once, and without the rest of the form. */
const animated = ref<boolean>()
async function animateTimeline(event: Event) {
  const input = event.target as HTMLInputElement
  const on = input.checked
  const profile = await run(() => api<OwnerProfile>('/admin/profile/animated-timeline', { method: 'PUT', body: JSON.stringify({ animated: on }) }), on ? 'Animation on. The About page shows it now.' : 'Animation off. The About page has the plain timeline.')
  if (profile) animated.value = profile.animatedTimeline
  input.checked = !!animated.value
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
      <form class="a-card a-card-pad" @submit.prevent="save()">
        <div class="photo">
          <div>
            <!-- 1000 pixels is twice the largest size it is shown at, so it stays sharp on phones and good screens. -->
            <ImageUpload :model-value="form.photoUrl" folder="site" label="Your photo (About page)" aspect="5 / 6" :max-dimension="1000" :removable="false" @uploaded="onPhoto" />
            <p class="a-hint">A PNG with the background cut out looks best. Without one, the About page uses your built-in photo.</p>
          </div>
          <PhotoPlacer v-if="savedPlace && form.photoUrl" v-model="form.photoPlace" :src="form.photoUrl">
            <button type="button" class="a-btn a-btn-primary" :disabled="!moved || busy" @click="save()">{{ moved ? 'Save' : 'Saved' }}</button>
          </PhotoPlacer>
        </div>
        <div class="a-field"><label class="a-label" for="profilepage-f1">Name</label><input id="profilepage-f1" v-model="form.name" class="a-input" required /></div>
        <div class="a-field"><label class="a-label" for="profilepage-f2">Headline</label><input id="profilepage-f2" v-model="form.headline" class="a-input" placeholder="e.g. Software engineer & teacher" /></div>
        <div class="a-field"><label class="a-label" for="profilepage-f3">Biography</label><textarea id="profilepage-f3" v-model="form.biography" class="a-textarea" rows="8" /></div>
        <div class="a-field"><label class="a-label" for="profilepage-f4">LinkedIn profile</label><input id="profilepage-f4" v-model="form.linkedinUrl" class="a-input" type="url" placeholder="https://www.linkedin.com/in/…" /></div>
        <div class="a-field"><label class="a-label" for="profilepage-f5">GitHub profile</label><input id="profilepage-f5" v-model="form.githubUrl" class="a-input" type="url" placeholder="https://github.com/…" /></div>
        <div class="a-row" style="justify-content: flex-end; margin-top: 16px"><button class="a-btn a-btn-primary" :disabled="busy">Save profile</button></div>
      </form>
      <div class="a-stack">
      <section v-if="animated !== undefined" class="a-card a-card-pad a-stack">
        <h2>About page animation</h2>
        <label class="a-check"><input type="checkbox" role="switch" :checked="animated" @change="animateTimeline" />Animate the timeline</label>
        <p class="a-muted a-small">Your small character walks down “Where I've worked” and fights bugs while people scroll. <a href="/about#experience" target="_blank" rel="noopener" style="color: var(--color-accent)">See it</a></p>
      </section>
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
.photo { display: grid; grid-template-columns: 170px minmax(0, 1fr); gap: 20px; align-items: start; margin-bottom: 22px; }
@media (max-width: 1100px) { .photo { grid-template-columns: 1fr; } .photo > :first-child { max-width: 170px; } }
.layout { display: grid; gap: 14px; grid-template-columns: minmax(0, 1fr) 320px; align-items: start; }
@media (max-width: 900px) { .layout { grid-template-columns: 1fr; } }
</style>
