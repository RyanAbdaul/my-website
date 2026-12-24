<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import { t } from '@/lib/i18n'

/** A picture in the middle of the screen. A click anywhere around it, Escape or the cross goes back to the page. */
export type Picture = { src: string; title: string; text?: string }
const props = defineProps<{ pictures: Picture[] }>()
/** Which picture is open; the parent shows the pop-up only while there is one. */
const index = defineModel<number>({ required: true })
const emit = defineEmits<{ close: [] }>()

const dialog = ref<HTMLDialogElement>()
const picture = computed(() => props.pictures[index.value]!)
const many = computed(() => props.pictures.length > 1)
const step = (by: number) => (index.value = (index.value + by + props.pictures.length) % props.pictures.length)

function onKey(event: KeyboardEvent) {
  if (!many.value || (event.key !== 'ArrowLeft' && event.key !== 'ArrowRight')) return
  const forward = (event.key === 'ArrowRight') === (document.documentElement.dir !== 'rtl')
  step(forward ? 1 : -1)
}
/** Everything that isn't the picture, its text or a button counts as "outside". */
function onClick(event: MouseEvent) {
  if (!(event.target as Element).closest('img, .text, button')) emit('close')
}
onMounted(() => {
  // A real dialog: the page behind it can't be scrolled to or tabbed into, and focus returns to the card afterwards.
  dialog.value?.showModal()
  document.documentElement.style.overflow = 'hidden'
})
onBeforeUnmount(() => {
  dialog.value?.close()
  document.documentElement.style.overflow = ''
})
</script>

<template>
  <dialog ref="dialog" class="popup" :aria-label="picture.title" @click="onClick" @cancel.prevent="emit('close')" @keydown="onKey">
    <figure>
      <img :key="picture.src" :src="picture.src" :alt="picture.title" />
      <figcaption>
        <button v-if="many" class="round" :aria-label="t('Previous picture')" @click="step(-1)"><PixelIcon name="left" /></button>
        <span class="text"><b dir="auto">{{ picture.title }}</b><small v-if="picture.text">{{ picture.text }}</small></span>
        <button v-if="many" class="round" :aria-label="t('Next picture')" @click="step(1)"><PixelIcon name="right" /></button>
      </figcaption>
    </figure>
    <button class="round close" :aria-label="t('Close')" @click="emit('close')"><PixelIcon name="close" /></button>
  </dialog>
</template>

<style scoped>
.popup { box-sizing: border-box; width: 100vw; max-width: none; height: 100dvh; max-height: none; margin: 0; padding: 4rem 1rem 1.5rem; border: 0; background: none; color: var(--color-ink); overflow: hidden; }
.popup[open] { display: grid; place-items: center; animation: appear .2s steps(4); }
.popup::backdrop { background: rgb(10 4 24 / .88); }
@keyframes appear { from { opacity: 0; transform: scale(.94); } }
figure { display: grid; justify-items: center; gap: 1.1rem; margin: 0; min-width: 0; max-width: 100%; }
img { display: block; max-width: min(100%, 68rem); max-height: calc(100dvh - 11.5rem); background: #fff; box-shadow: var(--outline); }
figcaption { display: flex; align-items: center; justify-content: center; gap: 1.25rem; max-width: 100%; text-align: center; }
.text { display: grid; gap: .3rem; min-width: 0; overflow-wrap: anywhere; }
.text b { font-family: var(--font-pixel); font-weight: 500; font-size: 1.5rem; line-height: 1.05; }
.text small { font-size: .95rem; color: var(--color-muted-ink); }
.round { --px: 3px; flex: none; display: grid; place-items: center; width: 2.75rem; height: 2.75rem; margin: 3px; padding: 0; border: 0; background: var(--color-surface-raised); box-shadow: var(--outline), inset 0 -3px 0 #23124a; color: var(--color-ink); }
.round:hover { background: var(--color-gold); color: #000; }
.close { position: absolute; top: .75rem; inset-inline-end: .75rem; }
@media (prefers-reduced-motion: reduce) { .popup[open] { animation: none; } }
</style>
