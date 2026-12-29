<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api } from '@/lib/api'
import { formatDate, formatDateTime } from '../format'
import { confirm, copy, run } from '../ui'

/** The keys that let Claude do tasks on the site, and how to add one in Claude. */
type Key = { id: string; name: string; canChange: boolean; createdAt: string; endsAt: string; lastUsedAt: string | null; revokedAt: string | null }

const keys = ref<Key[]>()
const address = ref('')
const form = ref({ name: 'Claude', canChange: true })
const busy = ref(false)
/** Only here until you leave the page: the server doesn't keep it. */
const fresh = ref('')

async function load() {
  const found = await run(() => api<{ address: string; keys: Key[] }>('/admin/claude-keys'))
  keys.value = found?.keys ?? []
  address.value = found?.address ?? ''
}
onMounted(load)

const state = (key: Key) => (key.revokedAt ? 'Revoked' : new Date(key.endsAt).getTime() < Date.now() ? 'Ended' : 'Works')
const working = computed(() => (keys.value ?? []).filter((key) => state(key) === 'Works'))
const old = computed(() => (keys.value ?? []).filter((key) => state(key) !== 'Works'))

async function make() {
  busy.value = true
  const made = await run(() => api<{ key: string }>('/admin/claude-keys', { method: 'POST', body: JSON.stringify({ name: form.value.name.trim(), canChange: form.value.canChange }) }), 'Key made. Copy it now.')
  busy.value = false
  if (!made) return
  fresh.value = made.key
  await load()
}
async function revoke(key: Key) {
  if (!(await confirm({ title: `Revoke “${key.name}”?`, message: 'Claude can’t use it any more, from this moment. This can’t be undone, but you can make a new key.', confirmLabel: 'Revoke', danger: true }))) return
  await run(() => api(`/admin/claude-keys/${key.id}`, { method: 'DELETE' }), 'Key revoked.')
  await load()
}
</script>

<template>
  <div class="a-page page">
    <div class="a-page-head">
      <div>
        <h1>Claude</h1>
        <p>Let Claude add classes, courses, paths, articles and students when you ask for it in a chat. Of payments it only sees how many are waiting. It never sees passwords and can’t delete anything.</p>
      </div>
    </div>

    <section v-if="fresh" class="a-card a-card-pad new" aria-live="polite">
      <h2>Copy your key now</h2>
      <p class="a-hint">You won’t see it again. Anyone who has it can use Claude’s connection, so put it only into Claude.</p>
      <code class="a-mono secret">{{ fresh }}</code>
      <button class="a-btn a-btn-primary" @click="copy(fresh, 'Key copied')">Copy the key</button>
    </section>

    <form class="a-card a-card-pad" @submit.prevent="make">
      <h2 style="margin-bottom: 14px">New key</h2>
      <div class="a-field"><label class="a-label" for="claude-name">Name</label><input id="claude-name" v-model="form.name" class="a-input" required maxlength="60" /><p class="a-hint">The log shows it next to everything Claude does.</p></div>
      <label class="a-check" style="margin-top: 12px"><input v-model="form.canChange" type="checkbox" />It may change things, not only read</label>
      <div class="a-row" style="justify-content: flex-end; margin-top: 18px"><button class="a-btn a-btn-primary" :disabled="busy || !form.name.trim()">Make a key</button></div>
    </form>

    <section class="a-card list">
      <div v-if="!keys" class="a-card-pad"><div class="a-skeleton" style="height: 80px" /></div>
      <div v-else-if="!working.length" class="a-empty"><b>Claude isn’t connected</b>No key works at the moment.</div>
      <ul v-else>
        <li v-for="key in working" :key="key.id">
          <div>
            <b>{{ key.name }}</b> <span class="a-badge">{{ key.canChange ? 'Reads and changes' : 'Only reads' }}</span>
            <p class="a-muted">Works until {{ formatDate(key.endsAt) }}. {{ key.lastUsedAt ? `Last used ${formatDateTime(key.lastUsedAt)}.` : 'Not used yet.' }}</p>
          </div>
          <button class="a-btn a-btn-sm" @click="revoke(key)">Revoke</button>
        </li>
      </ul>
    </section>

    <section class="a-card a-card-pad list">
      <h2>Add it to Claude</h2>
      <ol>
        <li>In Claude, open <a href="https://claude.ai/customize/connectors" target="_blank" rel="noopener">Connectors</a>, press Add, then Add custom connector.</li>
        <li>Paste this address: <button type="button" class="a-btn a-btn-ghost a-btn-sm a-mono address" title="Copy" @click="copy(address, 'Address copied')">{{ address }} ⧉</button></li>
        <li>For the sign-in choose API key, paste the key, and send it as “Authorization: Bearer”. If you don’t see API key, choose No sign-in and add a request header called authorization with the word Bearer, a space, and the key.</li>
      </ol>
      <p class="a-hint">A key can’t be changed inside Claude later. For a new key, remove the connector there and add it again.</p>
    </section>

    <details v-if="old.length" class="a-card a-card-pad list">
      <summary>Old keys ({{ old.length }})</summary>
      <p v-for="key in old" :key="key.id" class="a-muted">{{ key.name }}: {{ state(key).toLowerCase() }} {{ formatDate(key.revokedAt ?? key.endsAt) }}</p>
    </details>
    <p class="a-hint">Everything Claude does is in the <RouterLink to="/admin/activity">log</RouterLink>. Closing the site stops Claude too.</p>
  </div>
</template>

<style scoped>
.page { max-width: 720px; }
.new { border-color: var(--a-accent, currentColor); margin-bottom: 14px; }
.secret { display: block; margin: 12px 0; overflow-wrap: anywhere; user-select: all; }
.list { margin-top: 14px; }
.list ul { list-style: none; margin: 0; padding: 0; }
.list ul li { align-items: center; display: flex; gap: 12px; justify-content: space-between; padding: 14px 18px; }
.list ul li + li { border-top: 1px solid var(--a-border); }
.list ol { display: grid; gap: 10px; list-style: decimal; margin: 12px 0; padding-left: 20px; }
.address { height: auto; max-width: 100%; overflow-wrap: anywhere; text-align: left; white-space: normal; }
summary { cursor: pointer; }
</style>
