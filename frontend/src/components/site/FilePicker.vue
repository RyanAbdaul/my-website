<script setup lang="ts">
import { ref } from 'vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import { fileSize } from '@/lib/download'
import { t } from '@/lib/i18n'

/** Several files, by click or drag, with a limit for all of them together. */
const files = defineModel<File[]>({ required: true })
const MOST = 5
const MAX_BYTES = 20 * 1024 * 1024
const TYPES = '.pdf,.zip,.txt,.md,.csv,.json,.sql,.java,.py,.js,.ts,.html,.css,.xml,.yaml,.yml,.png,.jpg,.jpeg,.webp,.gif,.docx,.xlsx,.pptx'
const dragging = ref(false)
const error = ref('')

function add(list: FileList | null | undefined) {
  error.value = ''
  const next = [...files.value, ...(list ?? [])]
  if (next.some((file) => !TYPES.split(',').some((type) => file.name.toLowerCase().endsWith(type)))) error.value = t('This file type isn\'t allowed. Use PDF, ZIP, images, text or code files.')
  else if (next.length > MOST) error.value = t('Send up to 5 files. Put more of them in one ZIP.')
  else if (next.reduce((sum, file) => sum + file.size, 0) > MAX_BYTES) error.value = t('The files must be 20 MB or smaller together. Send a link to bigger ones.')
  else files.value = next
}
function onPick(event: Event) {
  const input = event.target as HTMLInputElement
  add(input.files)
  input.value = '' // so the same file can be picked again after removing it
}
function onDrop(event: DragEvent) {
  dragging.value = false
  add(event.dataTransfer?.files)
}
</script>

<template>
  <div>
    <label class="drop" :class="{ dragging }" @dragover.prevent="dragging = true" @dragleave="dragging = false" @drop.prevent="onDrop">
      <input type="file" multiple :accept="TYPES" class="s-sr-only" @change="onPick" />
      <span><b>{{ t('Click to choose files') }}</b> {{ t('or drag them here') }}<br /><small class="s-muted">{{ t('Up to 5 files, 20 MB together') }}</small></span>
    </label>
    <p v-if="error" class="s-error" role="alert">{{ error }}</p>
    <ul v-if="files.length">
      <li v-for="(file, index) in files" :key="`${file.name}${index}`">
        <PixelIcon name="clip" /><bdi>{{ file.name }}</bdi><span class="s-muted s-small" dir="ltr">{{ fileSize(file.size) }}</span>
        <button type="button" :aria-label="t('Remove {file}', { file: file.name })" @click="files = files.filter((_, i) => i !== index)"><PixelIcon name="close" /></button>
      </li>
    </ul>
  </div>
</template>

<style scoped>
.drop { display: grid; place-items: center; min-height: 7rem; padding: 1rem; text-align: center; line-height: 1.6; cursor: var(--cursor-pointer); background: var(--color-well); border: 3px dashed #6d55a3; }
.drop:hover, .drop.dragging { border-color: var(--color-gold); }
.drop:has(input:focus-visible) { outline: 3px solid var(--color-gold); outline-offset: 3px; }
ul { list-style: none; margin: .75rem 0 0; padding: 0; display: grid; gap: .5rem; }
li { display: flex; align-items: center; gap: .7rem; padding: .3rem .3rem .3rem .8rem; background: var(--color-well); }
li bdi { flex: 1; min-width: 0; overflow-wrap: anywhere; }
li button { display: grid; place-items: center; width: 2.5rem; height: 2.5rem; background: none; border: 0; color: var(--color-muted-ink); }
li button:hover { color: var(--color-gold); }
</style>
