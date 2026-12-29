<script setup lang="ts">
import { computed } from 'vue'
import type { RouteLocationRaw } from 'vue-router'
import ChestOpening from '@/components/pixel/ChestOpening.vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import { formatDate, price } from '@/lib/format'
import { currentUser } from '@/lib/auth'
import { WHATSAPP } from '@/lib/contact'
import { key, t } from '@/lib/i18n'
import type { Bill, MyPayment } from '@/lib/types'
import BillDownload from './BillDownload.vue'
import Phrase from './Phrase.vue'

/** Where a sent payment is: sent, being checked, course open. With `service`, it paid for one instead, and `bill` is the whole project's. */
const props = defineProps<{ payment: MyPayment; reviewTime: string; service?: boolean; /** The picture of the course that was paid for. */ cover?: string | null; /** For a payment for a path or a package: where its courses are. */ to?: RouteLocationRaw; bill?: Bill | null }>()
const emit = defineEmits<{ billed: [] }>()
const approved = computed(() => props.payment.status === 'APPROVED')
const theBill = computed<Bill | null | undefined>(() => (props.service ? props.bill : { title: props.payment.courseTitle, lines: [], payments: [props.payment], name: currentUser.value?.name }))
const stages = computed(() => [
  { label: t('Sent'), done: true },
  { label: t('Being checked'), done: approved.value },
  { label: props.service ? t('Paid') : props.to ? t('Courses open') : t('Course open'), done: approved.value },
])
const currentStage = computed(() => (approved.value ? 2 : 1))
</script>

<template>
  <div class="s-card status" :class="{ opened: approved && !service }">
    <ChestOpening v-if="approved && !service" class="treasure" :title="payment.courseTitle" :image="cover" />
    <div v-else class="s-perch"><PixelMascot :key="payment.status" :pose="approved ? 'cheer' : 'read'" :scale="5" /></div>
    <div aria-live="polite">
      <h1 class="s-h2">{{ approved ? (service ? t('Your payment arrived. Thank you!') : to ? t('Approved! Your courses are open') : t('Approved! Your course is open')) : t('Waiting for approval') }}</h1>
      <p v-if="service" class="s-lead"><Phrase :text="approved ? key('We received your {method} transfer of {price}, sent on {date}.') : key('We\'re checking your {method} transfer of {price}, sent on {date}. It takes up to {time}.')">
          <template #method>{{ payment.method === 'INSTAPAY' ? t('InstaPay') : t('Vodafone Cash') }}</template>
          <template #price><b>{{ price(payment.amount, payment.currency) }}</b></template>
          <template #date>{{ formatDate(payment.createdAt) }}</template>
          <template #time>{{ t(reviewTime) }}</template>
        </Phrase></p>
      <p v-else-if="approved" class="s-lead">{{ t('{course} is ready for you.', { course: payment.courseTitle }) }}</p>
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
      <a v-if="service" :href="WHATSAPP.url" target="_blank" rel="noopener" class="s-btn">{{ t('Message me on WhatsApp') }}</a>
      <RouterLink v-else-if="approved && to" :to="to" class="s-btn s-btn-primary">{{ t('Start learning') }}</RouterLink>
      <RouterLink v-else-if="approved && payment.courseId" :to="{ name: 'course-content', params: { courseId: payment.courseId } }" class="s-btn s-btn-primary">{{ t('Start learning') }}</RouterLink>
      <template v-else>
        <RouterLink to="/learn#payments" class="s-btn">{{ t('All my payments') }}</RouterLink>
        <RouterLink to="/courses" class="s-btn">{{ t('Browse courses') }}</RouterLink>
      </template>
    </div>
    <template v-if="approved">
      <BillDownload v-if="theBill" class="bill" :bill="theBill" primary @done="emit('billed')" />
      <p class="s-hint">{{ bill && bill.payments.length > 1 ? t('Your bill has changed. Download the new one and keep it with you, in case there is ever a problem.') : t('Keep the bill with you, in case there is ever a problem.') }}</p>
    </template>
    <p v-else class="s-hint">{{ t('This page updates by itself. You can also close it and come back later.') }}</p>
  </div>
</template>

<style scoped>
.status { position: relative; margin-top: 9rem; padding: clamp(2rem, 6vw, 3.25rem) clamp(1.25rem, 5vw, 3rem); text-align: center; }
.status .s-perch { left: 50%; transform: translateX(-50%); }
.status.opened { margin-top: 1.75rem; padding-top: 0; }
.treasure { margin: 0 calc(-1 * clamp(1.25rem, 5vw, 3rem)) 2rem; border-bottom: 4px solid var(--color-line); }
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
.bill { margin-top: 1.5rem; }
</style>
