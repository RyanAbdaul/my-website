<script setup lang="ts">
import { reactive, ref } from 'vue'
import { api } from '@/lib/api'
import { EXTRA_GROUPS } from '@/lib/services'
import type { AdminExtra, ServicePrices } from '../types'
import { run } from '../ui'
import AModal from './AModal.vue'

/** The words of an extra, in both languages. Without `extra` it makes a new one. */
const props = defineProps<{ prices: ServicePrices; extra?: AdminExtra }>()
const emit = defineEmits<{ close: []; saved: [prices: ServicePrices] }>()
const busy = ref(false)
const form = reactive<AdminExtra>({
  ...(props.extra ?? {
    code: '', period: 'ONCE', price: 0, currency: 'EGP', adds: null, provider: null, choice: null, active: true, group: 'FEATURES', techName: '', nameEn: '', nameAr: '',
    textEn: '', textAr: '', adviceEn: '', adviceAr: '', exampleEn: '', exampleAr: '', recommendedFrom: null, custom: true, forHosting: false,
  }),
})

async function save() {
  busy.value = true
  const saved = await run(
    () => props.extra
      ? api<ServicePrices>('/admin/service-prices', { method: 'PUT', body: JSON.stringify({ ...props.prices, extras: [form] }) })
      : api<ServicePrices>('/admin/service-extras', { method: 'POST', body: JSON.stringify(form) }),
    props.extra ? 'Saved. The website shows it now.' : 'Added. The website shows it now.',
  )
  busy.value = false
  if (saved) emit('saved', saved)
}
</script>

<template>
  <AModal :title="extra ? extra.nameEn : 'Add an extra'" width="min(760px, calc(100vw - 32px))" @close="emit('close')">
    <form id="extra" class="a-stack" @submit.prevent="save">
      <p class="a-muted" style="margin: 0">Write for someone who knows nothing about computers. The technical name shows small, under the plain one.</p>
      <div class="pair">
        <label><span class="a-label">Name in Arabic</span><input v-model="form.nameAr" class="a-input" dir="rtl" required maxlength="160" /></label>
        <label><span class="a-label">Name in English</span><input v-model="form.nameEn" class="a-input" required maxlength="160" /></label>
        <label><span class="a-label">What it does and why it helps, in Arabic</span><textarea v-model="form.textAr" class="a-textarea" dir="rtl" maxlength="2000" /></label>
        <label><span class="a-label">In English</span><textarea v-model="form.textEn" class="a-textarea" maxlength="2000" /></label>
        <label><span class="a-label">My advice, in Arabic: when to take it, and when not</span><textarea v-model="form.adviceAr" class="a-textarea" dir="rtl" maxlength="2000" /></label>
        <label><span class="a-label">In English</span><textarea v-model="form.adviceEn" class="a-textarea" maxlength="2000" /></label>
        <label><span class="a-label">Example of an online clothes shop, in Arabic</span><textarea v-model="form.exampleAr" class="a-textarea" dir="rtl" maxlength="2000" /></label>
        <label><span class="a-label">In English</span><textarea v-model="form.exampleEn" class="a-textarea" maxlength="2000" /></label>
      </div>
      <div class="a-grid-2">
        <label><span class="a-label">Technical name (optional)</span><input v-model="form.techName" class="a-input" maxlength="80" /></label>
        <label><span class="a-label">Recommended from this server up</span><select v-model="form.recommendedFrom" class="a-select"><option :value="null">Never by itself</option><option v-for="plan in prices.plans" :key="plan.code" :value="plan.code">{{ plan.code.toLowerCase() }}</option></select></label>
      </div>
      <template v-if="form.custom">
        <div class="a-grid-2">
          <label><span class="a-label">Price</span><input v-model.number="form.price" class="a-input" type="number" min="0" max="100000" step="0.01" required /></label>
          <label><span class="a-label">Currency</span><select v-model="form.currency" class="a-select"><option value="EGP">pounds</option><option value="USD">dollars</option></select></label>
          <label><span class="a-label">Paid</span><select v-model="form.period" class="a-select"><option value="ONCE">once</option><option value="MONTH">every month</option><option value="YEAR">every year</option></select></label>
          <label><span class="a-label">Where it stands</span><select v-model="form.group" class="a-select"><option v-for="group in EXTRA_GROUPS" :key="group.id" :value="group.id">{{ group.title }}</option></select></label>
        </div>
        <label class="a-check"><input v-model="form.forHosting" type="checkbox" />Also offer it when I only host a website somebody else built</label>
      </template>
    </form>
    <template #footer>
      <button class="a-btn a-btn-ghost" @click="emit('close')">Cancel</button>
      <button class="a-btn a-btn-primary" form="extra" :disabled="busy">{{ extra ? 'Save' : 'Add it' }}</button>
    </template>
  </AModal>
</template>

<style scoped>
.pair { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.a-textarea { min-height: 110px; }
.a-check { margin-top: 12px; }
@media (max-width: 640px) { .pair { grid-template-columns: 1fr; } }
</style>
