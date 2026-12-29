<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import { formatDate } from '@/lib/format'
import { t } from '@/lib/i18n'
import { isGood, news, newsText, readNews, unread } from '@/lib/news'

/** The bell in the header. What was new stays marked while the list is open. */
const box = ref<HTMLElement>()
const open = ref(false)
function toggle() {
  open.value = !open.value
  if (open.value) void readNews()
  else seen()
}
function seen() {
  open.value = false
  news.value = news.value.map((item) => ({ ...item, read: item.read || unread.value === 0 }))
}
const onClick = (event: MouseEvent) => open.value && !box.value?.contains(event.target as Node) && seen()
const onKey = (event: KeyboardEvent) => event.key === 'Escape' && open.value && seen()
const stop = useRouter().afterEach(() => {
  if (open.value) seen()
})
onMounted(() => {
  document.addEventListener('mousedown', onClick)
  document.addEventListener('keydown', onKey)
})
onBeforeUnmount(() => {
  stop()
  document.removeEventListener('mousedown', onClick)
  document.removeEventListener('keydown', onKey)
})
</script>

<template>
  <div ref="box" class="news">
    <button type="button" class="bell" :class="{ rings: unread }" :aria-expanded="open" :aria-label="unread ? t('News, {count} new', { count: unread }) : t('News')" @click="toggle">
      <PixelIcon name="bell" /><b v-if="unread" aria-hidden="true">{{ unread > 9 ? '9+' : unread }}</b>
    </button>
    <div v-if="open" class="list s-card">
      <p v-if="!news.length" class="none s-muted">{{ t('Nothing yet. Reviews and payments show up here.') }}</p>
      <RouterLink v-for="item in news" :key="item.id" :to="item.link" :class="{ unseen: !item.read }">
        <span class="mark" :class="{ good: isGood(item) }"><PixelIcon :name="isGood(item) ? 'check' : item.kind === 'ANSWER_NEEDS_WORK' || item.kind === 'PROJECT_NEEDS_WORK' ? 'pencil' : 'mail'" :scale="1.5" /></span>
        <span>{{ newsText(item) }}<small class="s-muted">{{ formatDate(item.createdAt) }}</small></span>
      </RouterLink>
    </div>
  </div>
</template>

<style scoped>
.news { position: relative; }
.bell { position: relative; display: grid; place-items: center; width: 2.75rem; height: 2.75rem; background: none; border: 0; color: var(--color-muted-ink); }
.bell:hover, .rings { color: var(--color-gold); }
.rings svg { animation: ring 2.4s steps(1) infinite; transform-origin: 50% 0; }
@keyframes ring { 0%, 24%, 100% { transform: none; } 4%, 12%, 20% { transform: rotate(14deg); } 8%, 16% { transform: rotate(-14deg); } }
.bell b { position: absolute; top: 2px; inset-inline-end: 0; min-width: 1.15rem; padding: 1px 3px 2px; box-sizing: border-box; background: #e5484d; color: #fff; box-shadow: 0 0 0 2px #000; font-family: var(--font-pixel); font-weight: 600; font-size: 1.05rem; line-height: 1; }
.list { position: absolute; z-index: 5; inset-inline-end: 0; top: calc(100% + 1rem); width: min(23rem, calc(100vw - 2.5rem)); max-height: min(28rem, 70vh); overflow-y: auto; padding: .4rem; box-sizing: border-box; }
.list a { display: flex; gap: .75rem; padding: .7rem .65rem; color: var(--color-ink); text-decoration: none; font-size: .95rem; line-height: 1.45; }
.list a + a { border-top: 3px solid var(--color-line); }
.list a:hover { background: var(--color-surface-raised); }
.list a:focus-visible { outline-offset: -3px; }
.unseen { background: #38206f; }
.mark { flex: none; display: grid; place-items: center; width: 1.75rem; height: 1.75rem; margin-top: .1rem; background: #6b430a; color: #ffe2a0; }
.mark.good { background: #17543a; color: #b5f5cd; }
small { display: block; margin-top: .15rem; font-size: .82rem; }
.none { margin: 0; padding: 1rem; text-align: center; line-height: 1.5; }
@media (max-width: 480px) { .list { position: fixed; top: 5rem; inset-inline: 1.25rem; width: auto; } }
</style>
