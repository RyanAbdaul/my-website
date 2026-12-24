<script setup lang="ts">
import { computed, ref } from 'vue'
import { api } from '@/lib/api'
import { price } from '@/lib/format'
import { t } from '@/lib/i18n'
import { total } from '@/lib/services'
import type { ClientProject } from '@/lib/types'

/** Offers that wait for the client's yes or no. */
const props = defineProps<{ path: string; project: ClientProject }>()
const emit = defineEmits<{ update: [project: ClientProject] }>()
const offers = computed(() => props.project.changes.filter((change) => change.status === 'OFFERED'))
const busy = ref(false)
const error = ref('')

async function answer(id: string, accept: boolean) {
  busy.value = true
  error.value = ''
  try {
    emit('update', await api<ClientProject>(`${props.path}/changes/${id}/answer`, { method: 'POST', body: JSON.stringify({ accept }) }))
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : t('Something went wrong.')
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <div v-if="offers.length" class="offers">
    <article v-for="offer in offers" :key="offer.id" class="s-card s-card-pad offer">
      <div>
        <span class="tag">{{ offer.fromClient ? t('The price for what you asked') : t('An offer for you') }}</span>
        <h2 class="s-h3" dir="auto">{{ offer.title }}</h2>
        <p v-if="offer.note" class="words" dir="auto">{{ offer.note }}</p>
      </div>
      <div class="side">
        <p class="prices">
          <b v-if="total(offer.lines, 'ONCE')">{{ t('{price} once', { price: price(total(offer.lines, 'ONCE')) }) }}</b>
          <b v-if="total(offer.lines, 'MONTH')">{{ t('{price} a month', { price: price(total(offer.lines, 'MONTH')) }) }}</b>
          <b v-if="!total(offer.lines)">{{ t('Free') }}</b>
        </p>
        <div class="row">
          <button class="s-btn s-btn-primary" :disabled="busy" @click="answer(offer.id, true)">{{ t('Yes, please') }}</button>
          <button class="s-btn" :disabled="busy" @click="answer(offer.id, false)">{{ t('No, thanks') }}</button>
        </div>
      </div>
    </article>
    <p v-if="error" class="s-error" role="alert">{{ error }}</p>
  </div>
</template>

<style scoped>
.offers { display: grid; gap: 1.25rem; margin-top: 1.75rem; }
.offer { --line-color: var(--color-gold); display: grid; grid-template-columns: minmax(0, 1fr) auto; gap: 1.25rem 2rem; align-items: center; }
.tag { font-family: var(--font-pixel); font-size: 1.2rem; line-height: 1; color: var(--color-gold); }
.offer h2 { margin-top: .5rem; }
.words { margin: .7rem 0 0; white-space: pre-wrap; overflow-wrap: anywhere; line-height: 1.6; }
.side { display: grid; gap: .9rem; }
.prices { display: flex; flex-wrap: wrap; gap: .3rem 1.25rem; margin: 0; font-family: var(--font-pixel); font-size: 1.6rem; line-height: 1.1; color: var(--color-gold); }
.prices b { font-weight: 600; }
.row { display: flex; flex-wrap: wrap; gap: .5rem; }
@media (max-width: 760px) { .offer { grid-template-columns: 1fr; } }
</style>
