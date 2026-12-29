<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { api } from '@/lib/api'
import AlertsCard from '../components/AlertsCard.vue'
import { formatDateTime, money, timeAgo } from '../format'
import { items, markRead, paymentsVersion, pendingPayments, pendingProjects, pendingSubmissions, requestsVersion, submissionsVersion, waitingClients } from '../notifications'
import type { Dashboard, Today, TodayItem } from '../types'
import { run } from '../ui'

const today = ref<Today>()
const stats = ref<Dashboard>()

async function load() {
  await run(async () => {
    ;[today.value, stats.value] = await Promise.all([api<Today>('/admin/today'), api<Dashboard>('/admin/dashboard')])
  })
}
onMounted(load)
watch([paymentsVersion, submissionsVersion, requestsVersion], load)

/** What needs you, as numbers. Payments also say when a refund has to be sent. */
const needs = computed(() => {
  const refunds = stats.value?.payments.rejectedAwaitingRefund ?? 0
  return [
    { to: '/admin/payments', label: 'Payments', count: pendingPayments.value, note: refunds ? `to review, ${refunds} refund${refunds === 1 ? '' : 's'} to send` : 'to review', alert: refunds > 0 },
    { to: '/admin/submissions', label: 'Code', count: pendingSubmissions.value, note: 'to review' },
    { to: '/admin/projects-to-review', label: 'Projects', count: pendingProjects.value, note: 'to review' },
    { to: '/admin/requests', label: 'Clients', count: waitingClients.value, note: 'waiting for you' },
  ]
})
const latest = computed(() => items.value.slice(0, 6))

const kinds: Record<string, { label: string; tone: string }> = {
  PAYMENT: { label: 'Payment', tone: 'a-badge-warn' },
  REFUND: { label: 'Send refund', tone: 'a-badge-danger' },
  SUBMISSION: { label: 'Code', tone: 'a-badge-accent' },
  PROJECT: { label: 'Project', tone: 'a-badge-accent' },
  SERVICE_REQUEST: { label: 'Client', tone: 'a-badge-ok' },
  CLIENT_CHANGE: { label: 'Addition', tone: 'a-badge-ok' },
  CLIENT_MESSAGE: { label: 'Message', tone: 'a-badge-ok' },
  CLIENT_PROBLEM: { label: 'Problem', tone: 'a-badge-danger' },
  DRAFT_ARTICLE: { label: 'Article', tone: '' },
  DRAFT_REFLECTION: { label: 'Reflection', tone: '' },
  DRAFT_LESSON: { label: 'Lesson', tone: '' },
  DRAFT_SHORT: { label: 'Short', tone: '' },
  DRAFT_EVENT: { label: 'Event', tone: '' },
  DRAFT_COURSE: { label: 'Course', tone: '' },
}
const late = (item: TodayItem) => !!item.dueBy && new Date(item.dueBy).getTime() < Date.now()

/** The server makes one every Friday night; a day more, before it counts as missed. */
const BACKUP_HOURS = 8 * 24
const backup = computed(() => {
  const last = today.value?.lastBackup
  if (!last) return { ok: false, text: 'No tested backup yet. Set up the weekly backup on the server (deploy/README.md).' }
  if (!last.ok) return { ok: false, text: `The backup failed ${timeAgo(last.finishedAt)}: ${last.detail}` }
  const old = Date.now() - new Date(last.finishedAt).getTime() > BACKUP_HOURS * 3_600_000
  return old ? { ok: false, text: `The last tested backup is from ${formatDateTime(last.finishedAt)}. It should run every week.` } : { ok: true, text: `Backup tested ${timeAgo(last.finishedAt)}.` }
})
</script>

<template>
  <div class="a-page">
    <div class="a-page-head">
      <div>
        <h1>Overview</h1>
        <p v-if="today">{{ today.waiting.length ? `${today.waiting.length} waiting for you, oldest first.` : 'Nobody is waiting for you.' }}</p>
      </div>
      <RouterLink to="/admin/add" class="a-btn a-btn-primary wide-only">+ Add something</RouterLink>
    </div>

    <div class="needs">
      <RouterLink v-for="need in needs" :key="need.to" :to="need.to" class="a-card a-stat" :class="{ on: need.count || need.alert }">
        <small>{{ need.label }}</small>
        <strong>{{ need.count }}</strong>
        <span>{{ need.note }}</span>
      </RouterLink>
    </div>

    <section class="a-card">
      <div class="a-card-head"><h2>Waiting for you</h2></div>
      <div v-if="!today" class="a-card-pad"><div class="a-skeleton" style="height: 150px" /></div>
      <div v-else-if="!today.waiting.length" class="a-empty"><b>All caught up</b>New payments, clients and code to review appear here by themselves.</div>
      <RouterLink v-for="item in today?.waiting" :key="item.link" :to="item.link" class="item">
        <span class="a-badge" :class="kinds[item.kind]?.tone">{{ kinds[item.kind]?.label ?? item.kind }}</span>
        <span class="text"><b>{{ item.title }}</b><small class="a-muted">{{ item.subtitle }}</small></span>
        <span class="when" :class="{ late: late(item) }">{{ late(item) ? 'Late, ' : '' }}{{ timeAgo(item.since) }}</span>
      </RouterLink>
    </section>

    <div v-if="stats" class="stats">
      <div class="a-card a-stat">
        <small>Revenue, last 30 days</small>
        <strong>{{ money(stats.payments.revenueLast30Days, stats.payments.currency) }}</strong>
        <span>{{ money(stats.payments.revenueTotal, stats.payments.currency) }} all time</span>
      </div>
      <RouterLink to="/admin/students" class="a-card a-stat">
        <small>Students</small>
        <strong>{{ stats.students }}</strong>
        <span>+{{ stats.newStudentsLast7Days }} this week</span>
      </RouterLink>
      <RouterLink to="/admin/courses" class="a-card a-stat">
        <small>Enrollments</small>
        <strong>{{ stats.enrollments }}</strong>
        <span>in {{ stats.courses }} course{{ stats.courses === 1 ? '' : 's' }}</span>
      </RouterLink>
    </div>

    <section v-if="latest.length" class="a-card">
      <div class="a-card-head"><h2>Latest</h2></div>
      <component :is="item.link ? RouterLink : 'div'" v-for="item in latest" :key="item.id" :to="item.link ?? undefined" class="item news" @click="markRead(item)">
        <span class="text"><b>{{ item.title }}</b><small v-if="item.body" class="a-muted">{{ item.body }}</small></span>
        <span class="when">{{ timeAgo(item.createdAt) }}</span>
      </component>
    </section>

    <section v-if="today?.drafts.length" class="a-card">
      <div class="a-card-head"><h2>Drafts to finish</h2><span class="a-count">{{ today.drafts.length }}</span></div>
      <RouterLink v-for="item in today.drafts" :key="item.link" :to="item.link" class="item">
        <span class="a-badge">{{ kinds[item.kind]?.label ?? item.kind }}</span>
        <span class="text"><b>{{ item.title }}</b><small class="a-muted">{{ item.subtitle }}</small></span>
        <span class="when">{{ timeAgo(item.since) }}</span>
      </RouterLink>
    </section>

    <AlertsCard />
    <p v-if="today" class="backup" :class="{ bad: !backup.ok }">{{ backup.ok ? '✓' : '⚠' }} {{ backup.text }}</p>
  </div>
</template>

<style scoped>
.a-page > section, .stats { margin-top: 16px; }
.needs { display: grid; gap: 14px; grid-template-columns: repeat(4, minmax(0, 1fr)); }
.needs .a-stat strong { color: var(--a-muted); }
.needs .on strong { color: var(--color-gold); }
.needs .on { box-shadow: inset 0 -4px 0 var(--color-gold); }
.needs .a-stat:hover, .stats a:hover { background: var(--a-raised); }
.item { display: grid; grid-template-columns: 104px minmax(0, 1fr) auto; align-items: center; gap: 12px; min-height: 60px; padding: 10px 16px; border-bottom: 1px solid var(--a-border); }
.item:last-child { border-bottom: 0; }
.item:hover { background: var(--a-raised); }
.item.news { grid-template-columns: minmax(0, 1fr) auto; }
.item .a-badge { justify-self: start; }
.text { display: grid; gap: 2px; min-width: 0; }
.text b { overflow-wrap: anywhere; }
.when { color: var(--a-muted); font-size: 12.5px; white-space: nowrap; }
.when.late { color: var(--a-danger); font-weight: 650; }
.stats { display: grid; gap: 14px; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); }
.backup { margin: 16px 2px 0; color: var(--a-muted); line-height: 1.5; }
.backup.bad { color: var(--a-warn); }
@media (max-width: 700px) { .needs { gap: 10px; grid-template-columns: 1fr 1fr; } .needs .a-stat { padding: 12px 14px; } }
@media (max-width: 560px) {
  .item.news .text { grid-column: 1; grid-row: 1; }
  .item { grid-template-columns: minmax(0, 1fr) auto; }
  .item .a-badge { grid-column: 1; }
  .text { grid-column: 1 / -1; grid-row: 2; }
  .when { grid-column: 2; grid-row: 1; }
}
</style>
