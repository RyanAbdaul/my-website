<script setup lang="ts">
import { computed, ref } from 'vue'
import { api } from '@/lib/api'
import { fileSize } from '@/lib/download'
import type { ProjectMessage } from '@/lib/types'
import { formatDateTime } from '../format'
import { run } from '../ui'
import TemplateField from './TemplateField.vue'

/** The conversation on a client's project page, from your side. */
const props = defineProps<{ requestId: string; messages: ProjectMessage[] }>()
const emit = defineEmits<{ update: [messages: ProjectMessage[]] }>()

const body = ref('')
const files = ref<File[]>([])
const picker = ref<HTMLInputElement>()
const busy = ref(false)
const waiting = computed(() => props.messages.some((message) => message.fromClient && !message.answered))

async function send(path: string, form?: FormData) {
  busy.value = true
  const messages = await run(() => api<ProjectMessage[]>(`/admin/service-requests/${props.requestId}/messages${path}`, { method: 'POST', body: form }), form ? 'Sent. They see it on their project page.' : undefined)
  busy.value = false
  if (messages) emit('update', messages)
  return !!messages
}
async function reply() {
  const form = new FormData()
  form.append('body', body.value)
  for (const file of files.value) form.append('files', file)
  if (!(await send('', form))) return
  body.value = ''
  files.value = []
  if (picker.value) picker.value.value = ''
}
</script>

<template>
  <div class="a-card a-card-pad">
    <h3>Messages</h3>
    <p v-if="!messages.length" class="a-muted" style="margin: 6px 0 0">Nothing yet. What you write here shows on their project page.</p>
    <ol v-else>
      <li v-for="message in messages" :key="message.id" :class="{ mine: !message.fromClient }">
        <small class="a-muted">{{ message.fromClient ? 'Client' : 'You' }}, {{ formatDateTime(message.createdAt) }} <span v-if="message.problem" class="a-badge a-badge-danger">Problem</span></small>
        <p v-if="message.body" dir="auto">{{ message.body }}</p>
        <a v-for="file in message.files" :key="file.url" :href="file.url" :download="file.name" class="a-btn a-btn-sm">↓ {{ file.name }} ({{ fileSize(file.size) }})</a>
      </li>
    </ol>
    <form @submit.prevent="reply">
      <TemplateField v-slot="{ id }" v-model="body" label="Your message" box="message" :max="5000"><textarea :id="id" v-model="body" class="a-textarea" dir="auto" maxlength="5000" placeholder="Write to the client" /></TemplateField>
      <input ref="picker" type="file" multiple aria-label="Files" @change="files = [...(($event.target as HTMLInputElement).files ?? [])]" />
      <div class="a-row">
        <button class="a-btn a-btn-primary" :disabled="busy || (!body.trim() && !files.length)">Send</button>
        <button v-if="waiting" type="button" class="a-btn a-btn-ghost" :disabled="busy" @click="send('/answered')">No answer needed</button>
      </div>
    </form>
  </div>
</template>

<style scoped>
ol { list-style: none; margin: 12px 0 0; padding: 0; display: grid; gap: 8px; max-height: 420px; overflow-y: auto; }
li { justify-self: start; max-width: 88%; padding: 9px 12px; background: var(--a-raised); }
li.mine { justify-self: end; background: var(--color-tertiary); }
li p { margin: 4px 0 0; white-space: pre-wrap; overflow-wrap: anywhere; line-height: 1.5; }
li .a-btn { margin-top: 6px; }
form { display: grid; gap: 10px; margin-top: 14px; }
</style>
