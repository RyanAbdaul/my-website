<script setup lang="ts">
import { computed, ref } from 'vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import { locale, t } from '@/lib/i18n'
import type { ProjectUpdate } from '@/lib/types'

/** Everything that was finished, with its date: the client's own log of the work. */
const props = defineProps<{ updates: ProjectUpdate[] }>()
const FIRST = 6
const all = ref(false)
const shown = computed(() => (all.value ? props.updates : props.updates.slice(0, FIRST)))
const time = (value: string) => new Intl.DateTimeFormat(locale.value, { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(value))
</script>

<template>
  <section class="s-card s-card-pad">
    <div class="head"><h2 class="s-h3">{{ t('What\'s done so far') }}</h2><span v-if="updates.length" class="count">{{ updates.length }}</span></div>
    <p v-if="!updates.length" class="s-hint">{{ t('Every time I finish something, it shows here.') }}</p>
    <ol v-else>
      <li v-for="item in shown" :key="item.id"><span class="tick"><PixelIcon name="check" /></span><span class="what"><span dir="auto">{{ item.text }}</span><small class="s-muted">{{ time(item.createdAt) }}</small></span></li>
    </ol>
    <button v-if="updates.length > FIRST" class="s-btn s-btn-sm more" @click="all = !all">{{ all ? t('Show less') : t('Show everything') }}</button>
  </section>
</template>

<style scoped>
.head { display: flex; align-items: center; gap: .7rem; }
.count { padding: 0 .5rem; background: var(--color-gold); color: #000; font-family: var(--font-pixel); font-weight: 500; font-size: 1.35rem; line-height: 1.2; }
ol { list-style: none; margin: 1.1rem 0 0; padding: 0; }
li { position: relative; display: flex; gap: .85rem; padding-bottom: 1rem; }
li:last-child { padding-bottom: 0; }
/* The path from one finished thing to the next. */
li:not(:last-child)::before { content: ''; position: absolute; inset-block: 1.9rem .1rem; inset-inline-start: .7rem; width: 4px; background: repeating-linear-gradient(#6d55a3 0 4px, transparent 4px 9px); }
.tick { flex: none; display: grid; place-items: center; width: 1.65rem; height: 1.65rem; background: var(--color-gold); color: #000; }
.what { min-width: 0; line-height: 1.5; overflow-wrap: anywhere; }
.what small { display: block; }
.more { margin-top: 1.1rem; }
</style>
