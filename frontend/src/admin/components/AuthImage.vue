<script setup lang="ts">
import { onBeforeUnmount, ref, watch } from 'vue'
import { authToken } from '@/lib/auth'

/** Shows an image that requires the admin's token (e.g. payment receipts). */
const props = defineProps<{ src: string; alt: string }>()
const url = ref('')
const failed = ref(false)

async function load() {
  failed.value = false
  if (url.value) URL.revokeObjectURL(url.value)
  url.value = ''
  try {
    const response = await fetch(props.src, { headers: { Authorization: `Bearer ${authToken.value}` } })
    if (!response.ok) throw new Error()
    url.value = URL.createObjectURL(await response.blob())
  } catch {
    failed.value = true
  }
}
watch(() => props.src, load, { immediate: true })
onBeforeUnmount(() => url.value && URL.revokeObjectURL(url.value))
</script>

<template>
  <a v-if="url" :href="url" target="_blank" rel="noopener" title="Open full size"><img :src="url" :alt="alt" /></a>
  <div v-else-if="failed" class="a-empty">Could not load the image.</div>
  <div v-else class="a-skeleton" style="height: 320px" />
</template>

<style scoped>
img { display: block; width: 100%; max-height: 70svh; object-fit: contain; border-radius: 10px; background: #000; border: 1px solid var(--a-border); }
</style>
