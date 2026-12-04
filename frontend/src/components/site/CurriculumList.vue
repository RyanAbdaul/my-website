<script setup lang="ts">
import { ref } from 'vue'
import { duration } from '@/lib/format'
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
const minutes = (section: Section) => section.units.reduce((sum, unit) => sum + unit.lessons.reduce((s, l) => s + (l.durationMinutes ?? 0), 0), 0)
</script>

<template>
  <div class="list">
    <div v-for="section in sections" :key="section.id" class="s-card section">
      <button class="head" :aria-expanded="open.has(section.id)" @click="toggle(section.id)">
        <span class="chev" :class="{ on: open.has(section.id) }">›</span>
        <span class="title"><b>{{ section.title }}</b><small class="s-muted">{{ count(section) }} videos<template v-if="minutes(section)"> · {{ duration(minutes(section)) }}</template></small></span>
      </button>
      <div v-if="open.has(section.id)" class="units">
        <div v-for="unit in section.units" :key="unit.id" class="unit">
          <p class="unit-title">{{ unit.title }}</p>
          <ul>
            <li v-for="lesson in unit.lessons" :key="lesson.id">
              <span class="icon" :class="{ locked: lesson.locked }" aria-hidden="true">{{ lesson.locked ? '🔒' : '▶' }}</span>
              <span class="lesson-title">{{ lesson.title }}</span>
              <button v-if="lesson.freePreview && !lesson.locked" class="s-chip" @click="emit('preview', lesson)">Preview</button>
              <span class="s-muted s-small">{{ duration(lesson.durationMinutes) }}</span>
            </li>
          </ul>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.list { display: grid; gap: .75rem; }
.section { overflow: hidden; }
.head { display: flex; align-items: center; gap: .9rem; width: 100%; padding: 1rem 1.2rem; background: none; border: 0; color: inherit; text-align: left; cursor: pointer; }
.head .title { display: grid; gap: .15rem; }
.chev { display: inline-block; font-size: 1.3rem; color: var(--color-accent); transition: transform .2s; }
.chev.on { transform: rotate(90deg); }
.units { border-top: 1px solid color-mix(in srgb, var(--color-ink) 9%, transparent); padding: .5rem 1.2rem 1rem; }
.unit-title { margin: .9rem 0 .4rem; font-size: .8rem; font-weight: 700; letter-spacing: .06em; text-transform: uppercase; color: var(--color-muted-ink); }
ul { list-style: none; margin: 0; padding: 0; }
li { display: flex; align-items: center; gap: .75rem; padding: .55rem 0; border-bottom: 1px solid color-mix(in srgb, var(--color-ink) 6%, transparent); }
li:last-child { border-bottom: 0; }
.icon { width: 1.4rem; font-size: .75rem; color: var(--color-accent); text-align: center; }
.icon.locked { filter: grayscale(1); opacity: .6; }
.lesson-title { flex: 1; min-width: 0; }
</style>
