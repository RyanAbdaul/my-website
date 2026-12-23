<script setup lang="ts">
import { computed } from 'vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import { formatDate, price } from '@/lib/format'
import { t } from '@/lib/i18n'
import type { MyPayment } from '@/lib/types'
import Phrase from './Phrase.vue'

/** Where a sent payment is: sent, being checked, course open. */
const props = defineProps<{ payment: MyPayment; reviewTime: string }>()
const approved = computed(() => props.payment.status === 'APPROVED')
const stages = computed(() => [
  { label: t('Sent'), done: true },
  { label: t('Being checked'), done: approved.value },
  { label: t('Course open'), done: approved.value },
])
const currentStage = computed(() => (approved.value ? 2 : 1))
</script>

<template>
  <div class="s-card status">
    <div class="s-perch"><PixelMascot :key="payment.status" :pose="approved ? 'cheer' : 'read'" :scale="5" /></div>
    <div aria-live="polite">
      <h1 class="s-h2">{{ approved ? t('Approved! Your course is open') : t('Waiting for approval') }}</h1>
      <p v-if="approved" class="s-lead">{{ t('{course} is ready for you.', { course: payment.courseTitle }) }}</p>
      <p v-else class="s-lead"><Phrase text="We're checking your {method} transfer of {price}, sent on {date}. {course} opens within {time}.">
          <template #method>{{ payment.method === 'INSTAPAY' ? t('InstaPay') : t('Vodafone Cash') }}</template>
          <template #price><b>{{ price(payment.amount, payment.currency) }}</b></template>
          <template #date>{{ formatDate(payment.createdAt) }}</template>
          <template #course><bdi>{{ payment.courseTitle }}</bdi></template>
          <template #time>{{ t(reviewTime) }}</template>
        </Phrase></p>
    </div>
    <ol class="stages">
      <li v-for="(stage, index) in stages" :key="stage.label" :class="{ done: stage.done, now: index === currentStage }" :aria-current="index === currentStage ? 'step' : undefined">
        <span class="block"><PixelIcon :name="stage.done ? 'check' : index === currentStage ? 'hourglass' : 'lock'" /></span>{{ stage.label }}
      </li>
    </ol>
    <div class="row">
      <RouterLink v-if="approved && payment.courseId" :to="{ name: 'course-content', params: { courseId: payment.courseId } }" class="s-btn s-btn-primary">{{ t('Start learning') }}</RouterLink>
      <template v-else>
        <RouterLink to="/learn#payments" class="s-btn">{{ t('All my payments') }}</RouterLink>
        <RouterLink to="/courses" class="s-btn">{{ t('Browse courses') }}</RouterLink>
      </template>
    </div>
    <p v-if="!approved" class="s-hint">{{ t('This page updates by itself. You can also close it and come back later.') }}</p>
  </div>
</template>

<style scoped>
.status { position: relative; margin-top: 9rem; padding: clamp(2rem, 6vw, 3.25rem) clamp(1.25rem, 5vw, 3rem); text-align: center; }
.status .s-perch { left: 50%; transform: translateX(-50%); }
.s-lead { margin-inline: auto; }
.stages { list-style: none; margin: 2.25rem 0 0; padding: 0; display: grid; grid-template-columns: repeat(3, 1fr); font-family: var(--font-pixel); font-weight: 450; font-size: 1.35rem; line-height: 1; color: var(--color-muted-ink); }
.stages li { position: relative; display: grid; justify-items: center; gap: .9rem; }
.stages li.done, .stages li.now { color: var(--color-ink); }
.block { position: relative; z-index: 1; display: grid; place-items: center; width: 3rem; height: 3rem; background: var(--color-surface-raised); box-shadow: var(--outline), inset 0 -4px 0 #23124a; }
.now .block { --line-color: var(--color-gold); color: var(--color-gold); }
.done .block { --line-color: #000; background: var(--color-gold); box-shadow: var(--outline), inset 0 -4px 0 #c07a12; color: #000; }
.stages li + li::before { content: ''; position: absolute; top: 1.35rem; inset-inline-end: calc(50% + 2.25rem); inset-inline-start: calc(-50% + 2.25rem); height: 6px; background: repeating-linear-gradient(90deg, #6d55a3 0 6px, transparent 6px 14px); }
.stages li.done + li::before { background: repeating-linear-gradient(90deg, var(--color-gold) 0 6px, transparent 6px 14px); }
.row { display: flex; flex-wrap: wrap; justify-content: center; gap: .75rem; margin-top: 2.25rem; }
</style>
