<script setup lang="ts">
import { computed } from 'vue'
import { t } from '@/lib/i18n'
import type { AssignmentExample } from '@/lib/types'

/** What goes in, what must come out and why. A written question has a question and an answer instead. */
const props = defineProps<{ examples: AssignmentExample[]; language: string }>()
const written = computed(() => props.language === 'text')
</script>

<template>
  <section v-for="(example, index) in examples" :key="index" class="example">
    <h2>{{ examples.length > 1 ? t('Example {number}', { number: index + 1 }) : t('Example') }}</h2>
    <dl>
      <template v-if="example.input"><dt>{{ written ? t('Question') : t('Input') }}</dt><dd><pre :dir="written ? 'auto' : 'ltr'" :class="{ table: language === 'sql' }">{{ example.input }}</pre></dd></template>
      <dt>{{ written ? t('Answer') : t('Output') }}</dt><dd><pre :dir="written ? 'auto' : 'ltr'" :class="{ table: language === 'sql' }">{{ example.output }}</pre></dd>
      <template v-if="example.explanation"><dt>{{ t('Explanation') }}</dt><dd dir="auto">{{ example.explanation }}</dd></template>
    </dl>
  </section>
</template>

<style scoped>
h2 { margin: 0 0 .5rem; font-family: var(--font-pixel); font-size: 1.35rem; font-weight: 500; line-height: 1; }
dl { display: grid; gap: .25rem; margin: 0; padding: .8rem 1rem .9rem; background: var(--color-well); border-inline-start: 4px solid var(--color-gold); }
dt { color: var(--color-muted-ink); font-size: .85rem; font-weight: 600; }
dd { margin: 0; min-width: 0; line-height: 1.5; overflow-wrap: anywhere; }
dd + dt { margin-top: .5rem; }
pre { margin: 0; white-space: pre-wrap; overflow-wrap: anywhere; font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: .9rem; line-height: 1.5; tab-size: 8; }
/* Its columns stay in line, so a wide one scrolls. */
pre.table { white-space: pre; overflow-x: auto; }
/* Code and tables run from left to right in Arabic too. */
pre[dir='ltr'] { text-align: left; }
</style>
