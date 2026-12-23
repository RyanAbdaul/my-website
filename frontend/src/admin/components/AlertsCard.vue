<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api } from '@/lib/api'
import { formatDate } from '../format'
import { isIphone, loadPush, pushSettings, pushSupported, removeDevice, thisDevice, turnOnPush } from '../push'
import { run, toast } from '../ui'

const busy = ref(false)
onMounted(() => run(loadPush))

async function turnOn() {
  busy.value = true
  await run(turnOnPush, 'Alerts are on for this device.')
  busy.value = false
}
async function test() {
  const result = await run(() => api<{ delivered: number }>('/admin/push/test', { method: 'POST' }))
  if (result) toast(result.delivered ? 'Test alert sent.' : 'No device accepted the alert. Turn alerts off and on again.', result.delivered ? 'info' : 'error')
}
</script>

<template>
  <section class="a-card">
    <div class="a-card-head"><h2>Phone alerts</h2><button v-if="pushSettings?.devices.length" class="a-btn a-btn-sm" @click="test">Send a test</button></div>
    <div class="a-card-pad a-stack">
      <p v-if="!pushSupported && isIphone" class="note">
        On an iPhone, alerts work from the Home Screen: tap Share, then “Add to Home Screen”, open the new icon and come back here.
      </p>
      <p v-else-if="!pushSupported" class="note">This browser can't show alerts. Try Chrome, Edge or Safari.</p>
      <template v-else-if="!thisDevice">
        <p class="note">Get an alert on this device for every new payment and every answer to review, even when the site is closed.</p>
        <button class="a-btn a-btn-primary" :disabled="busy || !pushSettings" @click="turnOn">{{ busy ? 'Turning on…' : 'Turn on alerts here' }}</button>
      </template>
      <ul v-if="pushSettings?.devices.length" class="devices">
        <li v-for="device in pushSettings.devices" :key="device.id">
          <span><b>{{ device.device }}</b><span v-if="device.endpoint === thisDevice" class="a-badge a-badge-ok">This device</span><small class="a-muted">since {{ formatDate(device.createdAt) }}</small></span>
          <button class="a-btn a-btn-ghost a-btn-sm" @click="run(() => removeDevice(device.id, device.endpoint), 'Alerts are off for that device.')">Turn off</button>
        </li>
      </ul>
    </div>
  </section>
</template>

<style scoped>
.note { margin: 0; line-height: 1.55; color: var(--a-muted); }
.devices { list-style: none; margin: 0; padding: 0; display: grid; gap: 10px; }
.devices li { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.devices li > span { display: flex; flex-wrap: wrap; align-items: center; gap: 4px 10px; }
</style>
