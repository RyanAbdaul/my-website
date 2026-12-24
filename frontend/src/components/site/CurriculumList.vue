<script setup lang="ts">
import { ref } from 'vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import { duration } from '@/lib/format'
import { plural, t } from '@/lib/i18n'
import type { Lesson, Section } from '@/lib/types'

const props = defineProps<{ sections: Section[] }>()
const emit = defineEmits<{ preview: [Lesson] }>()
const open = ref(new Set(props.sections.slice(0, 1).map((section) => section.id)))

function toggle(id: string) {
  const next = new Set(open.value)
  if (next.has(id)) next.delete(id)
  else next.add(id)
  open.value = next
}
const count = (section: Section) => section.units.reduce((sum, unit) => sum + unit.lessons.length, 0)
/** Nothing while a length is missing: the total of only some videos would be wrong. */
const minutes = (section: Section) => {
  const lengths = section.units.flatMap((unit) => unit.lessons.map((lesson) => lesson.durationMinutes))
  return lengths.includes(null) ? 0 : lengths.reduce<number>((sum, length) => sum + (length ?? 0), 0)
}
</script>

<template>
  <div class="list">
    <div v-for="section in sections" :key="section.id" class="s-card section">
      <button class="head" :aria-expanded="open.has(section.id)" @click="toggle(section.id)">
        <PixelIcon :name="open.has(section.id) ? 'up' : 'down'" class="chev" />
        <span class="title"><b dir="auto">{{ section.title }}</b><small class="s-muted">{{ [plural(count(section), 'video'), duration(minutes(section))].filter(Boolean).join(t(', ')) }}</small></span>
      </button>
      <div v-if="open.has(section.id)" class="units">
        <div v-for="unit in section.units" :key="unit.id" class="unit">
          <p class="unit-title" dir="auto">{{ unit.title }}</p>
          <ul>
            <li v-for="lesson in unit.lessons" :key="lesson.id">
              <span class="icon" :class="{ locked: lesson.locked }" aria-hidden="true"><PixelIcon :name="lesson.locked ? 'lock' : 'play'" :scale="1.5" /></span>
              <span class="lesson-title" dir="auto">{{ lesson.title }}</span>
              <button v-if="lesson.free && !lesson.locked" class="s-chip" @click="emit('preview', lesson)">{{ t('Preview') }}</button>
              <span class="s-muted s-small">{{ duration(lesson.durationMinutes) }}</span>
            </li>
          </ul>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.list { display: grid; gap: 1.1rem; }
.head { display: flex; flex-direction: row-reverse; align-items: center; gap: 1rem; width: 100%; padding: 1rem 1.25rem 1.15rem; background: none; border: 0; color: inherit; text-align: start; }
.head:hover { background: var(--color-surface-raised); }
.head .title { flex: 1; display: grid; gap: .3rem; }
.head b { font-family: var(--font-pixel); font-size: 1.6rem; font-weight: 500; line-height: 1; }
.head small { font-size: .875rem; }
.chev { color: var(--color-gold); }
.units { border-top: 3px solid var(--color-line); padding: .35rem 1.25rem 1.1rem; background: var(--color-well); }
.unit-title { margin: 1rem 0 .35rem; font-family: var(--font-pixel); font-size: 1.3rem; font-weight: 450; line-height: 1; color: var(--color-accent); }
ul { list-style: none; margin: 0; padding: 0; }
li { display: flex; align-items: center; gap: .75rem; padding: .6rem 0; border-bottom: 2px solid #2b1759; }
li:last-child { border-bottom: 0; }
.icon { width: 1.25rem; line-height: 0; color: var(--color-steel); text-align: center; }
.icon.locked { color: #8674b0; }
.lesson-title { flex: 1; min-width: 0; }
li button.s-chip { font-size: 1.1rem; padding: .1rem .5rem .2rem; }
</style>
