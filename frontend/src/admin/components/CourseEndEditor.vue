<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api } from '@/lib/api'
import type { CourseEnd } from '../types'
import { run } from '../ui'
import BossPicker from './BossPicker.vue'
import ScenePicker from './ScenePicker.vue'

/** The end of a course: which boss waits there, which project beats it, and the colour of the course on the map. */
const props = defineProps<{ courseId: string }>()
const end = ref<{ boss: string | null; scene: string | null; project: { title: string; instructions: string } }>()
const hasProject = ref(false)
const busy = ref(false)

function show(found: CourseEnd | undefined) {
  if (!found) return
  hasProject.value = !!found.project
  end.value = { boss: found.boss, scene: found.scene, project: found.project ?? { title: '', instructions: '' } }
}
onMounted(async () => show(await run(() => api<CourseEnd>(`/admin/courses/${props.courseId}/boss`))))
async function save() {
  busy.value = true
  const { boss, scene, project } = end.value!
  show(await run(() => api<CourseEnd>(`/admin/courses/${props.courseId}/boss`, { method: 'PUT', body: JSON.stringify({ boss, scene, project: hasProject.value ? project : null }) }), 'Saved.'))
  busy.value = false
}
</script>

<template>
  <div v-if="!end" class="a-card a-card-pad"><div class="a-skeleton" style="height: 200px" /></div>
  <form v-else class="a-card a-card-pad a-stack" style="max-width: 760px" @submit.prevent="save">
    <div><p class="a-label">Boss at the end of this course</p><BossPicker v-model="end.boss" :course-id="courseId" /></div>
    <div><p class="a-label">Colour of this course on the map of a path</p><ScenePicker v-model="end.scene" label="Colour on the map" /></div>
    <label class="a-check"><input v-model="hasProject" type="checkbox" />This course ends with a project. Approving a student's project beats the boss.</label>
    <template v-if="hasProject">
      <div><label class="a-label" for="project-title">Project title</label><input id="project-title" v-model="end.project.title" class="a-input" maxlength="255" dir="auto" required /></div>
      <div>
        <label class="a-label" for="project-text">What to build (Markdown)</label><textarea id="project-text" v-model="end.project.instructions" class="a-textarea" rows="12" maxlength="20000" dir="auto" required />
        <p class="a-hint">Only students who have the course can read it. They send a link to their code, and one to the running project if they have it.</p>
      </div>
    </template>
    <p v-else class="a-hint" style="margin: 0">Without a project the boss stays asleep: students see its shadow on the map, but can't fight it.</p>
    <div class="a-row"><button class="a-btn a-btn-primary" :disabled="busy">Save</button><a :href="`/courses/${courseId}/boss`" target="_blank" rel="noopener" class="a-btn">View on site ↗</a></div>
  </form>
</template>
