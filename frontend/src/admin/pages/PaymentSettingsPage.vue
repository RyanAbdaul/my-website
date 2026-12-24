<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api } from '@/lib/api'
import ImageUpload from '../components/ImageUpload.vue'
import PaymentTabs from '../components/PaymentTabs.vue'
import { run } from '../ui'

/** Where students and clients send their money: InstaPay and Vodafone Cash, as shown at checkout. */
type Settings = {
  instapay: { on: boolean; address: string | null; phone: string | null; qrUrl: string | null; name: string | null }
  vodafoneCash: { on: boolean; number: string | null; name: string | null }
}
const form = ref<{ instapay: { on: boolean; address: string; phone: string; qrUrl: string; name: string }; vodafoneCash: { on: boolean; number: string; name: string } }>()
const failed = ref(false)
const busy = ref(false)

function show({ instapay, vodafoneCash }: Settings) {
  form.value = {
    instapay: { on: instapay.on, address: instapay.address ?? '', phone: instapay.phone ?? '', qrUrl: instapay.qrUrl ?? '', name: instapay.name ?? '' },
    vodafoneCash: { on: vodafoneCash.on, number: vodafoneCash.number ?? '', name: vodafoneCash.name ?? '' },
  }
}
onMounted(async () => {
  const saved = await run(() => api<Settings>('/admin/payment-settings'))
  // Without the saved details an empty form could overwrite them, so don't offer one.
  if (saved) show(saved)
  else failed.value = true
})

type State = { label: string; tone: string }
const state = (on: boolean, filled: boolean): State => (!filled ? { label: 'Needs its details', tone: 'a-badge-warn' } : on ? { label: 'Shown at checkout', tone: 'a-badge-ok' } : { label: 'Hidden', tone: '' })
const instapay = computed(() => state(!!form.value?.instapay.on, !!(form.value?.instapay.address.trim() || form.value?.instapay.phone.trim() || form.value?.instapay.qrUrl)))
const vodafone = computed(() => state(!!form.value?.vodafoneCash.on, !!form.value?.vodafoneCash.number.trim()))
const nothing = computed(() => ![instapay.value, vodafone.value].some((item) => item.tone === 'a-badge-ok'))

async function save() {
  busy.value = true
  const saved = await run(() => api<Settings>('/admin/payment-settings', { method: 'PUT', body: JSON.stringify(form.value) }), 'Saved. Everyone who pays sees these details from now on.')
  busy.value = false
  if (saved) show(saved)
}
</script>

<template>
  <div class="a-page">
    <div class="a-page-head">
      <div><h1>Payments</h1><p>Students and clients send their money here, so check every detail before you save.</p></div>
      <PaymentTabs current="settings" />
    </div>

    <div v-if="failed" class="a-card a-empty"><b>The details couldn't be loaded</b>Check your connection and refresh the page.</div>
    <div v-else-if="!form" class="a-skeleton" style="height: 360px" />
    <form v-else @submit.prevent="save">
      <div class="methods">
        <section class="a-card a-card-pad">
          <div class="a-row"><h2>InstaPay</h2><span class="a-badge" :class="instapay.tone">{{ instapay.label }}</span></div>
          <label class="a-check"><input v-model="form.instapay.on" type="checkbox" />People can pay with InstaPay</label>
          <label class="a-field"><span class="a-label">InstaPay phone number</span><input v-model="form.instapay.phone" class="a-input" type="tel" maxlength="30" placeholder="01xxxxxxxxx" autocomplete="off" /></label>
          <label class="a-field"><span class="a-label">InstaPay address</span><input v-model="form.instapay.address" class="a-input" maxlength="255" placeholder="yourname@instapay" autocomplete="off" autocapitalize="off" spellcheck="false" /></label>
          <label class="a-field"><span class="a-label">Name on the account</span><input v-model="form.instapay.name" class="a-input" dir="auto" maxlength="120" autocomplete="off" /></label>
          <div class="a-field qr">
            <ImageUpload v-model="form.instapay.qrUrl" folder="payments" label="QR code" aspect="1" />
            <p class="a-hint">In the InstaPay app, open your QR code and take a screenshot. Crop it close to the code.</p>
          </div>
        </section>

        <section class="a-card a-card-pad">
          <div class="a-row"><h2>Vodafone Cash</h2><span class="a-badge" :class="vodafone.tone">{{ vodafone.label }}</span></div>
          <label class="a-check"><input v-model="form.vodafoneCash.on" type="checkbox" />People can pay with Vodafone Cash</label>
          <label class="a-field"><span class="a-label">Wallet number</span><input v-model="form.vodafoneCash.number" class="a-input" type="tel" maxlength="30" placeholder="01xxxxxxxxx" autocomplete="off" /></label>
          <label class="a-field"><span class="a-label">Name on the wallet</span><input v-model="form.vodafoneCash.name" class="a-input" dir="auto" maxlength="120" autocomplete="off" /></label>
          <p class="a-hint">The name helps people check that they send the money to the right person. Leave it empty to hide it.</p>
        </section>
      </div>
      <p v-if="nothing" class="none" role="status">With both hidden, nobody can pay for a course or a service.</p>
      <div class="a-row"><button class="a-btn a-btn-primary" :disabled="busy">{{ busy ? 'Saving…' : 'Save' }}</button><span class="a-muted a-small">You get an alert whenever these details change.</span></div>
    </form>
  </div>
</template>

<style scoped>
.methods { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 320px), 1fr)); gap: 14px; align-items: start; margin-bottom: 14px; }
.a-check { margin-top: 12px; }
.a-field { display: block; margin-top: 14px; }
.qr { max-width: 240px; }
.none { margin: 0 0 14px; color: var(--a-warn); }
</style>
