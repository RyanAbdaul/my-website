<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api } from '@/lib/api'
import { formatDate } from '../format'
import type { AccessCode, AdminCourse } from '../types'
import { confirm, copy, run } from '../ui'

const codes = ref<AccessCode[]>()
const courses = ref<AdminCourse[]>([])
const form = ref({ courseId: '', code: '', maxRedemptions: '1', expiresAt: '', note: '' })
const busy = ref(false)

async function load() {
  codes.value = (await run(() => api<AccessCode[]>('/admin/access-codes'))) ?? []
}
onMounted(async () => {
  await load()
  courses.value = (await run(() => api<AdminCourse[]>('/admin/courses'))) ?? []
})

async function create() {
  busy.value = true
  const created = await run(() =>
    api<AccessCode>('/admin/access-codes', {
      method: 'POST',
      body: JSON.stringify({
        courseId: form.value.courseId,
        code: form.value.code.trim() || null,
        maxRedemptions: form.value.maxRedemptions ? Number(form.value.maxRedemptions) : null,
        expiresAt: form.value.expiresAt ? new Date(`${form.value.expiresAt}T23:59:59`).toISOString() : null,
        note: form.value.note.trim() || null,
      }),
    }),
  )
  busy.value = false
  if (!created) return
  void copy(created.code, 'Code created and copied')
  form.value = { ...form.value, code: '', note: '' }
  await load()
}
async function toggle(code: AccessCode) {
  await run(() => api(`/admin/access-codes/${code.id}/${code.active ? 'deactivate' : 'activate'}`, { method: 'POST' }), code.active ? 'Code turned off.' : 'Code turned on.')
  await load()
}
async function remove(code: AccessCode) {
  if (!(await confirm({ title: `Delete ${code.code}?`, message: 'Students who already redeemed it keep their access.', confirmLabel: 'Delete', danger: true }))) return
  await run(() => api(`/admin/access-codes/${code.id}`, { method: 'DELETE' }), 'Code deleted.')
  await load()
}
</script>

<template>
  <div class="a-page">
    <div class="a-page-head">
      <div>
        <h1>Access codes</h1>
        <p>Codes that unlock a course for free — for gifts, giveaways and partners. Students redeem them on the course page.</p>
      </div>
    </div>

    <form class="a-card a-card-pad" @submit.prevent="create">
      <h2 style="margin-bottom: 14px">New code</h2>
      <div class="form">
        <div><label class="a-label" for="accesscodespage-f1">Course</label>
          <select id="accesscodespage-f1" v-model="form.courseId" class="a-select" required>
            <option value="" disabled>Choose a course…</option>
            <option v-for="course in courses" :key="course.id" :value="course.id">{{ course.title }}</option>
          </select></div>
        <div><label class="a-label" for="accesscodespage-f2">How many people can use it</label><input id="accesscodespage-f2" v-model="form.maxRedemptions" class="a-input" type="number" min="1" placeholder="Unlimited" /></div>
        <div><label class="a-label" for="accesscodespage-f3">Expires (optional)</label><input id="accesscodespage-f3" v-model="form.expiresAt" class="a-input" type="date" /></div>
        <div><label class="a-label" for="accesscodespage-f4">Custom code (optional)</label><input id="accesscodespage-f4" v-model="form.code" class="a-input a-mono" placeholder="Auto: BASH-XXXX-XXXX" /></div>
        <div><label class="a-label" for="accesscodespage-f5">Note for yourself</label><input id="accesscodespage-f5" v-model="form.note" class="a-input" placeholder="e.g. Giveaway on LinkedIn" /></div>
        <div style="align-self: end"><button class="a-btn a-btn-primary" style="width: 100%" :disabled="busy || !form.courseId">Create code</button></div>
      </div>
    </form>

    <section class="a-card" style="margin-top: 16px">
      <div v-if="!codes" class="a-card-pad"><div class="a-skeleton" style="height: 100px" /></div>
      <div v-else-if="!codes.length" class="a-empty"><b>No codes yet</b>Create one above.</div>
      <div v-else class="a-table-wrap">
        <table class="a-table">
          <thead><tr><th>Code</th><th>Course</th><th>Used</th><th>Expires</th><th>Note</th><th>Status</th><th /></tr></thead>
          <tbody>
            <tr v-for="code in codes" :key="code.id">
              <td><button class="a-btn a-btn-ghost a-btn-sm a-mono" title="Copy" @click="copy(code.code)">{{ code.code }} ⧉</button></td>
              <td>{{ code.courseTitle }}</td>
              <td>{{ code.redemptions }} / {{ code.maxRedemptions ?? '∞' }}</td>
              <td class="a-muted">{{ code.expiresAt ? formatDate(code.expiresAt) : 'Never' }}</td>
              <td class="a-muted">{{ code.note ?? '' }}</td>
              <td><span class="a-badge" :class="code.usable ? 'a-badge-ok' : ''">{{ code.usable ? 'Usable' : code.active ? 'Used up / expired' : 'Off' }}</span></td>
              <td style="text-align: right; white-space: nowrap">
                <button class="a-btn a-btn-ghost a-btn-sm" @click="toggle(code)">{{ code.active ? 'Turn off' : 'Turn on' }}</button>
                <button class="a-btn a-btn-ghost a-btn-sm" @click="remove(code)">Delete</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>

<style scoped>
.form { display: grid; gap: 14px; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); }
</style>
