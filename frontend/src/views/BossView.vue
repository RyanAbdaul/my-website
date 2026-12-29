<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import DOMPurify from 'dompurify'
import { marked } from 'marked'
import BossFilm from '@/components/pixel/BossFilm.vue'
import BossLair from '@/components/pixel/BossLair.vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import { isSignedIn } from '@/lib/auth'
import { bossOf } from '@/lib/bosses'
import type { Standing } from '@/lib/bossLair'
import { formatDate } from '@/lib/format'
import { t } from '@/lib/i18n'
import { isBeaten, loadProject, rememberDefeat, sawDefeat, sceneOf, sendProject, type CourseProject } from '@/lib/paths'

/** The boss at the end of a course: the fight as it stands, the project that beats it, and the form to send it. */
const route = useRoute()
const courseId = String(route.params.courseId)
const project = ref<CourseProject | null>()
const failed = ref(false)
const film = ref(false)
const form = ref({ repoUrl: '', liveUrl: '', note: '' })
const busy = ref(false)
const error = ref('')

const boss = computed(() => bossOf(project.value?.boss, courseId))
const scene = computed(() => (project.value?.scene ? sceneOf(project.value.scene) : boss.value.scene))
const latest = computed(() => project.value?.submissions[0])
const beaten = computed(() => !!project.value && isBeaten(project.value))
const standing = computed<Standing>(() => (beaten.value ? 'beaten' : latest.value?.status === 'PENDING' ? 'sent' : latest.value ? 'hurt' : 'open'))
const health = computed(() => (beaten.value ? 0 : 100))
const task = computed(() => DOMPurify.sanitize(marked.parse(project.value?.instructions ?? '', { async: false }) as string))
const words = computed(() => ({
  open: t('It is waiting for you. Send your project to strike it.'),
  sent: t('Your sword is full of light. It strikes when your project is approved.'),
  hurt: t('It hit back! Read the feedback, fix your project, and send it again.'),
  beaten: t('It is gone, and its medal is yours.'),
})[standing.value])
const signIn = computed(() => ({ path: '/auth', query: { mode: 'login', redirect: route.fullPath } }))

onMounted(async () => {
  try {
    project.value = await loadProject(courseId)
  } catch {
    failed.value = true
    return
  }
  if (project.value) document.title = `${t(boss.value.name)} · Ryan Abdaul`
  if (beaten.value && !sawDefeat(courseId)) watchFilm()
})
function watchFilm() {
  film.value = true
  rememberDefeat(courseId)
}
async function send() {
  busy.value = true
  error.value = ''
  try {
    const { repoUrl, liveUrl, note } = form.value
    const sent = await sendProject(project.value!.id, { repoUrl: repoUrl.trim(), liveUrl: liveUrl.trim() || null, note: note.trim() || null })
    project.value!.submissions.unshift(sent)
    form.value = { repoUrl: '', liveUrl: '', note: '' }
    window.scrollTo({ top: 0, behavior: 'smooth' })
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : t('Your project could not be sent.')
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <div v-if="failed || project === null" class="s-narrow s-section s-empty">
    <PixelMascot />
    <b>{{ failed ? t('This page couldn\'t be loaded') : t('No boss lives here yet') }}</b>
    <p v-if="failed">{{ t('Check your connection and refresh the page.') }}</p>
    <RouterLink :to="`/courses/${courseId}`" class="s-btn" style="margin-top: 1rem">{{ t('Back to the course') }}</RouterLink>
  </div>
  <div v-else-if="!project" class="s-skeleton stage" />
  <template v-else>
    <section class="stage">
      <BossLair class="scene" :boss="boss" :scene="scene" :standing="standing" />
      <div class="head">
        <h1>{{ t(boss.name) }}</h1>
        <div class="health" role="meter" :aria-label="t('Health of the {monster}', { monster: t(boss.name) })" :aria-valuenow="health" aria-valuemin="0" aria-valuemax="100"><i :style="{ width: `${health}%` }" /></div>
      </div>
    </section>
    <p class="words" role="status">{{ words }}</p>

    <div class="s-container body">
      <RouterLink :to="`/courses/${courseId}`" class="s-back"><PixelIcon name="left" /><bdi>{{ project.courseTitle }}</bdi></RouterLink>

      <div v-if="beaten" class="s-card s-card-pad won">
        <div><h2 class="s-h2">{{ t('You beat this boss!') }}</h2><p class="s-muted">{{ t('It is in your collection now.') }}</p></div>
        <div class="row">
          <button type="button" class="s-btn s-btn-primary" @click="watchFilm"><PixelIcon name="play" />{{ t('Watch it fall') }}</button>
          <RouterLink to="/bosses" class="s-btn">{{ t('My bosses') }}</RouterLink>
        </div>
      </div>

      <div class="columns" :class="{ one: beaten || !project.canSubmit }">
        <section>
          <h2 class="s-h2" dir="auto">{{ project.title }}</h2>
          <!-- eslint-disable-next-line vue/no-v-html -- sanitized -->
          <div v-if="project.instructions" class="s-prose task" dir="auto" v-html="task" />
          <div v-else class="s-card s-card-pad locked">
            <p>{{ t('The task opens for those who have the course.') }}</p>
            <div class="row">
              <RouterLink :to="`/courses/${courseId}`" class="s-btn s-btn-primary">{{ t('See the course') }}</RouterLink>
              <RouterLink v-if="!isSignedIn" :to="signIn" class="s-btn">{{ t('Log in') }}</RouterLink>
            </div>
          </div>
        </section>

        <form v-if="project.canSubmit && !beaten" class="s-card s-card-pad send" @submit.prevent="send">
          <h2 class="s-h2">{{ t('Strike the boss') }}</h2>
          <p v-if="standing === 'sent'" class="s-notice s-notice-warn"><b>{{ t('Your project is being reviewed') }}</b>{{ t('You get an answer within 3 days.') }}</p>
          <template v-else>
            <label class="s-field"><span class="s-label">{{ t('Link to your code') }}</span><input v-model="form.repoUrl" class="s-input" type="url" dir="ltr" maxlength="1000" :placeholder="'https://github.com/…'" pattern="https?://\S+" required /></label>
            <label class="s-field"><span class="s-label">{{ t('Link to the running project (optional)') }}</span><input v-model="form.liveUrl" class="s-input" type="url" dir="ltr" maxlength="1000" :placeholder="'https://…'" pattern="https?://\S+" /></label>
            <label class="s-field"><span class="s-label">{{ t('Anything I should know? (optional)') }}</span><textarea v-model="form.note" class="s-textarea" dir="auto" maxlength="2000" rows="3" /></label>
            <p v-if="error" class="s-error" role="alert">{{ error }}</p>
            <button class="s-btn s-btn-primary s-btn-block" :disabled="busy || !form.repoUrl.trim()">{{ busy ? t('Sending…') : latest ? t('Send it again') : t('Send my project') }}</button>
          </template>
        </form>
      </div>

      <section v-if="project.submissions.length" class="tries">
        <h2 class="s-h2">{{ t('Your attempts') }}</h2>
        <article v-for="(answer, n) in project.submissions" :key="answer.id" class="s-card s-card-pad">
          <p class="top">
            <b>{{ t('Attempt {number}', { number: project.submissions.length - n }) }}</b>
            <span class="s-chip" :class="{ APPROVED: 's-chip-ok', NEEDS_WORK: 's-chip-danger', PENDING: 's-chip-warn' }[answer.status]">{{ answer.status === 'APPROVED' ? t('Approved') : answer.status === 'NEEDS_WORK' ? t('Needs work') : t('Waiting for review') }}</span>
            <span class="s-small s-muted">{{ formatDate(answer.submittedAt) }}</span>
          </p>
          <p class="links"><a :href="answer.repoUrl" target="_blank" rel="noopener noreferrer" class="s-accent" dir="ltr">{{ answer.repoUrl }}</a><a v-if="answer.liveUrl" :href="answer.liveUrl" target="_blank" rel="noopener noreferrer" class="s-accent" dir="ltr">{{ answer.liveUrl }}</a></p>
          <p v-if="answer.feedback" class="feedback" dir="auto">{{ answer.feedback }}</p>
        </article>
      </section>
    </div>
  </template>

  <BossFilm v-if="film && project" :boss="boss" :scene="scene" :title="project.courseTitle" @close="film = false">
    <RouterLink to="/bosses" class="s-btn s-btn-primary">{{ t('My bosses') }}</RouterLink>
  </BossFilm>
</template>

<style scoped>
.stage { position: relative; height: clamp(20rem, 56vh, 36rem); border-bottom: 4px solid var(--color-line); }
.scene { height: 100%; }
.head { position: absolute; top: clamp(.8rem, 3vh, 1.75rem); inset-inline: 0; display: grid; justify-items: center; gap: .7rem; padding: 0 1.25rem; text-align: center; }
h1 { margin: 0; color: #fff; font-family: var(--font-pixel); font-weight: 600; font-size: clamp(1.9rem, 5vw, 3.6rem); line-height: 1; text-shadow: 0 3px 0 #000, 3px 0 0 #000, -3px 0 0 #000, 0 -3px 0 #000; }
.health { --px: 3px; width: min(34rem, 82%); height: 16px; background: #2b1163; box-shadow: var(--outline); }
.health i { display: block; height: 100%; background: linear-gradient(#ff9c9c 0 4px, #e5484d 4px 12px, #8c1f2b 12px); transition: width .8s steps(8); }
.words { margin: 0; padding: .75rem 1.25rem .85rem; background: var(--color-tertiary); border-bottom: 4px solid var(--color-line); text-align: center; text-wrap: balance; line-height: 1.5; }
.body { padding-block: 2rem 4rem; }
.won { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 1rem 2rem; margin-top: 1.5rem; }
.won p { margin: .35rem 0 0; }
.row { display: flex; flex-wrap: wrap; gap: .75rem; }
.columns { display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 25rem); gap: 3rem; align-items: start; margin-top: 2rem; }
.columns.one { grid-template-columns: minmax(0, 46rem); }
.task { margin-top: 1.1rem; }
.locked { margin-top: 1.1rem; }
.locked p { margin: 0 0 1rem; }
.send { display: grid; gap: 1rem; }
.send p { margin: 0; }
.tries { display: grid; gap: 1.25rem; max-width: 46rem; margin-top: 3rem; }
.top { display: flex; flex-wrap: wrap; align-items: center; gap: .5rem .9rem; margin: 0; }
.top b { font-family: var(--font-pixel); font-weight: 500; font-size: 1.35rem; line-height: 1.1; }
.links { display: grid; justify-items: start; gap: .35rem; margin: .8rem 0 0; overflow-wrap: anywhere; }
.feedback { margin: .9rem 0 0; padding-top: .9rem; border-top: 3px solid var(--color-line); line-height: 1.65; white-space: pre-line; }
@media (max-width: 900px) { .columns { grid-template-columns: minmax(0, 1fr); gap: 2rem; } .stage { height: clamp(20rem, 48vh, 26rem); } }
</style>
