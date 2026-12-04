<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { api } from '@/lib/api'
import { methodLabel, money, timeAgo } from '../format'
import { paymentsVersion } from '../notifications'
import type { AdminPayment, Dashboard, Page } from '../types'
import { run } from '../ui'

const stats = ref<Dashboard>()
const pending = ref<AdminPayment[]>([])

async function load() {
  await run(async () => {
    const [dashboard, payments] = await Promise.all([
      api<Dashboard>('/admin/dashboard'),
      api<Page<AdminPayment>>('/admin/payments?status=PENDING&size=5'),
    ])
    stats.value = dashboard
    pending.value = payments.items
  })
}
onMounted(load)
watch(paymentsVersion, load)
</script>

<template>
  <div class="a-page">
    <div class="a-page-head">
      <div>
        <h1>Dashboard</h1>
        <p>What needs your attention, at a glance.</p>
      </div>
      <div class="a-row">
        <RouterLink to="/admin/courses?new=1" class="a-btn">+ New course</RouterLink>
        <RouterLink to="/admin/articles/new" class="a-btn">+ New article</RouterLink>
        <RouterLink to="/admin/access-codes" class="a-btn">+ Access code</RouterLink>
      </div>
    </div>

    <div class="stats">
      <RouterLink to="/admin/payments" class="a-card a-stat" :class="{ attention: stats?.payments.pending }">
        <small>Payments to review</small>
        <strong>{{ stats?.payments.pending ?? '…' }}</strong>
        <span>{{ stats ? money(stats.payments.pendingAmount, stats.payments.currency) + ' waiting' : '' }}</span>
      </RouterLink>
      <RouterLink to="/admin/payments?status=REJECTED" class="a-card a-stat">
        <small>Refunds to send</small>
        <strong>{{ stats?.payments.rejectedAwaitingRefund ?? '…' }}</strong>
        <span>Rejected, money not returned yet</span>
      </RouterLink>
      <RouterLink to="/admin/submissions" class="a-card a-stat" :class="{ attention: stats?.pendingSubmissions }">
        <small>Assignments to review</small>
        <strong>{{ stats?.pendingSubmissions ?? '…' }}</strong>
        <span>Students wait at most 3 days</span>
      </RouterLink>
      <div class="a-card a-stat">
        <small>Revenue, last 30 days</small>
        <strong>{{ stats ? money(stats.payments.revenueLast30Days, stats.payments.currency) : '…' }}</strong>
        <span>{{ stats ? money(stats.payments.revenueTotal, stats.payments.currency) + ' all time' : '' }}</span>
      </div>
      <RouterLink to="/admin/students" class="a-card a-stat">
        <small>Students</small>
        <strong>{{ stats?.students ?? '…' }}</strong>
        <span>+{{ stats?.newStudentsLast7Days ?? 0 }} this week · {{ stats?.enrollments ?? 0 }} enrollments</span>
      </RouterLink>
    </div>

    <section class="a-card" style="margin-top: 18px">
      <div class="a-card-head">
        <h2>Waiting for your review</h2>
        <RouterLink to="/admin/payments" class="a-btn a-btn-sm">Open payments →</RouterLink>
      </div>
      <div v-if="!pending.length" class="a-empty"><b>You're all caught up</b>New payments appear here and in the bell the moment a student submits.</div>
      <div v-else class="a-table-wrap">
        <table class="a-table">
          <tbody>
            <tr v-for="payment in pending" :key="payment.id" class="a-clickable" @click="$router.push(`/admin/payments/${payment.id}`)">
              <td><b>{{ payment.studentName }}</b><div class="a-small a-muted">{{ payment.courseTitle }}</div></td>
              <td>{{ methodLabel[payment.method] }}</td>
              <td><b>{{ money(payment.amount, payment.currency) }}</b></td>
              <td class="a-muted">{{ timeAgo(payment.createdAt) }}</td>
              <td style="text-align: right"><span class="a-btn a-btn-sm a-btn-primary">Review</span></td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>

<style scoped>
.stats { display: grid; gap: 14px; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); }
a.a-stat:hover { border-color: var(--a-border-strong); }
.attention { border-color: color-mix(in srgb, var(--a-warn) 55%, transparent); }
.attention strong { color: var(--a-warn); }
</style>
