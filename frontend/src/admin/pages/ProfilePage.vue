<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api } from '@/lib/api'
import { formatDate } from '../format'
import type { LinkedInConnection, OwnerProfile } from '../types'
import { run } from '../ui'

const form = ref({ name: '', headline: '', biography: '', photoUrl: '' })
const linkedIn = ref<LinkedInConnection>()
const busy = ref(false)

onMounted(async () => {
  const profile = await run(() => api<OwnerProfile>('/admin/profile'))
  if (profile) form.value = { name: profile.name ?? '', headline: profile.headline ?? '', biography: profile.biography ?? '', photoUrl: profile.photoUrl ?? '' }
  linkedIn.value = await api<LinkedInConnection>('/linkedin/connection').catch(() => undefined)
})

async function save() {
  busy.value = true
  await run(() => api('/admin/profile', { method: 'PUT', body: JSON.stringify(form.value) }), 'Profile saved.')
  busy.value = false
}
async function upload(event: Event) {
  const file = (event.target as HTMLInputElement).files?.[0]
  if (!file) return
  const data = new FormData()
  data.append('photo', file)
  const saved = await run(() => api<OwnerProfile>('/admin/profile/photo', { method: 'POST', body: data }), 'Photo updated.')
  if (saved) form.value.photoUrl = saved.photoUrl ?? ''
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
        <div class="a-row" style="gap: 16px; margin-bottom: 16px">
          <img v-if="form.photoUrl" :src="form.photoUrl" alt="" class="photo" />
          <div v-else class="photo placeholder" />
          <label class="a-btn">Upload photo<input type="file" accept="image/png,image/jpeg,image/webp" hidden @change="upload" /></label>
          <span class="a-hint">JPG, PNG or WebP, up to 5 MB.</span>
        </div>
        <div class="a-field"><label class="a-label" for="profilepage-f1">Name</label><input id="profilepage-f1" v-model="form.name" class="a-input" required /></div>
        <div class="a-field"><label class="a-label" for="profilepage-f2">Headline</label><input id="profilepage-f2" v-model="form.headline" class="a-input" placeholder="e.g. Software engineer & teacher" /></div>
        <div class="a-field"><label class="a-label" for="profilepage-f3">Biography</label><textarea id="profilepage-f3" v-model="form.biography" class="a-textarea" rows="8" /></div>
        <div class="a-row" style="justify-content: flex-end; margin-top: 16px"><button class="a-btn a-btn-primary" :disabled="busy">Save profile</button></div>
      </form>
      <section class="a-card a-card-pad a-stack">
        <h2>LinkedIn</h2>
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
</template>

<style scoped>
.layout { display: grid; gap: 14px; grid-template-columns: minmax(0, 1fr) 320px; align-items: start; }
@media (max-width: 900px) { .layout { grid-template-columns: 1fr; } }
.photo { width: 72px; height: 72px; border-radius: 50%; object-fit: cover; border: 1px solid var(--a-border-strong); }
.placeholder { background: var(--a-raised); }
</style>
