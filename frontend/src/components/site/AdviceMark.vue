<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { t } from '@/lib/i18n'

/**
 * A question mark with honest advice behind it: shows on hover, stays open after a click or tap.
 * The example is always an online clothes shop, because everyone knows one.
 * The bubble spans the nearest parent with `position: relative`.
 */
defineProps<{ text: string; example?: string }>()
const open = ref(false)
const root = ref<HTMLElement>()
function close(event: Event) {
  if (event instanceof KeyboardEvent ? event.key === 'Escape' : !root.value?.contains(event.target as Node)) open.value = false
}
onMounted(() => {
  document.addEventListener('click', close)
  document.addEventListener('keydown', close)
})
onBeforeUnmount(() => {
  document.removeEventListener('click', close)
  document.removeEventListener('keydown', close)
})
</script>

<template>
  <span ref="root" class="advice" :class="{ open }">
    <button type="button" :aria-expanded="open" :aria-label="t('My advice')" @click.prevent="open = !open">?</button>
    <span class="bubble" role="note" @click.prevent><b>{{ t('My advice') }}</b>{{ text }}<span v-if="example" class="example"><b>{{ t('Example: an online clothes shop') }}</b>{{ example }}</span></span>
  </span>
</template>

<style scoped>
button { --px: 2px; display: inline-grid; place-items: center; width: 1.45rem; height: 1.45rem; margin: 2px; padding: 0; border: 0; background: var(--color-surface-raised); box-shadow: var(--outline); color: var(--color-gold); font-family: var(--font-pixel); font-weight: 700; font-size: 1.15rem; line-height: 1; }
button:hover, .open button { background: var(--color-gold); color: #000; }
.bubble { display: none; position: absolute; z-index: 5; inset-inline: .75rem; top: calc(100% - .35rem); padding: .9rem 1.05rem 1.05rem; background: #f2ecff; color: #2b1759; box-shadow: var(--outline); font-family: var(--font-sans); font-size: .95rem; font-weight: 400; line-height: 1.65; text-align: start; text-wrap: wrap; white-space: pre-line; }
.bubble b { display: block; margin-bottom: .2rem; font-family: var(--font-pixel); font-weight: 600; font-size: 1.3rem; line-height: 1.2; color: #5a1aa8; }
.example { display: block; margin-top: .8rem; padding-top: .7rem; border-top: 3px dashed #b9a7dd; }
.open .bubble, button:focus-visible + .bubble { display: block; }
@media (hover: hover) { button:hover + .bubble { display: block; } }
</style>
