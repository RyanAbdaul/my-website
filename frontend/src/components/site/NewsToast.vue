<script setup lang="ts">
import { onBeforeUnmount, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import { t } from '@/lib/i18n'
import { fresh, isGood, newsText } from '@/lib/news'

/** The boy brings the news when something comes in while the site is open. Not over the shorts: nothing stays on a video there. */
const STAYS = 9000
const route = useRoute()
const router = useRouter()
const shown = ref(fresh.value)
let timer: ReturnType<typeof setTimeout> | undefined
function hide() {
  clearTimeout(timer)
  shown.value = null
  fresh.value = null
}
watch(fresh, (item) => {
  if (!item || route.name === 'feeds') return
  shown.value = item
  clearTimeout(timer)
  timer = setTimeout(hide, STAYS)
}, { immediate: true })
function open() {
  const link = shown.value!.link
  hide()
  // On that very page already: open it again, so it shows what is new.
  if (router.resolve(link).path === route.path) window.location.reload()
  else void router.push(link)
}
onBeforeUnmount(() => clearTimeout(timer))
</script>

<template>
  <div class="place" role="status">
    <div v-if="shown" class="toast">
      <PixelMascot quiet :pose="isGood(shown) ? 'cheer' : 'read'" :scale="3" />
      <button type="button" class="s-card words" @click="open">{{ newsText(shown) }}</button>
      <button type="button" class="close" :aria-label="t('Close')" @click="hide"><PixelIcon name="close" :scale="1.5" /></button>
    </div>
  </div>
</template>

<style scoped>
.toast { position: fixed; z-index: 80; bottom: 1.25rem; inset-inline-start: 1.25rem; display: flex; align-items: flex-end; gap: .9rem; max-width: min(27rem, calc(100vw - 2.5rem)); animation: come .5s steps(8); }
@keyframes come { from { transform: translateY(140%); } }
.words { --line-color: var(--color-gold); flex: 1; margin-bottom: 1rem; padding: .9rem 2.4rem 1rem 1.1rem; border: 0; color: var(--color-ink); text-align: start; font-size: 1rem; line-height: 1.45; }
.words:dir(rtl) { padding: .9rem 1.1rem 1rem 2.4rem; }
.words:hover { background: #321c68; }
.close { position: absolute; inset-inline-end: .35rem; top: .35rem; padding: .45rem; border: 0; background: none; color: var(--color-muted-ink); line-height: 0; }
.close:hover { color: var(--color-gold); }
</style>
