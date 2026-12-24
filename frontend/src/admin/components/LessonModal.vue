<script setup lang="ts">
import { computed, ref } from 'vue'
import { api } from '@/lib/api'
import AModal from './AModal.vue'
import type { Curriculum, Lesson } from '../types'
import { run } from '../ui'
import { videoMinutes } from '../videoLength'

const props = defineProps<{ lesson: Lesson; curriculum: Curriculum }>()
const emit = defineEmits<{ close: []; saved: [Curriculum] }>()

const form = ref({
  title: props.lesson.title,
  videoLink: props.lesson.videoLink ?? '',
  durationMinutes: props.lesson.durationMinutes == null ? '' : String(props.lesson.durationMinutes),
  freePreview: props.lesson.freePreview,
  draft: props.lesson.draft ?? false,
  unitId: props.lesson.unitId ?? '',
})
const busy = ref(false)
const unitOptions = computed(() =>
  props.curriculum.sections.flatMap((section) =>
    section.units.map((unit) => ({ id: unit.id, label: `${section.orderIndex}.${unit.orderIndex}  ${section.title} › ${unit.title}` })),
  ),
)
const unitIsFree = computed(() => props.curriculum.sections.some((section) => section.units.some((unit) => unit.id === props.lesson.unitId && unit.freePreview)))
const embed = computed(() => {
  const link = form.value.videoLink
  const youtube = link.match(/(?:youtu\.be\/|v=|embed\/|shorts\/)([\w-]{11})/)?.[1]
  if (youtube) return `https://www.youtube-nocookie.com/embed/${youtube}`
  const vimeo = link.match(/vimeo\.com\/(?:video\/)?(\d+)/)?.[1]
  return vimeo ? `https://player.vimeo.com/video/${vimeo}` : ''
})

/** Another video has another length. YouTube says it; you can still change it. */
async function readLength() {
  const link = form.value.videoLink
  form.value.durationMinutes = ''
  const length = await videoMinutes(link)
  if (length && form.value.videoLink === link && !form.value.durationMinutes) form.value.durationMinutes = String(length)
}

async function save() {
  busy.value = true
  const result = await run(async () => {
    let curriculum = await api<Curriculum>(`/admin/lessons/${props.lesson.id}`, {
      method: 'PUT',
      body: JSON.stringify({
        title: form.value.title.trim(),
        videoLink: form.value.videoLink.trim() || null,
        durationMinutes: form.value.durationMinutes === '' ? null : Number(form.value.durationMinutes),
        freePreview: form.value.freePreview,
        draft: form.value.draft,
      }),
    })
    if (form.value.unitId && form.value.unitId !== props.lesson.unitId) {
      curriculum = await api<Curriculum>(`/admin/lessons/${props.lesson.id}/move`, { method: 'PUT', body: JSON.stringify({ targetId: form.value.unitId }) })
    }
    return curriculum
  }, 'Video saved.')
  busy.value = false
  if (result) emit('saved', result)
}
</script>

<template>
  <AModal title="Edit video" width="600px" @close="emit('close')">
    <form id="lesson-form" @submit.prevent="save">
      <div class="a-field"><label class="a-label" for="lessonmodal-f1">Title</label><input id="lessonmodal-f1" v-model="form.title" class="a-input" required /></div>
      <div class="a-field"><label class="a-label" for="lessonmodal-f2">Video link</label><input id="lessonmodal-f2" v-model="form.videoLink" class="a-input" type="url" placeholder="https://…" @change="readLength" /></div>
      <iframe v-if="embed" :src="embed" class="preview" title="Video preview" allowfullscreen loading="lazy" />
      <div class="a-grid-2 a-field">
        <div><label class="a-label" for="lessonmodal-f3">Duration (minutes)</label><input id="lessonmodal-f3" v-model="form.durationMinutes" class="a-input" type="number" min="0" placeholder="Read from YouTube" /></div>
        <div style="align-self: end; padding-bottom: 10px"><label class="a-check"><input v-model="form.freePreview" type="checkbox" />Free: anyone can watch</label>
          <p v-if="lesson.free && !lesson.freePreview" class="a-hint">Already free because {{ unitIsFree ? 'its whole unit is free' : 'it is one of the first videos of the course' }}.</p>
        </div>
      </div>
      <div class="a-field"><label class="a-check"><input v-model="form.draft" type="checkbox" />Draft: students can't see it yet</label></div>
      <div class="a-field">
        <label class="a-label" for="lessonmodal-f4">Unit</label>
        <select id="lessonmodal-f4" v-model="form.unitId" class="a-select">
          <option v-if="!lesson.unitId" value="">Not in a unit yet</option>
          <option v-for="option in unitOptions" :key="option.id" :value="option.id">{{ option.label }}</option>
        </select>
        <p class="a-hint">Changing the unit moves the video to the end of that unit.</p>
      </div>
    </form>
    <template #footer>
      <button class="a-btn" @click="emit('close')">Cancel</button>
      <button class="a-btn a-btn-primary" form="lesson-form" :disabled="busy">Save</button>
    </template>
  </AModal>
</template>

<style scoped>
.preview { width: 100%; aspect-ratio: 16 / 9; border: 1px solid var(--a-border); margin-top: 12px; background: #000; }
</style>
