<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { api } from '@/lib/api'
import { downloadWithAuth, fileSize } from '@/lib/download'
import type { LessonExtras, Submission } from '@/lib/types'
import AssignmentCard from './AssignmentCard.vue'

const props = defineProps<{ lessonId: string; initialTab?: 'resources' | 'assignments' }>()
const extras = ref<LessonExtras | null>(null)
const tab = ref<'resources' | 'assignments'>(props.initialTab ?? 'resources')
const error = ref('')

async function load() {
  extras.value = null
  error.value = ''
  try {
    extras.value = await api<LessonExtras>(`/lessons/${props.lessonId}/extras`)
    if (!props.initialTab) tab.value = extras.value.assignments.length && !extras.value.resources.length ? 'assignments' : 'resources'
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : ''
  }
}
watch(() => props.lessonId, load, { immediate: true })

const hasAny = computed(() => !!extras.value && (extras.value.resources.length > 0 || extras.value.assignments.length > 0))

function onSubmitted(assignmentId: string, submission: Submission) {
  const assignment = extras.value?.assignments.find((a) => a.id === assignmentId)
  if (assignment) assignment.submissions = [submission, ...assignment.submissions]
}
async function download(url: string, name: string) {
  try {
    await downloadWithAuth(url, name)
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : 'Download failed.'
  }
}
</script>

<template>
  <section v-if="hasAny" class="extras">
    <div class="tabs" role="tablist">
      <button role="tab" :aria-selected="tab === 'resources'" @click="tab = 'resources'">📎 Resources <span>{{ extras!.resources.length }}</span></button>
      <button role="tab" :aria-selected="tab === 'assignments'" @click="tab = 'assignments'">📝 Assignments <span>{{ extras!.assignments.length }}</span></button>
    </div>

    <div v-if="tab === 'resources'">
      <p v-if="!extras!.resources.length" class="s-muted">No resources for this video.</p>
      <ul class="resources">
        <li v-for="item in extras!.resources" :key="item.id">
          <a v-if="item.url" :href="item.url" target="_blank" rel="noopener" class="s-card resource">
            <span class="icon" aria-hidden="true">↗</span><span><b>{{ item.title }}</b><small class="s-muted">{{ item.url.replace(/^https?:\/\//, '').slice(0, 60) }}</small></span>
          </a>
          <button v-else class="s-card resource" @click="download(item.downloadUrl!, item.fileName!)">
            <span class="icon" aria-hidden="true">⤓</span><span><b>{{ item.title }}</b><small class="s-muted">{{ item.fileName }} · {{ fileSize(item.fileSize) }}</small></span>
          </button>
        </li>
      </ul>
    </div>

    <div v-else class="assignments">
      <p v-if="!extras!.assignments.length" class="s-muted">No assignments for this video.</p>
      <AssignmentCard v-for="assignment in extras!.assignments" :key="assignment.id" :assignment="assignment" :can-submit="extras!.canSubmit" @submitted="(s) => onSubmitted(assignment.id, s)" />
    </div>
    <p v-if="error" class="s-error">{{ error }}</p>
  </section>
</template>

<style scoped>
.extras { margin-top: 2rem; }
.tabs { display: flex; gap: .4rem; border-bottom: 1px solid color-mix(in srgb, var(--color-ink) 10%, transparent); margin-bottom: 1.25rem; }
.tabs button { background: none; border: 0; border-bottom: 2px solid transparent; color: var(--color-muted-ink); padding: .7rem .9rem; font-weight: 650; cursor: pointer; margin-bottom: -1px; }
.tabs button[aria-selected='true'] { color: var(--color-ink); border-bottom-color: var(--color-primary); }
.tabs span { margin-left: .3rem; padding: 0 .45rem; border-radius: 999px; background: color-mix(in srgb, var(--color-ink) 10%, transparent); font-size: .8rem; }
.resources { list-style: none; margin: 0; padding: 0; display: grid; gap: .6rem; }
.resource { display: flex; align-items: center; gap: .9rem; width: 100%; padding: .85rem 1rem; color: inherit; text-decoration: none; text-align: left; cursor: pointer; font: inherit; }
.resource:hover { border-color: var(--color-accent); }
.resource > span:last-child { display: grid; gap: .15rem; min-width: 0; }
.resource small { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.icon { display: grid; place-items: center; width: 2.2rem; height: 2.2rem; border-radius: .7rem; background: color-mix(in srgb, var(--color-primary) 18%, transparent); color: var(--color-accent); flex: none; }
.assignments { display: grid; gap: 1.25rem; }
</style>
