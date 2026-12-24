<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import PixelSprite from '@/components/pixel/PixelSprite.vue'
import { api } from '@/lib/api'
import { itemSprite, packageIcon, PLAN_TEXTS, SERVICE_AREAS } from '@/lib/services'
import type { ServicePackage } from '@/lib/types'
import ExtraEditor from '../components/ExtraEditor.vue'
import PackageEditor from '../components/PackageEditor.vue'
import { formatDateTime, money } from '../format'
import type { AdminExtra, ServicePrices } from '../types'
import { deletedToast, run } from '../ui'

type Tab = 'SERVICES' | 'EXTRAS' | 'SERVERS'
const tab = ref<Tab>('SERVICES')
const prices = ref<ServicePrices>()
const packages = ref<ServicePackage[]>()
const busy = ref(false)
/** What is being edited; 'new' for something that isn't there yet. */
const service = ref<ServicePackage | 'new'>()
const extra = ref<AdminExtra | 'new'>()

const loadPackages = async () => (packages.value = await run(() => api<ServicePackage[]>('/admin/service-packages')))
onMounted(async () => {
  await Promise.all([loadPackages(), run(async () => (prices.value = await api<ServicePrices>('/admin/service-prices')))])
})
const boxes = computed(() => SERVICE_AREAS.filter((area) => area.id !== 'HOST').map((area) => ({ ...area, items: packages.value?.filter((item) => item.area === area.id) ?? [] })))

const PERIOD = { MONTH: 'a month', YEAR: 'a year', ONCE: 'once' }
const ADDED = { BACKUP: ', plus the backup price of the server', SERVER: ', plus the price of a second server' }
/** What the website shows for a price in dollars: rounded up to 5 pounds, like the server does. */
const pounds = (usd: number) => money(Math.ceil(Number((usd * (prices.value?.usdToEgp ?? 0)).toFixed(6)) / 5) * 5)

async function savePrices() {
  busy.value = true
  const saved = await run(() => api<ServicePrices>('/admin/service-prices', { method: 'PUT', body: JSON.stringify(prices.value) }), 'Prices saved. The website shows them now.')
  busy.value = false
  if (saved) prices.value = saved
}
/** Up or down inside its own box. */
async function move(items: ServicePackage[], index: number, by: number) {
  const all = [...(packages.value ?? [])]
  const from = all.indexOf(items[index]!)
  const to = all.indexOf(items[index + by]!)
  ;[all[from], all[to]] = [all[to]!, all[from]!]
  packages.value = all
  const saved = await run(() => api<ServicePackage[]>('/admin/service-packages/order', { method: 'PUT', body: JSON.stringify(all.map((item) => item.id)) }))
  packages.value = saved ?? (await loadPackages())
}
async function remove(item: ServicePackage) {
  if (!(await run(() => api(`/admin/service-packages/${item.id}`, { method: 'DELETE' }).then(() => true)))) return
  await loadPackages()
  deletedToast(`Deleted “${item.titleEn}”.`, 'service-package', item.id, loadPackages)
}
</script>

<template>
  <div class="a-page">
    <div class="a-page-head">
      <div><h1>Services</h1><p>What the Services page offers, in both languages. Changes show at once.</p></div>
      <button v-if="tab === 'SERVICES'" class="a-btn a-btn-primary" :disabled="!prices" @click="service = 'new'">+ Add a service</button>
      <button v-if="tab === 'EXTRAS'" class="a-btn a-btn-primary" :disabled="!prices" @click="extra = 'new'">+ Add an extra</button>
    </div>
    <div class="a-tabs" role="tablist" style="margin-bottom: 14px">
      <button class="a-tab" role="tab" :aria-selected="tab === 'SERVICES'" @click="tab = 'SERVICES'">Services</button>
      <button class="a-tab" role="tab" :aria-selected="tab === 'EXTRAS'" @click="tab = 'EXTRAS'">Extras</button>
      <button class="a-tab" role="tab" :aria-selected="tab === 'SERVERS'" @click="tab = 'SERVERS'">Servers</button>
    </div>
    <div v-if="!prices || !packages" class="a-skeleton" style="height: 320px" />

    <template v-else-if="tab === 'SERVICES'">
      <section v-for="box in boxes" :key="box.id" class="a-card">
        <div class="a-card-head"><h2>{{ box.title }}</h2><span class="a-muted a-small">{{ box.items.length || 'Nothing yet' }}</span></div>
        <div v-for="(item, index) in box.items" :key="item.id" class="service">
          <PixelSprite :sprite="itemSprite(packageIcon(item))" :scale="2" />
          <button class="open" @click="service = item"><b>{{ item.titleEn }}</b><span dir="rtl">{{ item.titleAr }}</span></button>
          <span v-if="item.price != null" class="a-badge" :class="{ 'a-badge-ok': !item.price }">{{ item.price ? `${item.price} EGP` : 'Free' }}</span>
          <span v-if="!item.active" class="a-badge">Hidden</span>
          <span class="a-row tools">
            <button class="a-btn a-btn-ghost a-btn-sm" :disabled="index === 0" :aria-label="`Move ${item.titleEn} up`" @click="move(box.items, index, -1)">↑</button>
            <button class="a-btn a-btn-ghost a-btn-sm" :disabled="index === box.items.length - 1" :aria-label="`Move ${item.titleEn} down`" @click="move(box.items, index, 1)">↓</button>
            <button class="a-btn a-btn-sm" @click="service = item">Edit</button>
            <button class="a-btn a-btn-ghost a-btn-sm" @click="remove(item)">Delete</button>
          </span>
        </div>
      </section>
      <p class="a-hint">In “fix or add something”, your services show after “Add something new”. Hosting, bug fixes and “something else” are always there and need no setup.</p>
    </template>

    <form v-else @submit.prevent="savePrices">
      <p class="a-muted" style="margin-top: 0">Prices in dollars follow the exchange rate: 1 dollar = {{ prices.usdToEgp }} EGP, updated {{ formatDateTime(prices.rateUpdatedAt) }}. Prices in pounds stay as you write them. Untick something to hide it.</p>
      <section v-if="tab === 'SERVERS'" class="a-card">
        <div class="a-card-head"><h2>Servers</h2><span class="a-muted a-small">Contabo's price in dollars, with VAT</span></div>
        <div v-for="plan in prices.plans" :key="plan.code" class="row plan">
          <label class="a-check"><input v-model="plan.active" type="checkbox" /><span><b>{{ PLAN_TEXTS[plan.code]?.name ?? plan.code }}</b><small>{{ plan.vcpu }} cores, {{ plan.ramGb }} GB, {{ plan.diskGb }} GB disk</small></span></label>
          <label><span class="a-label">A month</span><input v-model.number="plan.usdMonth" class="a-input" type="number" min="0" max="100000" step="0.01" required /><small>{{ pounds(plan.usdMonth) }}</small></label>
          <label><span class="a-label">Setup, once</span><input v-model.number="plan.usdSetup" class="a-input" type="number" min="0" max="100000" step="0.01" required /><small>{{ pounds(plan.usdSetup) }}</small></label>
          <label><span class="a-label">Backups</span><input v-model.number="plan.usdBackup" class="a-input" type="number" min="0" max="100000" step="0.01" required /><small>{{ pounds(plan.usdBackup) }}</small></label>
        </div>
      </section>
      <section v-else class="a-card">
        <div class="a-card-head"><h2>Extras</h2><span class="a-muted a-small">0 shows as “Free”</span></div>
        <div v-for="item in prices.extras" :key="item.code" class="row">
          <label class="a-check"><input v-model="item.active" type="checkbox" /><span><b>{{ item.nameEn }}</b><small>{{ item.techName ? `${item.techName}, ` : '' }}{{ item.provider ? `${item.provider}'s price, ` : '' }}{{ PERIOD[item.period] }}{{ item.adds ? ADDED[item.adds] : '' }}</small></span></label>
          <span class="price">
            <input v-model.number="item.price" class="a-input" type="number" min="0" max="100000" step="0.01" required :aria-label="`Price of ${item.nameEn}`" />
            <select v-model="item.currency" class="a-select" :aria-label="`Currency of ${item.nameEn}`"><option value="EGP">pounds</option><option value="USD">dollars</option></select>
            <small>{{ item.currency === 'USD' && item.price ? pounds(item.price) : '' }}</small>
            <button type="button" class="a-btn a-btn-sm" @click="extra = item">Texts</button>
          </span>
        </div>
      </section>
      <div class="save"><button class="a-btn a-btn-primary" :disabled="busy">Save prices</button></div>
    </form>

    <PackageEditor v-if="service && prices" :prices="prices" :item="service === 'new' ? undefined : service" @close="service = undefined" @saved="(saved) => ((packages = saved), (service = undefined))" />
    <ExtraEditor v-if="extra && prices" :prices="prices" :extra="extra === 'new' ? undefined : extra" @close="extra = undefined" @saved="(saved) => ((prices = saved), (extra = undefined))" />
  </div>
</template>

<style scoped>
.a-page { max-width: 960px; }
section + section { margin-top: 16px; }
.service { display: flex; flex-wrap: wrap; align-items: center; gap: 12px; padding: 11px 18px; border-bottom: 1px solid var(--a-border); }
.service:last-child { border-bottom: 0; }
.open { flex: 1; min-width: 180px; display: grid; gap: 2px; padding: 0; border: 0; background: none; color: inherit; text-align: left; font: inherit; }
.open span { justify-self: start; color: var(--a-muted); }
.open:hover b { color: var(--color-gold); }
.tools { gap: 4px; }
.row { display: grid; grid-template-columns: minmax(0, 1fr) auto; gap: 12px; align-items: center; padding: 11px 18px; border-bottom: 1px solid var(--a-border); }
.row:last-child { border-bottom: 0; }
.plan { grid-template-columns: minmax(0, 1fr) repeat(3, 104px); }
.a-check span { display: grid; gap: 2px; }
.a-check b { color: var(--color-ink); }
small { color: var(--a-muted); font-size: 12px; }
.price { display: grid; grid-template-columns: 104px 104px 76px auto; gap: 8px; align-items: center; }
.a-input, .a-select { width: 100%; }
.save { position: sticky; bottom: 0; display: flex; justify-content: flex-end; padding: 14px 0; background: var(--a-bg); }
@media (max-width: 900px) { .save { bottom: calc(60px + env(safe-area-inset-bottom)); } }
@media (max-width: 760px) {
  .row { grid-template-columns: 1fr; padding-inline: 14px; }
  .plan { grid-template-columns: repeat(3, 1fr); }
  .plan .a-check { grid-column: 1 / -1; }
  .price { grid-template-columns: 1fr 1fr 66px auto; }
}
</style>
