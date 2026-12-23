<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api } from '@/lib/api'
import { run } from '../ui'
import AModal from './AModal.vue'
import ImageUpload from './ImageUpload.vue'

/** Where students send InstaPay money: shown to them at checkout. */
type Settings = { address: string | null; phone: string | null; qrUrl: string | null }

const emit = defineEmits<{ close: [] }>()
const form = ref<{ address: string; phone: string; qrUrl: string }>()
const busy = ref(false)
const empty = computed(() => !!form.value && !form.value.address.trim() && !form.value.phone.trim() && !form.value.qrUrl)

onMounted(async () => {
  const saved = await run(() => api<Settings>('/admin/payment-settings/instapay'))
  // Without the saved details an empty form could overwrite them, so don't offer one.
  if (!saved) return emit('close')
  form.value = { address: saved.address ?? '', phone: saved.phone ?? '', qrUrl: saved.qrUrl ?? '' }
})

async function save() {
  busy.value = true
  const saved = await run(
    () => api<Settings>('/admin/payment-settings/instapay', { method: 'PUT', body: JSON.stringify(form.value) }),
    empty.value ? 'Saved. InstaPay is now hidden at checkout.' : 'Saved. Students now see these details at checkout.',
  )
  busy.value = false
  if (saved) emit('close')
}
</script>

<template>
  <AModal title="InstaPay details" width="560px" @close="emit('close')">
    <div v-if="!form" class="a-skeleton" style="height: 320px" />
    <form v-else id="instapay-form" @submit.prevent="save">
      <p class="a-muted a-small" style="margin: 0 0 16px">Students send their money here, so check every detail before you save.</p>
      <div class="a-field" style="max-width: 240px">
        <ImageUpload v-model="form.qrUrl" folder="payments" label="QR code" aspect="1" />
        <p class="a-hint">In the InstaPay app, open your QR code and take a screenshot. Crop it close to the code.</p>
      </div>
      <div class="a-field">
        <label class="a-label" for="instapay-phone">InstaPay phone number</label>
        <input id="instapay-phone" v-model="form.phone" class="a-input" type="tel" inputmode="tel" placeholder="01xxxxxxxxx" />
      </div>
      <div class="a-field">
        <label class="a-label" for="instapay-address">InstaPay email (address)</label>
        <input id="instapay-address" v-model="form.address" class="a-input" type="email" placeholder="yourname@instapay" autocomplete="off" />
      </div>
      <p v-if="empty" class="a-hint" role="status">With all three empty, students can't choose InstaPay.</p>
    </form>
    <template #footer>
      <button class="a-btn" @click="emit('close')">Cancel</button>
      <button class="a-btn a-btn-primary" form="instapay-form" :disabled="!form || busy">{{ busy ? 'Saving…' : 'Save' }}</button>
    </template>
  </AModal>
</template>
