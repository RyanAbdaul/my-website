<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import { key, t } from '@/lib/i18n'
import { loadPins } from '@/lib/pins'
import type { Pin } from '@/lib/types'

/** The home page's pins: announcements as a bar, everything else as cards. */
const props = defineProps<{ show: 'announcements' | 'items' }>()
const pins = ref<Pin[]>([])
onMounted(async () => (pins.value = await loadPins()))

const shown = computed(() => pins.value.filter((pin) => pin.onHome && (pin.kind === 'ANNOUNCEMENT') === (props.show === 'announcements')))
const kinds: Record<Pin['kind'], string> = { COURSE: key('Course'), ARTICLE: key('Read'), SHORT: key('Short video'), EVENT: key('Live event'), ANNOUNCEMENT: '' }
const outside = (link: string) => /^https?:/i.test(link)
</script>

<template>
  <div v-if="shown.length && show === 'announcements'" class="bars">
    <component :is="!pin.link ? 'p' : outside(pin.link) ? 'a' : 'RouterLink'" v-for="pin in shown" :key="pin.id" class="bar" v-bind="!pin.link ? {} : outside(pin.link) ? { href: pin.link, target: '_blank', rel: 'noopener' } : { to: pin.link }">
      <span dir="auto">{{ pin.title }}</span><PixelIcon v-if="pin.link" name="right" />
    </component>
  </div>
  <section v-else-if="shown.length" class="s-section" style="padding-bottom: 0">
    <div class="s-container">
      <h2 class="s-h2">{{ t('Don\'t miss') }}</h2>
      <div class="s-grid-cards" style="margin-top: 1.5rem">
        <RouterLink v-for="pin in shown" :key="pin.id" :to="pin.link!" class="s-card s-card-link s-card-pad item">
          <span class="s-chip s-chip-warn">{{ pin.link?.startsWith('/videos/') ? t('Watch and read') : t(kinds[pin.kind]) }}</span>
          <h3 class="s-h3" dir="auto">{{ pin.title }}</h3>
        </RouterLink>
      </div>
    </div>
  </section>
</template>

<style scoped>
.bar { display: flex; align-items: center; justify-content: center; gap: .7rem; margin: 0; padding: .7rem 1.25rem .8rem; border-bottom: 4px solid var(--color-line); background: var(--color-gold); color: #000; font-family: var(--font-pixel); font-weight: 500; font-size: 1.35rem; line-height: 1.1; text-align: center; text-decoration: none; }
a.bar:hover { background: #ffe39b; }
.item { display: grid; gap: .8rem; justify-items: start; align-content: start; }
</style>
