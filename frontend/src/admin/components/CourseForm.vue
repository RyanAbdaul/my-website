<script setup lang="ts">
import { ref } from 'vue'
import type { CourseInput, CourseStatus } from '../types'
import { courseStatusLabel } from '../format'
import CoverPicker from './CoverPicker.vue'

const props = defineProps<{ initial?: Partial<CourseInput>; submitLabel: string; busy?: boolean }>()
const emit = defineEmits<{ submit: [CourseInput] }>()

const form = ref({
  title: props.initial?.title ?? '',
  description: props.initial?.description ?? '',
  price: String(props.initial?.price ?? 0),
  thumbnailLink: props.initial?.thumbnailLink ?? '',
  status: (props.initial?.status ?? 'DRAFT') as CourseStatus,
  freeLessons: String(props.initial?.freeLessons ?? 3),
  alwaysFree: props.initial?.alwaysFree ?? false,
})
const statuses: { id: CourseStatus; hint: string }[] = [
  { id: 'DRAFT', hint: 'Hidden while you build it' },
  { id: 'COMING_SOON', hint: 'Shown locked on its paths, and nowhere else' },
  { id: 'ACTIVE', hint: 'Listed and open for purchase' },
  { id: 'PAUSED', hint: 'Listed and open; new videos take a break' },
  { id: 'ON_HOLD', hint: 'Listed, but nobody new can join' },
  { id: 'COMPLETED', hint: 'Listed and open; all content published' },
  { id: 'ARCHIVED', hint: 'Hidden; existing students keep access' },
]

function submit() {
  emit('submit', {
    title: form.value.title.trim(),
    description: form.value.description.trim(),
    price: Number(form.value.price) || 0,
    thumbnailLink: form.value.thumbnailLink.trim() || null,
    status: form.value.status,
    freeLessons: Number(form.value.freeLessons) || 0,
    alwaysFree: form.value.alwaysFree && !Number(form.value.price),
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
        <p class="a-hint">What it costs alone, outside a path. With 0 it is free, but in a paid path it is sold only with the path.</p>
        <label v-if="!Number(form.price)" class="keep"><input v-model="form.alwaysFree" type="checkbox" /> Keep it free, even in a paid path</label>
      </div>
      <div>
        <label class="a-label" for="courseform-f4">Visibility</label>
        <select id="courseform-f4" v-model="form.status" class="a-select">
          <option v-for="status in statuses" :key="status.id" :value="status.id">{{ courseStatusLabel[status.id] }} — {{ status.hint }}</option>
        </select>
      </div>
    </div>
    <div class="a-field">
      <label class="a-label" for="courseform-f5">Free videos at the start</label>
      <input id="courseform-f5" v-model="form.freeLessons" class="a-input" style="max-width: 120px" type="number" min="0" max="1000" step="1" required />
      <p class="a-hint">Anyone can watch the first videos before paying. 0 turns this off. A paid course always keeps at least one video locked. You can also open single videos or whole units in Content.</p>
    </div>
    <div class="a-field">
      <CoverPicker v-model="form.thumbnailLink" :title="form.title" />
    </div>
    <div class="a-row" style="margin-top: 18px; justify-content: flex-end">
      <slot name="extra" />
      <button class="a-btn a-btn-primary" :disabled="busy">{{ submitLabel }}</button>
    </div>
  </form>
</template>

<style scoped>
.keep { display: flex; align-items: flex-start; gap: 8px; margin-top: 8px; line-height: 1.4; }
.keep input { margin-top: 3px; }
</style>
