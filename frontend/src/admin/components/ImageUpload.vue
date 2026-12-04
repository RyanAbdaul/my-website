<script setup lang="ts">
import { ref } from 'vue'
import { uploadImage, type UploadFolder } from '../upload'
import { toast, errorMessage } from '../ui'

/** Click (or drop) to upload a picture; v-model is the picture's URL. */
const model = defineModel<string>({ default: '' })
const props = withDefaults(
  defineProps<{ folder: UploadFolder; label?: string; aspect?: string; maxDimension?: number; removable?: boolean; round?: boolean }>(),
  { label: 'Image', aspect: '16 / 9', maxDimension: 1600, removable: true, round: false },
)
const emit = defineEmits<{ uploaded: [string] }>()
const busy = ref(false)
const over = ref(false)
const input = ref<HTMLInputElement>()

async function handle(file: File | undefined | null) {
  if (!file) return
  busy.value = true
  try {
    const url = await uploadImage(file, props.folder, props.maxDimension)
    model.value = url
    emit('uploaded', url)
  } catch (reason) {
    toast(errorMessage(reason), 'error')
  } finally {
    busy.value = false
    if (input.value) input.value.value = ''
  }
}
function onDrop(event: DragEvent) {
  over.value = false
  void handle(event.dataTransfer?.files[0])
}
</script>

<template>
  <div class="upload">
    <span class="a-label">{{ label }}</span>
    <label
      class="box" :class="{ over, busy, filled: !!model, round }" :style="{ aspectRatio: round ? '1' : aspect }"
      @dragover.prevent="over = true" @dragleave="over = false" @drop.prevent="onDrop"
    >
      <input ref="input" type="file" accept="image/png,image/jpeg,image/webp" class="hidden-input" :aria-label="`Upload ${label.toLowerCase()}`" :disabled="busy" @change="handle(($event.target as HTMLInputElement).files?.[0])" />
      <img v-if="model" :src="model" alt="" />
      <span v-if="busy" class="state">Uploading…</span>
      <span v-else-if="!model" class="state"><b>Click to upload</b><small>or drop a picture here · PNG, JPG, WebP</small></span>
      <span v-else class="hover">Click to replace</span>
    </label>
    <button v-if="model && removable && !busy" type="button" class="a-btn a-btn-ghost a-btn-sm" @click="model = ''">Remove</button>
  </div>
</template>

<style scoped>
.upload { display: grid; gap: 6px; justify-items: start; }
.upload .a-label { margin: 0; }
.box { position: relative; width: 100%; max-width: 360px; display: grid; place-items: center; overflow: hidden; cursor: pointer; border-radius: 12px; border: 1.5px dashed var(--a-border-strong); background: var(--a-bg); text-align: center; transition: border-color .15s, background .15s; }
.box.round { max-width: 140px; border-radius: 50%; }
.box:hover, .box.over { border-color: var(--color-accent); background: color-mix(in srgb, var(--color-primary) 8%, var(--a-bg)); }
.box:has(input:focus-visible) { outline: 2px solid var(--color-accent); outline-offset: 2px; }
.box.filled { border-style: solid; }
.box img { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: contain; }
.box.round img { object-fit: cover; }
.state { position: relative; display: grid; gap: 4px; padding: 10px; color: var(--a-muted); font-size: 13px; }
.state b { color: var(--color-ink); }
.busy .state { background: rgb(0 0 0 / 60%); border-radius: 8px; color: var(--color-ink); }
.hover { position: absolute; inset: auto 0 0; padding: 6px; font-size: 12px; background: rgb(0 0 0 / 65%); opacity: 0; transition: opacity .15s; }
.box:hover .hover { opacity: 1; }
.hidden-input { position: absolute; width: 1px; height: 1px; opacity: 0; }
</style>
