<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { api } from '@/lib/api'
import AModal from './AModal.vue'
import type { Curriculum, LessonInput } from '../types'
import { run } from '../ui'
import { hasYouTubeLength, useVideoLengths } from '../videoLength'

/**
 * Add one or many videos to a unit. Paste one video per line:
 *   https://youtu.be/abc
 *   Variables | https://youtu.be/def
 *   Loops | https://youtu.be/ghi | 12      ← minutes
 */
const props = defineProps<{ curriculum: Curriculum; unitId?: string }>()
const emit = defineEmits<{ close: []; saved: [Curriculum] }>()

/** The first unit of a section, or "new unit" when it has none. */
function firstUnitOf(id: string) {
  return props.curriculum.sections.find((section) => section.id === id)?.units[0]?.id ?? '__new'
}
const sectionId = ref(
  props.unitId
    ? props.curriculum.sections.find((section) => section.units.some((unit) => unit.id === props.unitId))?.id ?? ''
    : props.curriculum.sections[0]?.id ?? '__new',
)
const unitId = ref(props.unitId ?? firstUnitOf(sectionId.value))
const newSectionTitle = ref('')
const newUnitTitle = ref('')
const pasted = ref('')
const busy = ref(false)

type Row = { title: string; videoLink: string; durationMinutes: string; freePreview: boolean }
const rows = ref<Row[]>([{ title: '', videoLink: '', durationMinutes: '', freePreview: false }])

const section = computed(() => props.curriculum.sections.find((item) => item.id === sectionId.value))
const units = computed(() => section.value?.units ?? [])
const unit = computed(() => units.value.find((item) => item.id === unitId.value))
watch(sectionId, () => {
  if (!units.value.some((item) => item.id === unitId.value)) unitId.value = firstUnitOf(sectionId.value)
})

/** Turns pasted text into rows. */
function parsePasted() {
  const existing = unit.value?.lessons.length ?? 0
  const parsed: Row[] = []
  for (const raw of pasted.value.split('\n')) {
    const line = raw.trim()
    if (!line) continue
    const url = line.match(/https?:\/\/\S+/)?.[0] ?? ''
    const parts = line.replace(url, '').split('|').map((part) => part.trim()).filter(Boolean)
    const minutesPart = parts.find((part) => /^\d{1,4}$/.test(part)) ?? ''
    const title = parts.filter((part) => part !== minutesPart).join(' ').replace(/^[-–:\s]+|[-–:\s]+$/g, '')
    parsed.push({ title: title || `Lesson ${existing + parsed.length + 1}`, videoLink: url, durationMinutes: minutesPart, freePreview: false })
  }
  if (!parsed.length) return
  const keep = rows.value.filter((row) => row.title.trim() || row.videoLink.trim())
  rows.value = [...keep, ...parsed]
  pasted.value = ''
  void fillLengths()
}

/** Minutes come from YouTube; what you typed yourself stays. */
const { read } = useVideoLengths()
async function fillLengths() {
  const empty = rows.value.filter((row) => !row.durationMinutes && hasYouTubeLength(row.videoLink))
  const asked = new Map(empty.map((row) => [row, row.videoLink]))
  for (const [row, length] of await read(empty)) if (!row.durationMinutes && row.videoLink === asked.get(row)) row.durationMinutes = String(length)
}

/** Let the pasted text land in the textarea first, then split it into rows. */
function onPaste() {
  setTimeout(parsePasted, 0)
}

const validRows = computed(() => rows.value.filter((row) => row.title.trim()))
const invalidLink = (row: Row) => row.videoLink.trim() !== '' && !/^https?:\/\/\S+$/.test(row.videoLink.trim())
const canSave = computed(
  () =>
    validRows.value.length > 0 &&
    !validRows.value.some(invalidLink) &&
    (sectionId.value !== '__new' || newSectionTitle.value.trim()) &&
    (unitId.value !== '__new' || newUnitTitle.value.trim()) &&
    unitId.value !== '',
)

async function save() {
  busy.value = true
  await fillLengths()
  const result = await run(async () => {
    let curriculum = props.curriculum
    let targetSection = sectionId.value
    if (targetSection === '__new') {
      curriculum = await api<Curriculum>(`/admin/courses/${curriculum.courseId}/sections`, { method: 'POST', body: JSON.stringify({ title: newSectionTitle.value.trim() }) })
      targetSection = curriculum.sections[curriculum.sections.length - 1]!.id
    }
    let targetUnit = unitId.value
    if (targetUnit === '__new') {
      curriculum = await api<Curriculum>(`/admin/sections/${targetSection}/units`, { method: 'POST', body: JSON.stringify({ title: newUnitTitle.value.trim() }) })
      const created = curriculum.sections.find((item) => item.id === targetSection)!.units
      targetUnit = created[created.length - 1]!.id
    }
    const lessons: LessonInput[] = validRows.value.map((row) => ({
      title: row.title.trim(),
      videoLink: row.videoLink.trim() || null,
      durationMinutes: row.durationMinutes ? Number(row.durationMinutes) : null,
      freePreview: row.freePreview,
    }))
    return api<Curriculum>(`/admin/units/${targetUnit}/lessons/bulk`, { method: 'POST', body: JSON.stringify({ lessons }) })
  }, `${validRows.value.length} video${validRows.value.length === 1 ? '' : 's'} added.`)
  busy.value = false
  if (result) emit('saved', result)
}
</script>

<template>
  <AModal title="Add videos" width="min(860px, 100vw)" @close="emit('close')">
    <div class="a-grid-2">
      <div>
        <label class="a-label" for="addvideosmodal-f1">1. Section</label>
        <select id="addvideosmodal-f1" v-model="sectionId" class="a-select">
          <option v-for="item in curriculum.sections" :key="item.id" :value="item.id">{{ item.orderIndex }}. {{ item.title }}</option>
          <option value="__new">+ New section…</option>
        </select>
        <input v-if="sectionId === '__new'" v-model="newSectionTitle" class="a-input" style="margin-top: 8px" placeholder="New section title" />
      </div>
      <div>
        <label class="a-label" for="addvideosmodal-f2">2. Unit</label>
        <select id="addvideosmodal-f2" v-model="unitId" class="a-select">
          <option v-for="item in units" :key="item.id" :value="item.id">{{ item.orderIndex }}. {{ item.title }} ({{ item.lessons.length }} videos)</option>
          <option value="__new">+ New unit…</option>
        </select>
        <input v-if="unitId === '__new'" v-model="newUnitTitle" class="a-input" style="margin-top: 8px" placeholder="New unit title" />
      </div>
    </div>

    <div class="a-field" style="margin-top: 18px">
      <label class="a-label" for="addvideosmodal-f3">3. Paste links — one per line (optionally “Title | link | minutes”)</label>
      <textarea id="addvideosmodal-f3" v-model="pasted" class="a-textarea a-mono" rows="4" placeholder="Introduction | https://youtu.be/xxxx | 8&#10;https://vimeo.com/123456" @paste="onPaste" />
      <div class="a-row" style="margin-top: 8px"><button class="a-btn a-btn-sm" :disabled="!pasted.trim()" @click="parsePasted">Add these lines ↓</button><span class="a-hint">Pasting adds them automatically.</span></div>
    </div>

    <p class="a-label" style="margin-top: 18px">Videos to add ({{ validRows.length }}) — added at the end of the unit, in this order</p>
    <div class="rows">
      <div v-for="(row, index) in rows" :key="index" class="row">
        <span class="a-muted a-small num">{{ (unit?.lessons.length ?? 0) + index + 1 }}</span>
        <input v-model="row.title" class="a-input" placeholder="Title" :aria-label="`Video ${index + 1} title`" />
        <input v-model="row.videoLink" :aria-label="`Video ${index + 1} link`" class="a-input" :style="invalidLink(row) ? { borderColor: 'var(--a-danger)' } : {}" placeholder="https://video link" @change="fillLengths" />
        <input v-model="row.durationMinutes" :aria-label="`Video ${index + 1} minutes`" class="a-input min" type="number" min="0" placeholder="min" />
        <label class="a-check" title="Free: anyone can watch this video"><input v-model="row.freePreview" type="checkbox" />Free</label>
        <button class="a-btn a-btn-ghost a-icon-btn" aria-label="Remove row" @click="rows.splice(index, 1)">✕</button>
      </div>
      <button class="a-btn a-btn-sm a-btn-ghost" @click="rows.push({ title: '', videoLink: '', durationMinutes: '', freePreview: false })">+ Another row</button>
    </div>

    <template #footer>
      <button class="a-btn" @click="emit('close')">Cancel</button>
      <button class="a-btn a-btn-primary" :disabled="!canSave || busy" @click="save">Add {{ validRows.length || '' }} video{{ validRows.length === 1 ? '' : 's' }}</button>
    </template>
  </AModal>
</template>

<style scoped>
.rows { display: grid; gap: 8px; }
.row { display: grid; grid-template-columns: 24px 1.2fr 1.6fr 74px auto 30px; gap: 8px; align-items: center; }
.num { text-align: right; }
@media (max-width: 720px) { .row { grid-template-columns: 1fr 1fr; } .num { display: none; } }
</style>
