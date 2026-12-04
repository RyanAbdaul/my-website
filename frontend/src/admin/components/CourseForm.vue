<script setup lang="ts">
import { ref } from 'vue'
import type { CourseInput, CourseStatus } from '../types'
import { courseStatusLabel } from '../format'

const props = defineProps<{ initial?: Partial<CourseInput>; submitLabel: string; busy?: boolean }>()
const emit = defineEmits<{ submit: [CourseInput] }>()

const form = ref({
  title: props.initial?.title ?? '',
  description: props.initial?.description ?? '',
  price: String(props.initial?.price ?? 0),
  thumbnailLink: props.initial?.thumbnailLink ?? '',
  status: (props.initial?.status ?? 'DRAFT') as CourseStatus,
})
const statuses: { id: CourseStatus; hint: string }[] = [
  { id: 'DRAFT', hint: 'Hidden while you build it' },
  { id: 'ACTIVE', hint: 'Listed and open for purchase' },
  { id: 'COMPLETED', hint: 'Listed; all content published' },
  { id: 'ARCHIVED', hint: 'Hidden; existing students keep access' },
]

function submit() {
  emit('submit', {
    title: form.value.title.trim(),
    description: form.value.description.trim(),
    price: Number(form.value.price) || 0,
    thumbnailLink: form.value.thumbnailLink.trim() || null,
    status: form.value.status,
  })
}
</script>

<template>
  <form @submit.prevent="submit">
    <div class="a-field"><label class="a-label" for="courseform-f1">Title</label><input id="courseform-f1" v-model="form.title" class="a-input" required maxlength="255" /></div>
    <div class="a-field"><label class="a-label" for="courseform-f2">Description</label><textarea id="courseform-f2" v-model="form.description" class="a-textarea" required /></div>
    <div class="a-grid-2 a-field">
      <div>
        <label class="a-label" for="courseform-f3">Price (EGP)</label>
        <input id="courseform-f3" v-model="form.price" class="a-input" type="number" min="0" step="1" required />
        <p class="a-hint">0 makes the course free.</p>
      </div>
      <div>
        <label class="a-label" for="courseform-f4">Visibility</label>
        <select id="courseform-f4" v-model="form.status" class="a-select">
          <option v-for="status in statuses" :key="status.id" :value="status.id">{{ courseStatusLabel[status.id] }} — {{ status.hint }}</option>
        </select>
      </div>
    </div>
    <div class="a-field">
      <label class="a-label" for="courseform-f5">Thumbnail image link (optional)</label>
      <input id="courseform-f5" v-model="form.thumbnailLink" class="a-input" type="url" placeholder="https://…" />
      <img v-if="form.thumbnailLink" :src="form.thumbnailLink" alt="" class="thumb" />
    </div>
    <div class="a-row" style="margin-top: 18px; justify-content: flex-end">
      <slot name="extra" />
      <button class="a-btn a-btn-primary" :disabled="busy">{{ submitLabel }}</button>
    </div>
  </form>
</template>

<style scoped>
.thumb { margin-top: 10px; max-width: 260px; border-radius: 10px; border: 1px solid var(--a-border); }
</style>
