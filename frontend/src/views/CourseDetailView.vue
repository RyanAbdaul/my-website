<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import CurriculumList from '@/components/site/CurriculumList.vue'
import VideoFrame from '@/components/site/VideoFrame.vue'
import { api } from '@/lib/api'
import { currentUser, isAdmin, isSignedIn } from '@/lib/auth'
import { duration, formatDate, price } from '@/lib/format'
import type { Course, Lesson, MyPayment, Review, Section } from '@/lib/types'

const route = useRoute()
const router = useRouter()
const courseId = String(route.params.courseId)

const course = ref<Course | null>(null)
const sections = ref<Section[]>([])
const reviews = ref<Review[]>([])
const enrolled = ref(false)
const payments = ref<MyPayment[]>([])
const notFound = ref(false)
const busy = ref(false)
const actionError = ref('')
const code = ref('')
const showCode = ref(false)
const preview = ref<Lesson | null>(null)
const review = ref({ rating: 5, comment: '' })
const reviewDone = ref(false)

const free = computed(() => Number(course.value?.price) === 0)
const pending = computed(() => payments.value.find((p) => p.courseId === courseId && p.status === 'PENDING'))
const rejected = computed(() => {
  const latest = payments.value.find((p) => p.courseId === courseId)
  return latest && (latest.status === 'REJECTED' || latest.status === 'REFUNDED') ? latest : undefined
})
const sectionCount = computed(() => sections.value.length)
const rating = computed(() => (reviews.value.length ? reviews.value.reduce((sum, r) => sum + r.rating, 0) / reviews.value.length : 0))
const firstPreview = computed(() => sections.value.flatMap((s) => s.units.flatMap((u) => u.lessons)).find((l) => l.freePreview))
const alreadyReviewed = computed(() => !!currentUser.value?.name && reviews.value.some((r) => r.studentName === currentUser.value?.name))
const signInLink = computed(() => ({ path: '/auth', query: { mode: 'register', redirect: route.fullPath } }))

onMounted(async () => {
  try {
    const [details, outline, list] = await Promise.all([
      api<Course>(`/courses/${courseId}`),
      api<Section[]>(`/courses/${courseId}/curriculum`).catch(() => []),
      api<Review[]>(`/courses/${courseId}/reviews`).catch(() => []),
    ])
    course.value = details
    sections.value = outline
    reviews.value = list
    document.title = `${details.title} · BashMobarmeg Academy`
  } catch {
    notFound.value = true
    return
  }
  if (isSignedIn.value) {
    const [isEnrolled, mine] = await Promise.all([
      api<boolean>(`/enrollments/courses/${courseId}/me`).catch(() => false),
      api<MyPayment[]>('/payments/me').catch(() => []),
    ])
    enrolled.value = isEnrolled
    payments.value = mine
  }
})

async function enrollFree() {
  busy.value = true
  actionError.value = ''
  try {
    await api(`/enrollments/courses/${courseId}/me`, { method: 'POST' })
    await router.push({ name: 'course-content', params: { courseId } })
  } catch (reason) {
    actionError.value = reason instanceof Error ? reason.message : 'Could not enroll.'
  } finally {
    busy.value = false
  }
}

async function redeem() {
  if (!code.value.trim()) return
  busy.value = true
  actionError.value = ''
  try {
    await api('/access-codes/redeem', { method: 'POST', body: JSON.stringify({ code: code.value.trim() }) })
    await router.push({ name: 'course-content', params: { courseId } })
  } catch (reason) {
    actionError.value = reason instanceof Error ? reason.message : 'This code could not be used.'
  } finally {
    busy.value = false
  }
}

async function submitReview() {
  try {
    const created = await api<Review>('/reviews', { method: 'POST', body: JSON.stringify({ courseId, ...review.value }) })
    reviews.value = [created, ...reviews.value]
    reviewDone.value = true
  } catch (reason) {
    actionError.value = reason instanceof Error ? reason.message : 'Could not save your review.'
  }
}
</script>

<template>
  <div v-if="notFound" class="s-narrow s-section s-empty">
    <b>This course doesn't exist (anymore)</b>
    <RouterLink to="/courses" class="s-btn" style="margin-top: 1rem">Browse courses</RouterLink>
  </div>

  <template v-else>
    <section class="top">
      <div class="s-container layout">
        <div class="intro">
          <RouterLink to="/courses" class="s-small s-muted back">← All courses</RouterLink>
          <div v-if="!course" class="s-skeleton" style="height: 220px; margin-top: 1rem" />
          <template v-else>
            <h1 class="s-h1">{{ course.title }}</h1>
            <p class="s-lead" style="white-space: pre-line">{{ course.description }}</p>
            <div class="facts">
              <span v-if="course.lessonCount">▶ {{ course.lessonCount }} video{{ course.lessonCount === 1 ? '' : 's' }}</span>
              <span v-if="course.totalMinutes">◷ {{ duration(course.totalMinutes) }} total</span>
              <span v-if="sectionCount">☰ {{ sectionCount }} section{{ sectionCount === 1 ? '' : 's' }}</span>
              <span v-if="reviews.length">★ {{ rating.toFixed(1) }} ({{ reviews.length }})</span>
            </div>
          </template>
        </div>

        <aside v-if="course" class="s-card buy">
          <img v-if="course.thumbnailLink" :src="course.thumbnailLink" alt="" class="thumb" />
          <div class="s-card-pad">
            <p v-if="enrolled" class="amount owned">✓ You're enrolled</p>
            <p v-else class="amount" :class="{ free }">{{ price(course.price) }}</p>

            <template v-if="enrolled || isAdmin">
              <RouterLink :to="{ name: 'course-content', params: { courseId } }" class="s-btn s-btn-primary s-btn-block">{{ enrolled ? 'Continue learning →' : 'Open course (admin)' }}</RouterLink>
            </template>
            <template v-else-if="pending">
              <div class="notice warn"><b>Payment under review</b>We received your {{ pending.method === 'INSTAPAY' ? 'InstaPay' : 'Vodafone Cash' }} payment on {{ formatDate(pending.createdAt) }}. You'll get access within 24–48 hours.</div>
              <RouterLink to="/learn#payments" class="s-btn s-btn-block">See my payments</RouterLink>
            </template>
            <template v-else-if="!isSignedIn">
              <RouterLink :to="signInLink" class="s-btn s-btn-primary s-btn-block">{{ free ? 'Sign up to start free' : 'Sign up to buy' }}</RouterLink>
              <p class="s-hint" style="text-align: center">Already have an account? <RouterLink :to="{ path: '/auth', query: { mode: 'login', redirect: route.fullPath } }" class="s-accent">Log in</RouterLink></p>
            </template>
            <template v-else-if="free">
              <button class="s-btn s-btn-primary s-btn-block" :disabled="busy" @click="enrollFree">{{ busy ? 'Enrolling…' : 'Start learning — free' }}</button>
            </template>
            <template v-else>
              <div v-if="rejected" class="notice danger"><b>Your last payment wasn't accepted</b>{{ rejected.adminNote }}</div>
              <RouterLink :to="{ name: 'checkout', params: { courseId } }" class="s-btn s-btn-primary s-btn-block">Buy course</RouterLink>
              <p class="s-hint" style="text-align: center">Pay with InstaPay or Vodafone Cash</p>
            </template>

            <button v-if="firstPreview && !enrolled" class="s-btn s-btn-block" style="margin-top: .6rem" @click="preview = firstPreview">▶ Watch a free preview</button>

            <div v-if="isSignedIn && !enrolled && !free && !pending" class="code">
              <button v-if="!showCode" class="link" @click="showCode = true">Have an access code?</button>
              <form v-else class="code-form" @submit.prevent="redeem">
                <label class="s-sr-only" for="access-code">Access code</label>
                <input id="access-code" v-model="code" class="s-input" placeholder="BASH-XXXX-XXXX" autocomplete="off" />
                <button class="s-btn s-btn-sm" :disabled="busy || !code.trim()">Apply</button>
              </form>
            </div>
            <p v-if="actionError" class="s-error" role="alert">{{ actionError }}</p>
          </div>
        </aside>
      </div>
    </section>

    <section v-if="sections.length" class="s-container content">
      <h2 class="s-h2" style="font-size: 2rem">What you'll watch</h2>
      <CurriculumList :sections="sections" style="margin-top: 1.25rem" @preview="(lesson) => (preview = lesson)" />
    </section>

    <section id="reviews" class="s-container content">
      <h2 class="s-h2" style="font-size: 2rem">Reviews</h2>
      <form v-if="enrolled && !reviewDone && !alreadyReviewed" class="s-card s-card-pad review-form" @submit.prevent="submitReview">
        <p class="s-label">Rate this course</p>
        <div class="stars" role="radiogroup" aria-label="Rating">
          <button v-for="n in 5" :key="n" type="button" role="radio" :aria-checked="review.rating === n" :aria-label="`${n} stars`" :class="{ on: n <= review.rating }" @click="review.rating = n">★</button>
        </div>
        <label class="s-field" style="margin-top: .75rem"><span class="s-label">What did you think? (optional)</span><textarea v-model="review.comment" class="s-textarea" maxlength="4000" /></label>
        <button class="s-btn s-btn-sm s-btn-primary" style="margin-top: .75rem">Post review</button>
      </form>
      <p v-if="!reviews.length" class="s-muted">No reviews yet.</p>
      <div class="reviews">
        <article v-for="item in reviews" :key="item.id" class="s-card s-card-pad">
          <div class="stars small" :aria-label="`${item.rating} out of 5`"><span v-for="n in 5" :key="n" :class="{ on: n <= item.rating }">★</span></div>
          <p v-if="item.comment" style="margin: .6rem 0 0; line-height: 1.6">{{ item.comment }}</p>
          <p class="s-small s-muted" style="margin: .75rem 0 0">{{ item.studentName }} · {{ formatDate(item.createTime) }}</p>
        </article>
      </div>
    </section>

    <div v-if="preview" class="modal" role="dialog" aria-modal="true" :aria-label="preview.title" @click.self="preview = null">
      <div class="modal-box">
        <div class="modal-head"><b>{{ preview.title }}</b><button class="s-btn s-btn-sm" @click="preview = null">Close</button></div>
        <VideoFrame :link="preview.videoLink" :title="preview.title" />
      </div>
    </div>
  </template>
</template>

<style scoped>
.top { border-bottom: 1px solid color-mix(in srgb, var(--color-ink) 8%, transparent); background: radial-gradient(circle at 15% 0%, color-mix(in srgb, var(--color-primary) 20%, transparent), transparent 40rem); }
.layout { display: grid; grid-template-columns: minmax(0, 1fr) 22rem; gap: 3rem; padding-block: 2.5rem 3.5rem; align-items: start; }
@media (max-width: 900px) { .layout { grid-template-columns: 1fr; } }
.back { text-decoration: none; }
.facts { display: flex; flex-wrap: wrap; gap: .6rem 1.4rem; margin-top: 1.5rem; color: var(--color-muted-ink); font-size: .95rem; }
.buy { position: sticky; top: 5.5rem; overflow: hidden; }
.thumb { width: 100%; aspect-ratio: 16 / 9; object-fit: cover; display: block; }
.amount { margin: 0 0 1rem; font-size: 2rem; font-weight: 800; letter-spacing: -.02em; }
.amount.free, .amount.owned { color: #6ee7b7; }
.amount.owned { font-size: 1.4rem; }
.notice { display: grid; gap: .3rem; padding: .85rem 1rem; margin-bottom: .8rem; border-radius: .9rem; font-size: .9rem; line-height: 1.5; }
.notice.warn { background: color-mix(in srgb, #fbbf24 10%, transparent); color: #fde68a; }
.notice.danger { background: color-mix(in srgb, #f87171 10%, transparent); color: #fecaca; }
.code { margin-top: 1rem; padding-top: 1rem; border-top: 1px solid color-mix(in srgb, var(--color-ink) 9%, transparent); }
.link { background: none; border: 0; padding: 0; color: var(--color-accent); cursor: pointer; font-size: .9rem; }
.code-form { display: flex; gap: .5rem; }
.code-form .s-input { padding: .6rem .8rem; text-transform: uppercase; }
.content { margin-top: 3.5rem; }
.content > * { max-width: 52rem; }
.review-form { margin: 1.25rem 0; }
.reviews { display: grid; gap: .9rem; margin-top: 1.25rem; }
.stars { display: flex; gap: .2rem; }
.stars button, .stars span { background: none; border: 0; padding: 0; font-size: 1.6rem; line-height: 1; color: color-mix(in srgb, var(--color-ink) 22%, transparent); cursor: pointer; }
.stars.small span { font-size: 1rem; cursor: default; }
.stars .on { color: #fbbf24; }
.modal { position: fixed; inset: 0; z-index: 70; display: grid; place-items: center; padding: 1rem; background: rgb(0 0 0 / 75%); }
.modal-box { width: min(60rem, 100%); }
.modal-head { display: flex; justify-content: space-between; align-items: center; gap: 1rem; margin-bottom: .75rem; }
</style>
