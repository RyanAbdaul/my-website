<script setup lang="ts">
import { computed } from 'vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import PixelSprite from '@/components/pixel/PixelSprite.vue'
import { EMAIL, WHATSAPP } from '@/lib/contact'
import { inLanguage, lang, locale, setLang, t } from '@/lib/i18n'
import type { SiteStatus } from '@/lib/siteStatus'
import { LOGO } from '@/lib/sprites'

/** Covers the site while it is closed, or while the server is being updated (`status` is null then). */
const props = defineProps<{ status: SiteStatus | null }>()
const message = computed(() => inLanguage(props.status?.messageEn, props.status?.messageAr)
  || (props.status ? t('The site is closed for a short while. Everything you have here is safe.') : t('The site is being updated, and it only takes a moment.')))
const back = computed(() => {
  const time = props.status?.opensAt ? new Date(props.status.opensAt) : null
  if (!time || time.getTime() < Date.now()) return ''
  return new Intl.DateTimeFormat(locale.value, { weekday: 'long', day: 'numeric', month: 'long', hour: 'numeric', minute: '2-digit' }).format(time)
})
const other = computed(() => (lang.value === 'ar' ? ({ lang: 'en', name: 'English' } as const) : ({ lang: 'ar', name: 'العربية' } as const)))
</script>

<template>
  <div class="closed" role="dialog" aria-modal="true" aria-labelledby="closed-title">
    <header>
      <span class="brand"><PixelSprite :sprite="LOGO" :scale="3" /><span>Ryan <span class="s-accent">Abdaul</span></span></span>
      <button :lang="other.lang" @click="setLang(other.lang)">{{ other.name }}</button>
    </header>
    <main>
      <h1 id="closed-title" class="s-h1">{{ status ? t('We\'re fixing a few things') : t('Back in a minute') }}</h1>
      <p class="s-lead" dir="auto">{{ message }}</p>
      <p v-if="back" class="back"><PixelIcon name="clock" :scale="3" /><span>{{ t('We\'re back on {date}', { date: back }) }}</span></p>
      <p class="s-muted">{{ t('You can leave this page open. It opens by itself when we\'re back.') }}</p>
      <div class="contact">
        <a :href="WHATSAPP.url" target="_blank" rel="noopener" class="s-btn"><PixelIcon name="chat" /> WhatsApp</a>
        <a :href="`mailto:${EMAIL}`" class="s-btn"><PixelIcon name="mail" /> {{ t('Email me') }}</a>
      </div>
    </main>
    <div class="scene" aria-hidden="true"><PixelMascot pose="read" :scale="6" /><div class="s-ground" /></div>
  </div>
</template>

<style scoped>
.closed { position: fixed; inset: 0; z-index: 100; display: grid; grid-template-rows: auto 1fr auto; overflow-y: auto; background: var(--color-canvas) url('@/assets/pixel/sky.png') center bottom 48px / 1920px 570px repeat-x; image-rendering: pixelated; }
header { display: flex; align-items: center; justify-content: space-between; padding: 1.1rem clamp(1.25rem, 5vw, 3rem); }
.brand { display: flex; align-items: center; gap: .6rem; font-family: var(--font-pixel); font-weight: 700; font-size: 1.6rem; line-height: 1; }
header button { padding: .5rem; border: 0; background: none; color: var(--color-muted-ink); font-family: var(--font-pixel); font-size: 1.35rem; line-height: 1; }
header button:hover { color: var(--color-gold); }
main { align-self: center; justify-self: center; display: grid; justify-items: center; gap: 1.25rem; padding: 1.5rem 1.25rem 2.5rem; text-align: center; }
main p { margin: 0; }
.s-h1 { font-size: clamp(2.75rem, 8vw, 5rem); }
.s-lead { white-space: pre-line; color: #e4d8ff; }
.back { display: inline-flex; align-items: center; gap: .9rem; padding: .7rem 1.1rem .85rem; background: var(--color-gold); box-shadow: var(--outline); color: #000; font-family: var(--font-pixel); font-weight: 500; font-size: 1.5rem; line-height: 1.1; text-align: start; }
.contact { display: flex; flex-wrap: wrap; justify-content: center; gap: .75rem; margin-top: .5rem; }
.scene { display: grid; justify-items: center; line-height: 0; }
.scene .s-ground { justify-self: stretch; height: 48px; }
</style>
