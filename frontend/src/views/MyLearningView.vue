<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import CourseCover from '@/components/pixel/CourseCover.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import ProgressTrail from '@/components/pixel/ProgressTrail.vue'
import BillDownload from '@/components/site/BillDownload.vue'
import CertificateButton from '@/components/site/CertificateButton.vue'
import ProjectList from '@/components/site/ProjectList.vue'
import WeekFire from '@/components/site/WeekFire.vue'
import { api } from '@/lib/api'
import { currentUser, renewAuthToken, verifyAdminAccess } from '@/lib/auth'
import { formatDate, price } from '@/lib/format'
import { key, t } from '@/lib/i18n'
import { STATUS_CLASS, STATUS_TEXT } from '@/lib/assignments'
import type { MyAssignment, MyCourse, MyPayment, MyProject, SubmissionStatus } from '@/lib/types'

const router = useRouter()
const courses = ref<MyCourse[] | null>(null)
const payments = ref<MyPayment[]>([])
const assignments = ref<MyAssignment[]>([])
const projects = ref<MyProject[]>([])
const assignmentFilter = ref<'ALL' | SubmissionStatus>('ALL')
const visibleAssignments = computed(() =>
  assignments.value.filter((a) => assignmentFilter.value === 'ALL' || a.latest.status === assignmentFilter.value),
)
const assignmentCount = (status: SubmissionStatus) => assignments.value.filter((a) => a.latest.status === status).length
const code = ref('')
const codeMessage = ref('')
const codeError = ref('')
const name = ref('')
const passwords = ref({ currentPassword: '', newPassword: '' })
const accountMessage = ref('')
const accountError = ref('')

onMounted(async () => {
  const [mine, paid, work, services] = await Promise.all([
    api<MyCourse[]>('/enrollments/me').catch(() => []),
    api<MyPayment[]>('/payments/me').catch(() => []),
    api<MyAssignment[]>('/assignments/me').catch(() => []),
    api<MyProject[]>('/services/mine').catch(() => []),
  ])
  projects.value = services
  assignments.value = work
  courses.value = mine
  payments.value = paid
  name.value = currentUser.value?.name ?? ''
})

const percent = (item: MyCourse) => (item.course.lessonCount ? Math.round((100 * item.completedLessons) / item.course.lessonCount) : 0)
const statusText: Record<MyPayment['status'], string> = { PENDING: key('Under review'), APPROVED: key('Approved'), REJECTED: key('Not accepted'), REFUNDED: key('Refunded') }
const statusClass: Record<MyPayment['status'], string> = { PENDING: 's-chip-warn', APPROVED: 's-chip-ok', REJECTED: 's-chip-danger', REFUNDED: 's-chip-plain' }

async function redeem() {
  codeError.value = ''
  codeMessage.value = ''
  try {
    const result = await api<{ courseId: string; courseTitle: string }>('/access-codes/redeem', { method: 'POST', body: JSON.stringify({ code: code.value.trim() }) })
    codeMessage.value = t('Unlocked “{course}”.', { course: result.courseTitle })
    code.value = ''
    await router.push({ name: 'course-content', params: { courseId: result.courseId } })
  } catch (reason) {
    codeError.value = reason instanceof Error ? reason.message : t('This code could not be used.')
  }
}

async function saveName() {
  accountError.value = ''
  accountMessage.value = ''
  try {
    await api('/account', { method: 'PUT', body: JSON.stringify({ name: name.value }) })
    await verifyAdminAccess()
    accountMessage.value = t('Name saved.')
  } catch (reason) {
    accountError.value = reason instanceof Error ? reason.message : t('Could not save.')
  }
}
async function changePassword() {
  accountError.value = ''
  accountMessage.value = ''
  try {
    const session = await api<{ token: string } | undefined>('/account/password', { method: 'PUT', body: JSON.stringify(passwords.value) })
    if (session) renewAuthToken(session.token) // Right after a release the server can still be the older one, which gives none.
    passwords.value = { currentPassword: '', newPassword: '' }
    accountMessage.value = t('Password changed. Your other devices are signed out.')
  } catch (reason) {
    accountError.value = reason instanceof Error ? reason.message : t('Could not change the password.')
  }
}
</script>

<template>
  <section class="s-section" style="padding-bottom: 2.25rem">
    <div class="s-container">
      <h1 class="s-h1">{{ currentUser?.name ? t('Welcome back, {name}', { name: currentUser.name.split(' ')[0]! }) : t('Welcome back') }}</h1>
    </div>
  </section>

  <section v-if="courses?.length" class="s-container" style="margin-bottom: 2.5rem"><WeekFire /></section>

  <section v-if="projects.length" id="projects" class="s-container" style="margin-bottom: 2.5rem">
    <div class="s-card s-card-pad">
      <h2 class="s-h3">{{ t('My projects') }}</h2>
      <ProjectList :projects="projects" />
    </div>
  </section>

  <section class="s-container">
    <div v-if="courses === null" class="list"><div v-for="n in 2" :key="n" class="s-skeleton" style="height: 120px" /></div>
    <div v-else-if="!courses.length" class="s-card s-empty">
      <PixelMascot />
      <b>{{ t('You haven\'t started a course yet') }}</b>{{ t('Pick one to begin. Free courses open instantly.') }}
      <div style="margin-top: 1rem"><RouterLink to="/courses" class="s-btn s-btn-primary">{{ t('Browse courses') }}</RouterLink></div>
    </div>
    <div v-else class="list">
      <article v-for="item in courses" :key="item.course.id" class="s-card mine">
        <CourseCover class="cover" :title="item.course.title" :image="item.course.thumbnailLink" />
        <div class="info">
          <h2 class="s-h3" dir="auto">{{ item.course.title }}</h2>
          <ProgressTrail class="trail" :percent="percent(item)" :label="t('{percent}% complete', { percent: percent(item) })" />
          <p class="s-small s-muted" style="margin: .5rem 0 0">{{ t('{done} of {total} videos done', { done: item.completedLessons, total: item.course.lessonCount }) }}</p>
        </div>
        <div class="go">
          <CertificateButton v-if="percent(item) >= 100" :course-id="item.course.id" primary />
          <RouterLink :to="{ name: 'course-content', params: { courseId: item.course.id } }" class="s-btn" :class="{ 's-btn-primary': percent(item) < 100 }">
            {{ item.completedLessons ? t('Continue') : t('Start') }}
          </RouterLink>
        </div>
      </article>
    </div>
  </section>

  <section v-if="assignments.length" id="assignments" class="s-container" style="margin-top: 2.5rem">
    <div class="s-card s-card-pad">
      <div class="s-head-row" style="align-items: center">
        <h2 class="s-h3">{{ t('Assignments') }}</h2>
        <div class="filters" role="group" :aria-label="t('Filter assignments')">
          <button class="s-chip s-chip-plain" :aria-pressed="assignmentFilter === 'ALL'" @click="assignmentFilter = 'ALL'">{{ t('All') }} {{ assignments.length }}</button>
          <button class="s-chip s-chip-plain" :aria-pressed="assignmentFilter === 'PENDING'" @click="assignmentFilter = 'PENDING'">{{ t('Waiting') }} {{ assignmentCount('PENDING') }}</button>
          <button class="s-chip s-chip-plain" :aria-pressed="assignmentFilter === 'NEEDS_WORK'" @click="assignmentFilter = 'NEEDS_WORK'">{{ t('Needs work') }} {{ assignmentCount('NEEDS_WORK') }}</button>
          <button class="s-chip s-chip-plain" :aria-pressed="assignmentFilter === 'APPROVED'" @click="assignmentFilter = 'APPROVED'">{{ t('Approved') }} {{ assignmentCount('APPROVED') }}</button>
        </div>
      </div>
      <ul class="payments">
        <li v-for="item in visibleAssignments" :key="item.assignmentId">
          <div>
            <RouterLink :to="{ name: 'assignment', params: { lessonId: item.lessonId, assignmentId: item.assignmentId } }" class="assignment-link"><b>{{ item.assignmentTitle }}</b></RouterLink>
            <span class="s-small s-muted"><bdi>{{ item.courseTitle }} / {{ item.lessonTitle }}</bdi>{{ t(', attempt {number}', { number: item.attempts }) }}</span>
            <span v-if="item.latest.status === 'PENDING'" class="s-small s-muted">{{ t('Feedback by {date}', { date: formatDate(item.latest.feedbackDueBy) }) }}</span>
            <span v-else-if="item.latest.feedback" class="s-small feedback-line">“{{ item.latest.feedback.slice(0, 160) }}{{ item.latest.feedback.length > 160 ? '…' : '' }}”</span>
          </div>
          <span class="s-chip" :class="STATUS_CLASS[item.latest.status]">{{ t(STATUS_TEXT[item.latest.status]) }}</span>
        </li>
      </ul>
    </div>
  </section>

  <section class="s-container two">
    <div id="payments" class="s-card s-card-pad">
      <h2 class="s-h3">{{ t('Payments') }}</h2>
      <p v-if="!payments.length" class="s-muted s-small">{{ t('No payments yet.') }}</p>
      <ul class="payments">
        <li v-for="payment in payments" :key="payment.id">
          <div>
            <b dir="auto">{{ payment.courseTitle }}</b>
            <span class="s-small s-muted">{{ t('{price} with {method}, {date}', { price: price(payment.amount, payment.currency), method: payment.method === 'INSTAPAY' ? t('InstaPay') : t('Vodafone Cash'), date: formatDate(payment.createdAt) }) }}</span>
            <span v-if="payment.status === 'PENDING'" class="s-small s-muted">{{ t('We\'ll open the course within 24–48 hours.') }} <RouterLink v-if="payment.courseId" :to="{ name: 'checkout', params: { courseId: payment.courseId } }" class="s-accent">{{ t('Check the status') }}</RouterLink><RouterLink v-else-if="payment.pathId" :to="{ name: 'path-checkout', params: { pathId: payment.pathId } }" class="s-accent">{{ t('Check the status') }}</RouterLink></span>
            <span v-if="payment.adminNote && payment.status !== 'APPROVED'" class="s-small note">“<bdi>{{ payment.adminNote }}</bdi>”</span>
            <BillDownload v-if="payment.status === 'APPROVED'" class="bill" :bill="{ title: payment.courseTitle, lines: [], payments: [payment], name: currentUser?.name }" />
          </div>
          <span class="s-chip" :class="statusClass[payment.status]">{{ t(statusText[payment.status]) }}</span>
        </li>
      </ul>
      <p v-if="payments.some((payment) => payment.status === 'APPROVED')" class="s-hint">{{ t('Keep the bill with you, in case there is ever a problem.') }}</p>
    </div>

    <div class="side">
      <form class="s-card s-card-pad" @submit.prevent="redeem">
        <h2 class="s-h3">{{ t('Have an access code?') }}</h2>
        <p class="s-small s-muted">{{ t('Codes unlock a course for free.') }}</p>
        <div class="code-row">
          <label class="s-sr-only" for="redeem-code">{{ t('Access code') }}</label>
          <input id="redeem-code" v-model="code" class="s-input" placeholder="BASH-XXXX-XXXX" autocomplete="off" style="text-transform: uppercase" />
          <button class="s-btn" :disabled="!code.trim()">{{ t('Unlock') }}</button>
        </div>
        <p v-if="codeError" class="s-error" role="alert">{{ codeError }}</p>
        <p v-if="codeMessage" class="s-success" role="status">{{ codeMessage }}</p>
      </form>

      <div id="account" class="s-card s-card-pad">
        <h2 class="s-h3">{{ t('Account') }}</h2>
        <p class="s-small s-muted">{{ currentUser?.email }}</p>
        <form @submit.prevent="saveName">
          <label class="s-field"><span class="s-label">{{ t('Name') }}</span><input v-model="name" class="s-input" required maxlength="120" autocomplete="name" /></label>
          <button class="s-btn s-btn-sm" style="margin-top: .6rem">{{ t('Save name') }}</button>
        </form>
        <form style="margin-top: 1.5rem" @submit.prevent="changePassword">
          <label class="s-field"><span class="s-label">{{ t('Current password') }}</span><input v-model="passwords.currentPassword" class="s-input" type="password" required autocomplete="current-password" /></label>
          <label class="s-field"><span class="s-label">{{ t('New password') }}</span><input v-model="passwords.newPassword" class="s-input" type="password" minlength="8" required autocomplete="new-password" /></label>
          <button class="s-btn s-btn-sm" style="margin-top: .6rem">{{ t('Change password') }}</button>
        </form>
        <p v-if="accountError" class="s-error" role="alert">{{ accountError }}</p>
        <p v-if="accountMessage" class="s-success" role="status">{{ accountMessage }}</p>
      </div>
    </div>
  </section>
</template>

<style scoped>
.list { display: grid; gap: 1.75rem; }
.mine { display: grid; grid-template-columns: 13rem 1fr auto; gap: 1.75rem; align-items: center; padding-inline-end: 1.5rem; }
.cover { align-self: stretch; aspect-ratio: auto; min-height: 9rem; border-inline-end: 4px solid var(--color-line); }
.info { padding-block: 1.25rem 1.4rem; min-width: 0; }
.go { display: grid; gap: .35rem; }
.trail { max-width: 30rem; margin-top: .5rem; }
@media (max-width: 760px) { .mine { grid-template-columns: 1fr; gap: 0; padding: 0 1.25rem 1.4rem; } .cover { display: none; } }
.two { display: grid; grid-template-columns: 1.4fr 1fr; gap: 1.75rem; margin-top: 3rem; align-items: start; }
@media (max-width: 860px) { .two { grid-template-columns: 1fr; } }
.side { display: grid; gap: 1.75rem; }
.payments { list-style: none; margin: 1.1rem 0 0; padding: 0; }
.payments li { display: flex; justify-content: space-between; align-items: flex-start; gap: 1rem; padding: 1rem 0; border-top: 3px solid var(--color-line); }
.payments li > div { display: grid; gap: .25rem; min-width: 0; }
.note { color: var(--color-danger); }
.bill { margin-top: .5rem; }
.filters { display: flex; flex-wrap: wrap; gap: .3rem; }
.assignment-link { color: inherit; text-decoration: none; }
.assignment-link:hover { color: var(--color-gold); }
.feedback-line { color: #e6def5; }
.code-row { display: flex; align-items: center; gap: .5rem; margin-top: .75rem; }
.code-row .s-input { min-width: 0; }
</style>
