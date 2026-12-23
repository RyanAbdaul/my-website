<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { api } from '@/lib/api'
import { formatDateTime, timeAgo } from '../format'
import type { ActivityRow, Page } from '../types'
import { run } from '../ui'

const page = ref(0)
const rows = ref<Page<ActivityRow>>()
async function load() {
  rows.value = await run(() => api<Page<ActivityRow>>(`/admin/activity?page=${page.value}`))
}
onMounted(load)
watch(page, load)
</script>

<template>
  <div class="a-page">
    <div class="a-page-head"><div><h1>Activity log</h1><p>Every change made in the admin panel. If you see one you didn't make, change your password.</p></div></div>
    <section class="a-card">
      <div v-if="!rows" class="a-card-pad"><div class="a-skeleton" style="height: 120px" /></div>
      <div v-else-if="!rows.items.length" class="a-empty"><b>Nothing yet</b>Changes you make from now on are listed here.</div>
      <table v-else class="a-table">
        <thead><tr><th>What</th><th>Who</th><th>When</th></tr></thead>
        <tbody>
          <tr v-for="row in rows.items" :key="row.id">
            <td><b>{{ row.action }}</b><div v-if="row.item" class="a-small a-muted" dir="auto">{{ row.item }}</div></td>
            <td class="a-muted">{{ row.actor }}</td>
            <td class="a-muted" :title="formatDateTime(row.at)">{{ timeAgo(row.at) }}</td>
          </tr>
        </tbody>
      </table>
      <div v-if="rows && rows.totalPages > 1" class="a-row a-card-pad" style="justify-content: flex-end">
        <button class="a-btn a-btn-sm" :disabled="page === 0" @click="page--">Newer</button>
        <button class="a-btn a-btn-sm" :disabled="page + 1 >= rows.totalPages" @click="page++">Older</button>
      </div>
    </section>
  </div>
</template>
