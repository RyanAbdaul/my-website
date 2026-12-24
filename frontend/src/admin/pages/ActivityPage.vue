<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '@/lib/api'
import { timeAgo } from '../format'
import type { LogRow, Page } from '../types'
import { run } from '../ui'

/** Everything that happens on the site, newest first. The filters live in the address, so an alert can link to them. */
const route = useRoute()
const router = useRouter()
const kinds = [
  { id: '', label: 'Important' }, { id: 'PROBLEM', label: 'Problems' }, { id: 'SIGN_IN', label: 'Sign-ins' }, { id: 'MONEY', label: 'Money' },
  { id: 'LEARNING', label: 'Learning' }, { id: 'CLIENTS', label: 'Clients' }, { id: 'BROWSING', label: 'Clicks and pages' }, { id: 'ADMIN', label: 'My changes' }, { id: 'ALL', label: 'Everything' },
]
const kindLabel: Record<string, string> = { SIGN_IN: 'Sign-in', MONEY: 'Money', LEARNING: 'Learning', CLIENTS: 'Client', BROWSING: 'Browsing', PROBLEM: 'Problem', ADMIN: 'Admin', OTHER: 'Other' }
const tone: Record<string, string> = { MONEY: 'a-badge-ok', PROBLEM: 'a-badge-danger', SIGN_IN: 'a-badge-accent', CLIENTS: 'a-badge-warn' }

const one = (value: unknown) => (typeof value === 'string' ? value : '')
const kind = ref(one(route.query.kind))
const query = ref(one(route.query.q))
const page = ref(0)
const rows = ref<Page<LogRow>>()
const live = ref(true)

const path = () => `/admin/log?${new URLSearchParams({ kind: kind.value, q: query.value.trim(), page: String(page.value) })}`
let asked = 0
async function load(quiet = false) {
  const mine = ++asked
  const found = quiet ? await api<Page<LogRow>>(path()).catch(() => undefined) : await run(() => api<Page<LogRow>>(path()))
  if (found && mine === asked) rows.value = found
}
let typing: ReturnType<typeof setTimeout> | undefined
function filter() {
  page.value = 0
  void router.replace({ query: { ...(kind.value && { kind: kind.value }), ...(query.value.trim() && { q: query.value.trim() }) } })
  void load()
}
watch(kind, filter)
watch(query, () => {
  clearTimeout(typing)
  typing = setTimeout(filter, 350)
})
// An alert was opened while this page was already showing.
watch(() => route.query, (now) => {
  kind.value = one(now.kind)
  if (one(now.q) !== query.value.trim()) query.value = one(now.q)
})
function turn(by: number) {
  page.value += by
  void load()
}
const refresh = setInterval(() => live.value && !page.value && !document.hidden && void load(true), 10_000)
onMounted(() => void load())
onBeforeUnmount(() => {
  clearInterval(refresh)
  clearTimeout(typing)
})

/** Everything one person did: by account, or by the visit when nobody was signed in. */
function follow(row: LogRow) {
  kind.value = 'ALL'
  query.value = row.actor ?? row.visitor ?? row.address ?? ''
}
const who = (row: LogRow) => row.name ?? row.actor ?? 'Visitor'
const exact = new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit', second: '2-digit' })
</script>

<template>
  <div class="a-page">
    <div class="a-page-head">
      <div><h1>Log</h1><p>What everyone does on the site, newest first. Press a name to see everything that person did.</p></div>
      <div class="a-row"><input v-model="query" class="a-input search" type="search" placeholder="Name, email, course, address…" aria-label="Search the log" /></div>
    </div>
    <div class="a-tabs" style="margin-bottom: 14px"><button v-for="item in kinds" :key="item.id" class="a-tab" :aria-selected="kind === item.id" @click="kind = item.id">{{ item.label }}</button></div>

    <section class="a-card">
      <div class="a-card-head"><span class="a-muted a-small">{{ rows ? `${rows.totalItems} lines` : '' }}</span><label class="a-check"><input v-model="live" type="checkbox" />Refresh by itself</label></div>
      <div v-if="!rows" class="a-card-pad"><div class="a-skeleton" style="height: 160px" /></div>
      <div v-else-if="!rows.items.length" class="a-empty"><b>Nothing here</b>{{ query ? 'Try another word.' : 'New lines appear here by themselves.' }}</div>
      <table v-else class="a-table">
        <thead><tr><th>When</th><th>What</th><th>Who</th><th>From</th></tr></thead>
        <tbody>
          <tr v-for="row in rows.items" :key="row.id" :class="{ bad: row.kind === 'PROBLEM' }">
            <td class="when a-muted" :title="timeAgo(row.at)">{{ exact.format(new Date(row.at)) }}</td>
            <td class="what">
              <span class="a-badge" :class="tone[row.kind]">{{ kindLabel[row.kind] ?? row.kind }}</span>
              <span><strong>{{ row.action }}</strong><span v-if="row.status !== null && row.status >= 400 && row.kind !== 'PROBLEM'" class="refused"> refused</span><small v-if="row.item" class="a-muted" dir="auto">{{ row.item }}</small><small v-if="row.path && row.action === 'Clicked'" class="a-muted" dir="ltr">on {{ row.path }}</small></span>
            </td>
            <td><button class="who" :title="row.actor ?? undefined" @click="follow(row)"><bdi>{{ who(row) }}</bdi></button></td>
            <td class="a-muted a-small">{{ [row.device, row.address].filter(Boolean).join(', ') }}</td>
          </tr>
        </tbody>
      </table>
      <div v-if="rows && rows.totalPages > 1" class="a-row a-card-pad" style="justify-content: flex-end">
        <button class="a-btn a-btn-sm" :disabled="page === 0" @click="turn(-1)">Newer</button>
        <button class="a-btn a-btn-sm" :disabled="page + 1 >= rows.totalPages" @click="turn(1)">Older</button>
      </div>
    </section>
    <p class="a-hint">Clicks and pages are kept for two weeks, everything else for 90 days. Your own clicks aren’t written down, and neither is anything people type.</p>
  </div>
</template>

<style scoped>
.search { width: 280px; }
.when { white-space: nowrap; font-variant-numeric: tabular-nums; }
.what { display: flex; align-items: flex-start; gap: 10px; }
.what .a-badge { flex: none; min-width: 62px; justify-content: center; }
.what small { display: block; text-align: left; margin-top: 2px; font-size: 12.5px; overflow-wrap: anywhere; }
.refused { color: var(--a-danger); }
.bad td { background: color-mix(in srgb, var(--a-danger) 7%, transparent); }
.who { padding: 0; border: 0; background: none; color: var(--color-accent); font: inherit; text-align: start; overflow-wrap: anywhere; cursor: var(--cursor-pointer); }
.who:hover { color: var(--color-gold); text-decoration: underline; }
@media (max-width: 640px) { .search { width: 100%; } .what { flex: 1 1 100%; } .when { flex: 1; } .who { min-height: 32px; } }
</style>
