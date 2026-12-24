<script setup lang="ts">
import { computed } from 'vue'
import { t } from '@/lib/i18n'
import type { ClientProject } from '@/lib/types'

/** One block for every part of the work. The last one waits for the delivery, however many updates there are. */
const props = defineProps<{ project: ClientProject }>()
const all = computed(() => props.project.plannedUpdates)
const filled = computed(() => (props.project.status === 'DONE' ? all.value : Math.min(props.project.updates.length, all.value - 1)))
</script>

<template>
  <div class="bar" :class="{ paused: project.onHold }" role="progressbar" :aria-label="t('How far the work is')" aria-valuemin="0" :aria-valuemax="all" :aria-valuenow="filled">
    <span v-for="block in all" :key="block" :class="{ on: block <= filled }" />
  </div>
</template>

<style scoped>
.bar { --px: 3px; display: flex; gap: 3px; width: min(36rem, 100% - 6px); height: 22px; padding: 3px; box-sizing: border-box; background: var(--color-well); box-shadow: var(--outline); }
.bar span { flex: 1; min-width: 0; background: #46307a; }
.bar .on { background: linear-gradient(#ffe39b 0 3px, var(--color-gold) 3px 12px, #c07a12 12px); animation: fill .4s steps(4); }
.paused .on { background: linear-gradient(#cbbcec 0 3px, #9b8bc0 3px 12px, #6d55a3 12px); }
@keyframes fill { from { transform: translateY(-14px); opacity: 0; } }
@media (prefers-reduced-motion: reduce) { .bar .on { animation: none; } }
</style>
