<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api } from '@/lib/api'
import type { SavedReply } from '../types'
import { run } from '../ui'

/** Feedback for common mistakes. A tap adds it to the text, so several can be combined and edited. */
const text = defineModel<string>({ required: true })
const replies = ref<SavedReply[]>([])
const mode = ref<'use' | 'save' | 'delete'>('use')
const title = ref('')

onMounted(async () => (replies.value = (await run(() => api<SavedReply[]>('/admin/saved-replies'))) ?? []))

async function tap(reply: SavedReply) {
  if (mode.value === 'delete') {
    replies.value = (await run(() => api<SavedReply[]>(`/admin/saved-replies/${reply.id}`, { method: 'DELETE' }), 'Saved reply deleted.')) ?? replies.value
    if (!replies.value.length) mode.value = 'use'
  } else text.value = [text.value.trim(), reply.body].filter(Boolean).join('\n\n')
}
async function save() {
  const saved = await run(() => api<SavedReply[]>('/admin/saved-replies', { method: 'POST', body: JSON.stringify({ title: title.value, body: text.value }) }), 'Saved. It is one tap away next time.')
  if (!saved) return
  replies.value = saved
  title.value = ''
  mode.value = 'use'
}
</script>

<template>
  <div class="replies">
    <p class="a-label">Saved replies</p>
    <div class="a-row">
      <button v-for="reply in replies" :key="reply.id" type="button" class="a-btn a-btn-sm" :class="{ 'a-btn-danger': mode === 'delete' }" :title="reply.body" @click="tap(reply)">{{ mode === 'delete' ? '✕' : '+' }} {{ reply.title }}</button>
      <button v-if="mode !== 'save' && text.trim()" type="button" class="a-btn a-btn-ghost a-btn-sm" @click="mode = 'save'">Save my text as a reply</button>
      <button v-if="replies.length && mode !== 'save'" type="button" class="a-btn a-btn-ghost a-btn-sm" @click="mode = mode === 'delete' ? 'use' : 'delete'">{{ mode === 'delete' ? 'Done' : 'Delete some' }}</button>
      <span v-if="!replies.length && !text.trim()" class="a-hint" style="margin: 0">Write feedback below, then save it here to reuse it.</span>
    </div>
    <form v-if="mode === 'save'" class="a-row" style="margin-top: 8px" @submit.prevent="save">
      <input v-model="title" class="a-input name" maxlength="80" placeholder="Short name, e.g. “NOT IN with NULL”" aria-label="Name of the saved reply" required />
      <button class="a-btn a-btn-primary a-btn-sm" :disabled="!title.trim()">Save</button>
      <button type="button" class="a-btn a-btn-ghost a-btn-sm" @click="mode = 'use'">Cancel</button>
    </form>
  </div>
</template>

<style scoped>
.replies { margin-bottom: 14px; }
.name { flex: 1 1 200px; width: auto; }
</style>
