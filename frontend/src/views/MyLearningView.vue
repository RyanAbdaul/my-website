<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '@/lib/api'
import { currentUser, verifyAdminAccess } from '@/lib/auth'
import { formatDate, price } from '@/lib/format'
import type { MyCourse, MyPayment } from '@/lib/types'

const router = useRouter()
const courses = ref<MyCourse[] | null>(null)
const payments = ref<MyPayment[]>([])
const code = ref('')
const codeMessage = ref('')
const codeError = ref('')
const name = ref('')
const passwords = ref({ currentPassword: '', newPassword: '' })
const accountMessage = ref('')
const accountError = ref('')

onMounted(async () => {
  const [mine, paid] = await Promise.all([
    api<MyCourse[]>('/enrollments/me').catch(() => []),
    api<MyPayment[]>('/payments/me').catch(() => []),
  ])
  courses.value = mine
  payments.value = paid
  name.value = currentUser.value?.name ?? ''
})

const percent = (item: MyCourse) => (item.course.lessonCount ? Math.round((100 * item.completedLessons) / item.course.lessonCount) : 0)
const statusText: Record<MyPayment['status'], string> = { PENDING: 'Under review', APPROVED: 'Approved', REJECTED: 'Not accepted', REFUNDED: 'Refunded' }
const statusClass: Record<MyPayment['status'], string> = { PENDING: 's-chip-warn', APPROVED: 's-chip-ok', REJECTED: 's-chip-danger', REFUNDED: 's-chip-plain' }

async function redeem() {
  codeError.value = ''
  codeMessage.value = ''
  try {
    const result = await api<{ courseId: string; courseTitle: string }>('/access-codes/redeem', { method: 'POST', body: JSON.stringify({ code: code.value.trim() }) })
    codeMessage.value = `Unlocked “${result.courseTitle}”.`
    code.value = ''
    await router.push({ name: 'course-content', params: { courseId: result.courseId } })
  } catch (reason) {
    codeError.value = reason instanceof Error ? reason.message : 'This code could not be used.'
  }
}

async function saveName() {
  accountError.value = ''
  accountMessage.value = ''
  try {
    await api('/account', { method: 'PUT', body: JSON.stringify({ name: name.value }) })
    await verifyAdminAccess()
    accountMessage.value = 'Name saved.'
  } catch (reason) {
    accountError.value = reason instanceof Error ? reason.message : 'Could not save.'
  }
}
async function changePassword() {
  accountError.value = ''
  accountMessage.value = ''
  try {
    await api('/account/password', { method: 'PUT', body: JSON.stringify(passwords.value) })
    passwords.value = { currentPassword: '', newPassword: '' }
    accountMessage.value = 'Password changed.'
  } catch (reason) {
    accountError.value = reason instanceof Error ? reason.message : 'Could not change the password.'
  }
}
</script>

<template>
  <section class="s-section" style="padding-bottom: 1rem">
    <div class="s-container">
      <p class="s-kicker">My learning</p>
      <h1 class="s-h1" style="font-size: clamp(2.2rem, 5vw, 3.6rem)">Welcome back{{ currentUser?.name ? `, ${currentUser.name.split(' ')[0]}` : '' }}.</h1>
    </div>
  </section>

  <section class="s-container">
    <div v-if="courses === null" class="list"><div v-for="n in 2" :key="n" class="s-skeleton" style="height: 120px" /></div>
    <div v-else-if="!courses.length" class="s-card s-empty">
      <b>You haven't started a course yet</b>Pick one — free courses open instantly.
      <div style="margin-top: 1rem"><RouterLink to="/courses" class="s-btn s-btn-primary">Browse courses</RouterLink></div>
    </div>
    <div v-else class="list">
      <article v-for="item in courses" :key="item.course.id" class="s-card mine">
        <div class="cover"><img v-if="item.course.thumbnailLink" :src="item.course.thumbnailLink" alt="" loading="lazy" /></div>
        <div class="info">
          <h2 class="s-h3">{{ item.course.title }}</h2>
          <div class="s-progress" style="margin-top: .8rem; max-width: 26rem"><span :style="{ width: `${percent(item)}%` }" /></div>
          <p class="s-small s-muted" style="margin: .5rem 0 0">{{ item.completedLessons }} of {{ item.course.lessonCount }} videos · {{ percent(item) }}% complete</p>
        </div>
        <RouterLink :to="{ name: 'course-content', params: { courseId: item.course.id } }" class="s-btn s-btn-primary">
          {{ item.completedLessons ? 'Continue' : 'Start' }} →
        </RouterLink>
      </article>
    </div>
  </section>

  <section class="s-container two">
    <div id="payments" class="s-card s-card-pad">
      <h2 class="s-h3">Payments</h2>
      <p v-if="!payments.length" class="s-muted s-small">No payments yet.</p>
      <ul class="payments">
        <li v-for="payment in payments" :key="payment.id">
          <div>
            <b>{{ payment.courseTitle }}</b>
            <span class="s-small s-muted">{{ price(payment.amount, payment.currency) }} · {{ payment.method === 'INSTAPAY' ? 'InstaPay' : 'Vodafone Cash' }} · {{ formatDate(payment.createdAt) }}</span>
            <span v-if="payment.status === 'PENDING'" class="s-small s-muted">We'll open the course within 24–48 hours.</span>
            <span v-if="payment.adminNote && payment.status !== 'APPROVED'" class="s-small note">“{{ payment.adminNote }}”</span>
          </div>
          <span class="s-chip" :class="statusClass[payment.status]">{{ statusText[payment.status] }}</span>
        </li>
      </ul>
    </div>

    <div class="side">
      <form class="s-card s-card-pad" @submit.prevent="redeem">
        <h2 class="s-h3">Have an access code?</h2>
        <p class="s-small s-muted">Codes unlock a course for free.</p>
        <div class="code-row">
          <label class="s-sr-only" for="redeem-code">Access code</label>
          <input id="redeem-code" v-model="code" class="s-input" placeholder="BASH-XXXX-XXXX" autocomplete="off" style="text-transform: uppercase" />
          <button class="s-btn" :disabled="!code.trim()">Unlock</button>
        </div>
        <p v-if="codeError" class="s-error" role="alert">{{ codeError }}</p>
        <p v-if="codeMessage" class="s-hint" style="color: #6ee7b7">{{ codeMessage }}</p>
      </form>

      <div id="account" class="s-card s-card-pad">
        <h2 class="s-h3">Account</h2>
        <p class="s-small s-muted">{{ currentUser?.email }}</p>
        <form @submit.prevent="saveName">
          <label class="s-field"><span class="s-label">Name</span><input v-model="name" class="s-input" required maxlength="120" autocomplete="name" /></label>
          <button class="s-btn s-btn-sm" style="margin-top: .6rem">Save name</button>
        </form>
        <form style="margin-top: 1.5rem" @submit.prevent="changePassword">
          <label class="s-field"><span class="s-label">Current password</span><input v-model="passwords.currentPassword" class="s-input" type="password" required autocomplete="current-password" /></label>
          <label class="s-field"><span class="s-label">New password</span><input v-model="passwords.newPassword" class="s-input" type="password" minlength="8" required autocomplete="new-password" /></label>
          <button class="s-btn s-btn-sm" style="margin-top: .6rem">Change password</button>
        </form>
        <p v-if="accountError" class="s-error" role="alert">{{ accountError }}</p>
        <p v-if="accountMessage" class="s-hint" style="color: #6ee7b7">{{ accountMessage }}</p>
      </div>
    </div>
  </section>
</template>

<style scoped>
.list { display: grid; gap: .9rem; }
.mine { display: grid; grid-template-columns: 9rem 1fr auto; gap: 1.25rem; align-items: center; padding: .9rem 1.2rem .9rem .9rem; }
.cover { aspect-ratio: 16 / 9; border-radius: .8rem; overflow: hidden; background: linear-gradient(135deg, var(--color-tertiary), var(--color-secondary)); }
.cover img { width: 100%; height: 100%; object-fit: cover; }
@media (max-width: 640px) { .mine { grid-template-columns: 1fr; } .cover { display: none; } }
.two { display: grid; grid-template-columns: 1.4fr 1fr; gap: 1rem; margin-top: 2.5rem; align-items: start; }
@media (max-width: 860px) { .two { grid-template-columns: 1fr; } }
.side { display: grid; gap: 1rem; }
.payments { list-style: none; margin: 1rem 0 0; padding: 0; }
.payments li { display: flex; justify-content: space-between; align-items: flex-start; gap: 1rem; padding: .9rem 0; border-top: 1px solid color-mix(in srgb, var(--color-ink) 8%, transparent); }
.payments li > div { display: grid; gap: .25rem; }
.note { color: #fecaca; }
.code-row { display: flex; gap: .5rem; margin-top: .75rem; }
</style>
