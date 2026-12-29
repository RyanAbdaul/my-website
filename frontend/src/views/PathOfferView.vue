<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import PathPrice from '@/components/site/PathPrice.vue'
import { api } from '@/lib/api'
import { isAdmin, isSignedIn } from '@/lib/auth'
import { PATH_NEWS } from '@/lib/courseStatus'
import { coursePrice, formatDate, price } from '@/lib/format'
import { t } from '@/lib/i18n'
import { isPackage, isSoon, loadPath, pageOf, type Path, type PathCourse } from '@/lib/paths'
import type { MyCourse, MyPayment } from '@/lib/types'

/** What is in a path or a package, what it costs, and the way to pay for it. */
const route = useRoute()
const pathId = String(route.params.pathId)
const path = ref<Path | null>(null)
const mine = ref(new Set<string>())
const pending = ref<MyPayment>()
const failed = ref(false)

onMounted(async () => {
  try {
    const [found, courses, payments] = await Promise.all([
      loadPath(pathId),
      isSignedIn.value ? api<MyCourse[]>('/enrollments/me').catch(() => []) : [],
      isSignedIn.value ? api<MyPayment[]>('/payments/me').catch(() => []) : [],
    ])
    mine.value = new Set(courses.map((item) => item.course.id))
    pending.value = payments.find((payment) => payment.pathId === pathId && payment.status === 'PENDING')
    path.value = found
    document.title = `${found.title} · Ryan Abdaul`
  } catch {
    failed.value = true
  }
})

const has = (item: PathCourse) => mine.value.has(item.course.id)
const owned = computed(() => path.value?.courses.filter(has).length ?? 0)
const hasAll = computed(() => !!path.value?.courses.length && owned.value === path.value.courses.length)
const soon = computed(() => path.value?.courses.some(isSoon) ?? false)
/** Some courses are there already, and the others cost no more one by one. */
const cheaperAlone = computed(() => (path.value && owned.value && !hasAll.value && path.value.restPrice != null && Number(path.value.restPrice) <= path.value.price ? Number(path.value.restPrice) : null))
const news = computed(() => (path.value ? PATH_NEWS[path.value.status] : undefined))
const signIn = (mode: 'register' | 'login') => ({ path: '/auth', query: { mode, redirect: route.fullPath } })
</script>

<template>
  <section class="s-section">
    <div class="s-container">
      <RouterLink to="/paths" class="s-back"><PixelIcon name="left" />{{ t('All paths') }}</RouterLink>
      <div v-if="failed" class="s-empty"><PixelMascot /><b>{{ t('This path couldn\'t be found') }}</b></div>
      <div v-else-if="!path" class="s-skeleton" style="height: 24rem; margin-top: 1.5rem" />
      <div v-else class="layout">
        <header>
          <h1 class="s-h1" dir="auto">{{ path.title }}</h1>
          <p v-if="path.description" class="s-lead" dir="auto" style="white-space: pre-line">{{ path.description }}</p>
        </header>
        <div class="inside">
          <h2 class="s-h2">{{ t('What is in it') }}</h2>
          <ol class="s-card list">
            <li v-for="item in path.courses" :key="item.course.id">
              <PixelIcon :name="has(item) ? 'check' : isSoon(item) ? 'hourglass' : 'play'" />
              <span v-if="isSoon(item)" class="name" dir="auto">{{ item.course.title }}</span>
              <RouterLink v-else :to="`/courses/${item.course.id}`" class="name" dir="auto">{{ item.course.title }}</RouterLink>
              <span class="note" :class="{ ok: has(item) }">{{ has(item) ? t('You have it') : isSoon(item) ? t('Coming soon') : coursePrice(item.course) }}</span>
            </li>
          </ol>
          <p v-if="soon && path.price" class="s-muted">{{ t('The courses that come soon open for you by themselves the day they are ready. You don\'t pay again.') }}</p>
        </div>

        <aside class="s-card s-card-pad buy">
          <PathPrice :path="path" class="total" />
          <div v-if="news" class="s-notice" :class="path.status === 'COMPLETED' ? 's-notice-ok' : 's-notice-warn'"><b>{{ t(news.label) }}</b>{{ t(news.text) }}</div>
          <RouterLink v-if="path.owned || hasAll || isAdmin || !path.price" :to="isPackage(path) ? '/learn' : pageOf(path)" class="s-btn s-btn-primary s-btn-block">{{ isPackage(path) ? t('My learning') : t('Open the map') }}</RouterLink>
          <template v-else-if="pending">
            <div class="s-notice s-notice-warn"><b>{{ t('Payment under review') }}</b>{{ t('We received your {method} payment on {date}. You\'ll get access within 24–48 hours.', { method: pending.method === 'INSTAPAY' ? t('InstaPay') : t('Vodafone Cash'), date: formatDate(pending.createdAt) }) }}</div>
            <RouterLink :to="{ name: 'path-checkout', params: { pathId } }" class="s-btn s-btn-block">{{ t('Check the status') }}</RouterLink>
          </template>
          <p v-else-if="!path.forSale" class="s-hint">{{ t('This isn\'t for sale right now.') }}</p>
          <template v-else>
            <div v-if="cheaperAlone !== null" class="s-notice s-notice-warn"><b>{{ t('Wait, there is a cheaper way') }}</b>{{ t('You have some of these courses already. The others cost {price} one by one.', { price: price(cheaperAlone) }) }}</div>
            <p v-else-if="owned" class="s-hint">{{ t('You have some of these courses already. The price stays the same, for all of it.') }}</p>
            <template v-if="isSignedIn">
              <RouterLink :to="{ name: 'path-checkout', params: { pathId } }" class="s-btn s-btn-primary s-btn-block">{{ isPackage(path) ? t('Buy the package') : t('Buy the path') }}</RouterLink>
              <p class="s-hint">{{ t('Transfer the price with InstaPay or Vodafone Cash, upload a screenshot, and the courses open once we approve it.') }}</p>
            </template>
            <template v-else>
              <RouterLink :to="signIn('register')" class="s-btn s-btn-primary s-btn-block">{{ t('Sign up to buy') }}</RouterLink>
              <p class="s-hint" style="text-align: center">{{ t('Already have an account?') }} <RouterLink :to="signIn('login')" class="s-accent">{{ t('Log in') }}</RouterLink></p>
            </template>
          </template>
          <RouterLink v-if="!isPackage(path) && !path.owned && !hasAll && path.price && !isAdmin" :to="pageOf(path)" class="s-btn s-btn-block">{{ t('Look at the map first') }}</RouterLink>
        </aside>
      </div>
    </div>
  </section>
</template>

<style scoped>
.layout { display: grid; grid-template-columns: minmax(0, 1fr) 23rem; grid-template-rows: auto 1fr; gap: 2.25rem 3rem; align-items: start; margin-top: 1.5rem; }
.inside { grid-row: 2; }
.list { display: grid; margin: 1.25rem var(--px); padding: 0; list-style: none; }
.list li { display: flex; align-items: center; gap: .9rem; padding: .9rem 1.2rem; line-height: 1.4; }
.list li + li { border-top: 3px solid var(--color-line); }
.list svg { flex: none; color: var(--color-gold); }
.name { flex: 1; min-width: 0; color: inherit; }
a.name:hover { color: var(--color-gold); }
.note { flex: none; color: var(--color-muted-ink); font-family: var(--font-pixel); font-size: 1.2rem; line-height: 1.1; }
.note.ok { color: var(--color-ok); }
.buy { grid-area: 1 / 2 / span 2; position: sticky; top: 6.25rem; display: grid; gap: 1rem; }
.buy .total { font-size: 2.6rem; }
.buy .s-hint { margin: 0; }
/* On a phone the price comes before the list, so nobody has to look for it. */
@media (max-width: 900px) { .layout { display: flex; flex-direction: column; align-items: stretch; gap: 2rem; } .buy { order: 1; position: static; } .inside { order: 2; } }
</style>
