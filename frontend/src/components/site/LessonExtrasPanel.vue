<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import { api } from '@/lib/api'
import { downloadWithAuth, fileSize } from '@/lib/download'
import { t } from '@/lib/i18n'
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
    error.value = reason instanceof Error ? reason.message : t('Download failed.')
  }
}
</script>

<template>
  <section v-if="hasAny" class="extras">
    <div class="tabs" role="tablist">
      <button role="tab" :aria-selected="tab === 'resources'" @click="tab = 'resources'"><PixelIcon name="clip" />{{ t('Resources') }} <span>{{ extras!.resources.length }}</span></button>
      <button role="tab" :aria-selected="tab === 'assignments'" @click="tab = 'assignments'"><PixelIcon name="pencil" />{{ t('Assignments') }} <span>{{ extras!.assignments.length }}</span></button>
    </div>

    <div v-if="tab === 'resources'">
      <p v-if="!extras!.resources.length" class="s-muted">{{ t('No resources for this video.') }}</p>
      <ul class="resources">
        <li v-for="item in extras!.resources" :key="item.id">
          <a v-if="item.url" :href="item.url" target="_blank" rel="noopener" class="s-card resource">
            <span class="icon"><PixelIcon name="external" /></span><span><b dir="auto">{{ item.title }}</b><small class="s-muted"><bdi dir="ltr">{{ item.url.replace(/^https?:\/\//, '').slice(0, 60) }}</bdi></small></span>
          </a>
          <button v-else class="s-card resource" @click="download(item.downloadUrl!, item.fileName!)">
            <span class="icon"><PixelIcon name="download" /></span><span><b dir="auto">{{ item.title }}</b><small class="s-muted"><bdi>{{ item.fileName }}</bdi>{{ t(', ') }}<bdi>{{ fileSize(item.fileSize) }}</bdi></small></span>
          </button>
        </li>
      </ul>
    </div>

    <div v-else class="assignments">
      <p v-if="!extras!.assignments.length" class="s-muted">{{ t('No assignments for this video.') }}</p>
      <AssignmentCard v-for="assignment in extras!.assignments" :key="assignment.id" :assignment="assignment" :can-submit="extras!.canSubmit" @submitted="(s) => onSubmitted(assignment.id, s)" />
    </div>
    <p v-if="error" class="s-error">{{ error }}</p>
  </section>
</template>

<style scoped>
.extras { margin-top: 2.25rem; }
.tabs { display: flex; gap: .25rem; border-bottom: 4px solid var(--color-line); margin-bottom: 1.5rem; }
.tabs button { display: inline-flex; align-items: center; gap: .55rem; background: none; border: 0; color: var(--color-muted-ink); padding: .7rem 1rem .8rem; font-family: var(--font-pixel); font-weight: 450; font-size: 1.4rem; line-height: 1; }
.tabs button:hover { color: var(--color-ink); }
.tabs button[aria-selected='true'] { color: var(--color-ink); background: var(--color-surface-raised); box-shadow: inset 0 4px 0 var(--color-gold); }
.tabs button > span { color: var(--color-gold); }
.resources { list-style: none; margin: 0; padding: 0; display: grid; gap: 1rem; }
.resource { display: flex; align-items: center; gap: 1rem; width: 100%; padding: .85rem 1rem 1rem; border: 0; color: inherit; text-decoration: none; text-align: start; }
.resource:hover { --line-color: var(--color-gold); }
.resource > span:last-child { display: grid; gap: .15rem; min-width: 0; }
.resource small { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.icon { display: grid; place-items: center; width: 2.4rem; height: 2.4rem; background: var(--color-tertiary); color: var(--color-gold); flex: none; }
.assignments { display: grid; gap: 1.5rem; }
@media (max-width: 480px) { .tabs button { padding-inline: .6rem; font-size: 1.25rem; } }
</style>
