<script setup lang="ts">
import { ref } from 'vue'
import { api } from '@/lib/api'
import type { ProjectUpdate } from '@/lib/types'
import { formatDateTime } from '../format'
import { confirm, run } from '../ui'
import TemplateField from './TemplateField.vue'

/** What is done so far. Each line pops up on the client's page, said by your character. */
const props = defineProps<{ requestId: string; updates: ProjectUpdate[]; planned: number }>()
const emit = defineEmits<{ update: [updates: ProjectUpdate[]] }>()
const text = ref('')
const editing = ref<{ id: string; text: string }>()
const busy = ref(false)

async function send(method: string, path: string, body: object | undefined, success: string) {
  busy.value = true
  const updates = await run(() => api<ProjectUpdate[]>(`/admin/service-requests/${props.requestId}/updates${path}`, { method, body: body && JSON.stringify(body) }), success)
  busy.value = false
  if (updates) emit('update', updates)
  return !!updates
}
async function add() {
  if (!busy.value && text.value.trim() && (await send('POST', '', { text: text.value }, 'Your character is telling them now.'))) text.value = ''
}
async function edit() {
  if (editing.value?.text.trim() && (await send('PUT', `/${editing.value.id}`, { text: editing.value.text }, 'Saved.'))) editing.value = undefined
}
async function remove(update: ProjectUpdate) {
  if (await confirm({ title: 'Delete this update?', message: `“${update.text}” disappears from the client's page.`, confirmLabel: 'Delete', danger: true })) await send('DELETE', `/${update.id}`, undefined, 'Deleted.')
}
</script>

<template>
  <div class="a-card a-card-pad">
    <div class="a-row"><h3>What is done so far</h3><span class="a-badge" :class="{ 'a-badge-accent': updates.length }">{{ updates.length }} of about {{ planned }}</span></div>
    <form @submit.prevent="add">
      <TemplateField v-slot="{ id }" v-model="text" label="What did you just finish? Press Enter to tell them" box="update" :max="300">
        <div class="write"><input :id="id" v-model="text" class="a-input" dir="auto" maxlength="300" placeholder="e.g. The database is made and hosted" enterkeyhint="send" /><button class="a-btn a-btn-primary" :disabled="busy || !text.trim()">Tell them</button></div>
      </TemplateField>
    </form>
    <ol v-if="updates.length">
      <li v-for="item in updates" :key="item.id">
        <form v-if="editing?.id === item.id" class="write" @submit.prevent="edit">
          <input v-model="editing.text" class="a-input" dir="auto" maxlength="300" aria-label="The update" />
          <button class="a-btn a-btn-primary a-btn-sm" :disabled="busy || !editing.text.trim()">Save</button>
          <button type="button" class="a-btn a-btn-ghost a-btn-sm" @click="editing = undefined">Cancel</button>
        </form>
        <template v-else>
          <span class="said"><span dir="auto">{{ item.text }}</span><small class="a-muted">{{ formatDateTime(item.createdAt) }}</small></span>
          <button class="a-btn a-btn-ghost a-btn-sm" :aria-label="`Edit “${item.text}”`" @click="editing = { id: item.id, text: item.text }">Edit</button>
          <button class="a-btn a-btn-ghost a-btn-sm a-icon-btn" :aria-label="`Delete “${item.text}”`" @click="remove(item)">✕</button>
        </template>
      </li>
    </ol>
  </div>
</template>

<style scoped>
form { margin-top: 10px; }
.write { display: flex; gap: 8px; }
.write .a-input { flex: 1; min-width: 0; width: auto; }
ol { list-style: none; margin: 14px 0 0; padding: 0; max-height: 320px; overflow-y: auto; }
li { display: flex; align-items: center; gap: 4px; padding: 8px 0; border-top: 1px solid var(--a-border); }
li form { flex: 1; margin: 0; flex-wrap: wrap; }
.said { flex: 1; min-width: 0; display: grid; gap: 2px; overflow-wrap: anywhere; }
</style>
