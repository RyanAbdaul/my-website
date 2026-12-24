<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import PixelSprite from '@/components/pixel/PixelSprite.vue'
import { api } from '@/lib/api'
import { isDatabase, MANAGED, PLAN_TEXTS } from '@/lib/services'
import { SERVICE_ITEMS, SERVICE_LABELS } from '@/lib/sprites'
import type { ServicePackage } from '@/lib/types'
import type { AdminExtra, ServicePrices } from '../types'
import { run } from '../ui'
import AModal from './AModal.vue'

/** A ready-made service with everything it brings. Without `item` it makes a new one. */
const props = defineProps<{ prices: ServicePrices; item?: ServicePackage }>()
const emit = defineEmits<{ close: []; saved: [packages: ServicePackage[]] }>()
const busy = ref(false)
const form = reactive<ServicePackage>(JSON.parse(JSON.stringify(props.item ?? {
  id: null, area: 'WEBSITE', icon: 'web', titleEn: '', titleAr: '', techName: '', textEn: '', textAr: '', explainEn: '', explainAr: '', featuresEn: '', featuresAr: '',
  hosted: true, price: null, plan: 'SMALL', selected: ['NEON_1', 'FIREWALL', 'DDOS_CDN'], recommended: [], free: [], active: true,
})))
/** With a server, after a look, or a price that is known. */
const paid = computed({
  get: () => (form.hosted ? 'SERVER' : form.price === null ? 'LOOK' : 'FIXED'),
  set: (way) => Object.assign(form, { hosted: way === 'SERVER', price: way === 'FIXED' ? form.price ?? 0 : null, plan: way === 'SERVER' ? form.plan ?? 'SMALL' : form.plan }),
})
const extras = computed(() => props.prices.extras.filter((extra) => extra.active && extra.code !== MANAGED))
type List = 'selected' | 'recommended' | 'free'
function toggle(list: List, extra: AdminExtra) {
  const has = form[list].includes(extra.code)
  // Only one database can be ticked.
  const others = list === 'selected' && isDatabase(extra.code) ? form[list].filter((code) => !isDatabase(code)) : form[list].filter((code) => code !== extra.code)
  form[list] = has ? others : [...others, extra.code]
}

async function save() {
  busy.value = true
  const saved = await run(
    () => api<ServicePackage[]>(`/admin/service-packages${props.item ? `/${props.item.id}` : ''}`, { method: props.item ? 'PUT' : 'POST', body: JSON.stringify(form) }),
    props.item ? 'Saved. The website shows it now.' : 'Added. The website shows it now.',
  )
  busy.value = false
  if (saved) emit('saved', saved)
}
</script>

<template>
  <AModal :title="item ? item.titleEn : 'Add a service'" width="min(820px, 100vw)" side @close="emit('close')">
    <form id="package" class="a-stack" @submit.prevent="save">
      <div class="pair">
        <label><span class="a-label">Name in Arabic</span><input v-model="form.titleAr" class="a-input" dir="rtl" required maxlength="160" /></label>
        <label><span class="a-label">Name in English</span><input v-model="form.titleEn" class="a-input" required maxlength="160" /></label>
        <label><span class="a-label">One sentence about it, in Arabic</span><textarea v-model="form.textAr" class="a-textarea low" dir="rtl" required maxlength="500" /></label>
        <label><span class="a-label">In English</span><textarea v-model="form.textEn" class="a-textarea low" required maxlength="500" /></label>
        <label><span class="a-label">What they get, in Arabic. One thing on each line</span><textarea v-model="form.featuresAr" class="a-textarea" dir="rtl" maxlength="4000" /></label>
        <label><span class="a-label">In English</span><textarea v-model="form.featuresEn" class="a-textarea" maxlength="4000" /></label>
        <label><span class="a-label">“What is this, in simple words?”, in Arabic (optional)</span><textarea v-model="form.explainAr" class="a-textarea" dir="rtl" maxlength="2000" /></label>
        <label><span class="a-label">In English</span><textarea v-model="form.explainEn" class="a-textarea" maxlength="2000" /></label>
      </div>
      <div class="a-grid-2">
        <label><span class="a-label">Which box</span><select v-model="form.area" class="a-select"><option value="WEBSITE">Get a website</option><option value="BUSINESS">Make work easier</option><option value="CODE">Fix or improve your code</option></select></label>
        <label><span class="a-label">Technical name (optional)</span><input v-model="form.techName" class="a-input" maxlength="80" placeholder="e.g. CRM" /></label>
        <label><span class="a-label">How it is paid</span><select v-model="paid" class="a-select"><option value="SERVER">They choose a server and extras</option><option value="FIXED">It's free, or has a fixed price</option><option value="LOOK">I look at it, then say the price</option></select></label>
        <label v-if="paid === 'FIXED'"><span class="a-label">Price in pounds, once. 0 is free</span><input v-model.number="form.price" class="a-input" type="number" min="0" max="1000000" step="1" required /></label>
        <label v-if="form.hosted"><span class="a-label">The server that fits</span><select v-model="form.plan" class="a-select"><option v-for="plan in prices.plans" :key="plan.code" :value="plan.code">{{ PLAN_TEXTS[plan.code]?.name ?? plan.code }}</option></select></label>
      </div>
      <div>
        <span class="a-label">Picture</span>
        <div class="icons"><button v-for="(label, name) in SERVICE_LABELS" :key="name" type="button" :title="label" :aria-label="label" :aria-pressed="form.icon === name" @click="form.icon = name"><PixelSprite :sprite="SERVICE_ITEMS[name]" :scale="2" /></button></div>
      </div>
      <div v-if="form.hosted">
        <span class="a-label">Extras with this service</span>
        <table class="a-table">
          <thead><tr><th>Extra</th><th>Ticked</th><th>Recommended</th><th>Free</th></tr></thead>
          <tbody>
            <tr v-for="extra in extras" :key="extra.code">
              <td>{{ extra.nameEn }}</td>
              <td v-for="list in (['selected', 'recommended', 'free'] as const)" :key="list"><input type="checkbox" :checked="form[list].includes(extra.code)" :aria-label="`${extra.nameEn}: ${list}`" @change="toggle(list, extra)" /></td>
            </tr>
          </tbody>
        </table>
      </div>
      <label class="a-check"><input v-model="form.active" type="checkbox" />Show it on the website</label>
    </form>
    <template #footer>
      <button class="a-btn a-btn-ghost" @click="emit('close')">Cancel</button>
      <button class="a-btn a-btn-primary" form="package" :disabled="busy">{{ item ? 'Save' : 'Add it' }}</button>
    </template>
  </AModal>
</template>

<style scoped>
.pair { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.a-textarea { min-height: 120px; }
.a-textarea.low { min-height: 64px; }
.icons { display: flex; flex-wrap: wrap; gap: 6px; }
.icons button { padding: 6px; border: 2px solid var(--color-line); background: var(--a-raised); }
.icons button[aria-pressed='true'] { border-color: var(--color-gold); }
.a-table td, .a-table th { padding: 8px 6px; }
.a-table input { width: 18px; height: 18px; accent-color: var(--color-primary); }
@media (max-width: 640px) { .pair { grid-template-columns: 1fr; } }
</style>
