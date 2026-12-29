<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api } from '@/lib/api'
import { timeAgo } from '../format'
import type { TrashedItem } from '../types'
import { run } from '../ui'

const items = ref<TrashedItem[]>()
const keptForDays = ref(30)
const kindLabel: Record<string, string> = { course: 'Course', path: 'Path', section: 'Section', unit: 'Unit', lesson: 'Video', article: 'Article', short: 'Short', event: 'Event', 'service-request': 'Client request', 'service-package': 'Service' }

async function load() {
  const found = await run(() => api<{ keptForDays: number; items: TrashedItem[] }>('/admin/trash'))
  items.value = found?.items ?? []
  keptForDays.value = found?.keptForDays ?? 30
}
onMounted(load)

const daysLeft = (item: TrashedItem) => Math.max(0, Math.ceil(keptForDays.value - (Date.now() - new Date(item.deletedAt).getTime()) / 86_400_000))
async function restore(item: TrashedItem) {
  await run(() => api(`/admin/trash/${item.kind}/${item.id}/restore`, { method: 'POST' }), `“${item.title}” is back.`)
  await load()
}
</script>

<template>
  <div class="a-page">
    <div class="a-page-head"><div><h1>Trash</h1><p>Deleted items stay here for {{ keptForDays }} days. A course comes back with its students and their progress.</p></div></div>
    <section class="a-card">
      <div v-if="!items" class="a-card-pad"><div class="a-skeleton" style="height: 90px" /></div>
      <div v-else-if="!items.length" class="a-empty"><b>The trash is empty</b>Student accounts, access codes, assignments and comments are deleted for good and never show up here.</div>
      <table v-else class="a-table">
        <thead><tr><th>Item</th><th>Deleted</th><th>Gone for good in</th><th /></tr></thead>
        <tbody>
          <tr v-for="item in items" :key="item.id">
            <td><b dir="auto">{{ item.title }}</b><div class="a-small a-muted">{{ kindLabel[item.kind] ?? item.kind }}</div></td>
            <td class="a-muted">{{ timeAgo(item.deletedAt) }}</td>
            <td class="a-muted">{{ daysLeft(item) }} days</td>
            <td style="text-align: right"><button class="a-btn a-btn-sm" @click="restore(item)">Restore</button></td>
          </tr>
        </tbody>
      </table>
    </section>
  </div>
</template>
