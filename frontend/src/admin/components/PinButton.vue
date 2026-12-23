<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api } from '@/lib/api'
import type { Pin, PinKind } from '../types'
import { run } from '../ui'
import AModal from './AModal.vue'

/** Pins an item to the top of its page, and of the home page if wanted. */
const props = defineProps<{ kind: PinKind; targetId: string; where: string; small?: boolean }>()
const pins = ref<Pin[]>([])
const open = ref(false)
const onHome = ref(true)
const lastDay = ref('')
const pin = computed(() => pins.value.find((item) => item.kind === props.kind && item.targetId === props.targetId))

onMounted(async () => (pins.value = await api<Pin[]>('/admin/pins').catch(() => [])))

function show() {
  onHome.value = pin.value?.onHome ?? true
  lastDay.value = pin.value?.until ? localDay(new Date(pin.value.until)) : ''
  open.value = true
}
const localDay = (date: Date) => new Date(date.getTime() - date.getTimezoneOffset() * 60_000).toISOString().slice(0, 10)

async function save() {
  const until = lastDay.value ? new Date(`${lastDay.value}T23:59:59`).toISOString() : null
  const saved = await run(() => api<Pin[]>('/admin/pins', { method: 'PUT', body: JSON.stringify({ kind: props.kind, targetId: props.targetId, onHome: onHome.value, until }) }), 'Pinned.')
  if (saved) (pins.value = saved), (open.value = false)
}
async function unpin() {
  const id = pin.value!.id
  if (!(await run(() => api(`/admin/pins/${id}`, { method: 'DELETE' }).then(() => true), 'Pin removed.'))) return
  pins.value = pins.value.filter((item) => item.id !== id)
  open.value = false
}
</script>

<template>
  <button type="button" class="a-btn" :class="{ 'a-btn-sm': small }" @click="show">{{ pin ? '★ Pinned' : '☆ Pin' }}</button>
  <AModal v-if="open" title="Pin to the top" width="440px" @close="open = false">
    <p class="a-muted" style="margin: 0 0 12px">It goes to the top of {{ where }}.</p>
    <label class="a-check"><input v-model="onHome" type="checkbox" />Also show it on the home page</label>
    <div class="a-field" style="margin-top: 14px">
      <label class="a-label" :for="`pin-until-${targetId}`">Last day (optional)</label>
      <input :id="`pin-until-${targetId}`" v-model="lastDay" class="a-input" type="date" :min="localDay(new Date())" />
      <p class="a-hint">Empty: it stays until you remove it.</p>
    </div>
    <template #footer>
      <button v-if="pin" class="a-btn a-btn-danger" style="margin-right: auto" @click="unpin">Remove pin</button>
      <button class="a-btn a-btn-primary" @click="save">{{ pin ? 'Save' : 'Pin it' }}</button>
    </template>
  </AModal>
</template>
