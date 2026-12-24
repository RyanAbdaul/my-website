<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { lang, t } from '@/lib/i18n'

/**
 * Cloudflare's "I'm not a robot" box. `answer` is what the server needs to see with the request; it works once and for
 * five minutes, so call `again()` after a request that failed.
 */
type Turnstile = {
  render(box: HTMLElement, options: Record<string, unknown>): string | undefined
  reset(id: string): void
  remove(id: string): void
}
declare global {
  interface Window {
    turnstile?: Turnstile
  }
}
const props = defineProps<{ siteKey: string }>()
const answer = defineModel<string>({ required: true })

const SCRIPT = 'https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit'
const box = ref<HTMLElement>()
const failed = ref(false)
let id: string | undefined
let gone = false

function loadScript() {
  if (window.turnstile) return Promise.resolve()
  return new Promise<void>((resolve, reject) => {
    const script = Object.assign(document.createElement('script'), { src: SCRIPT, async: true })
    script.onload = () => (window.turnstile ? resolve() : reject(new Error('Turnstile is missing')))
    script.onerror = () => {
      script.remove() // so that "try again" really tries again
      reject(new Error('Turnstile was blocked'))
    }
    document.head.append(script)
  })
}
async function show() {
  failed.value = false
  answer.value = ''
  try {
    await loadScript()
  } catch {
    failed.value = true
    return
  }
  if (gone || !box.value) return
  if (id) window.turnstile!.remove(id)
  id = window.turnstile!.render(box.value, {
    sitekey: props.siteKey,
    theme: 'dark',
    // The wide box doesn't get any narrower than this.
    size: box.value.clientWidth >= 300 ? 'flexible' : 'compact',
    language: lang.value,
    callback: (given: string) => {
      failed.value = false
      answer.value = given
    },
    'expired-callback': () => (answer.value = ''),
    'error-callback': () => {
      failed.value = true
      answer.value = ''
    },
  })
}
function again() {
  answer.value = ''
  if (id && !failed.value) window.turnstile?.reset(id)
  else void show()
}
defineExpose({ again })

onMounted(show)
watch(lang, show)
onBeforeUnmount(() => {
  gone = true
  if (id) window.turnstile?.remove(id)
})
</script>

<template>
  <div class="human">
    <div ref="box" class="box" />
    <p v-if="failed" class="failed" role="alert">{{ t('The robot check didn\'t load. Turn off your ad blocker or check your connection.') }} <button type="button" @click="show">{{ t('Try again') }}</button></p>
  </div>
</template>

<style scoped>
.human { margin-top: 1.25rem; }
/* On a phone it borrows some of the card's edge, to have the 300 pixels it needs. */
@media (max-width: 480px) { .box { margin-inline: -1rem; } }
/* Keeps its place while it loads, so the button below doesn't jump. */
.box { min-height: 65px; }
.failed { margin: .6rem 0 0; font-size: .95rem; line-height: 1.5; color: var(--color-danger); }
.failed button { padding: 0; border: 0; background: none; color: var(--color-accent); font: inherit; text-decoration: underline; text-underline-offset: 3px; cursor: var(--cursor-pointer); }
</style>
