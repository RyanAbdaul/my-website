<script setup lang="ts">
import { computed, ref } from 'vue'
import BossFilm from '@/components/pixel/BossFilm.vue'
import BossSprite from '@/components/pixel/BossSprite.vue'
import { BOSSES, bossOf, type Boss } from '@/lib/bosses'
import AModal from './AModal.vue'

/** The gallery of every boss in bossCatalog.ts. null: the site picks one, always the same for a course. */
const chosen = defineModel<string | null>({ required: true })
const props = defineProps<{ courseId: string; /** Bosses that stand in other courses, by id, with the course's name. */ taken?: Map<string, string> }>()
const open = ref(false)
const query = ref('')
const film = ref<Boss | null>(null)
const now = computed(() => bossOf(chosen.value, props.courseId))
const visible = computed(() => BOSSES.filter((boss) => `${boss.name} ${boss.taunt} ${boss.element} ${boss.scene}`.toLowerCase().includes(query.value.trim().toLowerCase())))
function pick(id: string | null) {
  chosen.value = id
  open.value = false
}
</script>

<template>
  <div class="now">
    <button type="button" class="den" :aria-label="`Boss: ${now.name}. Choose another`" @click="open = true"><BossSprite :boss="now.id" :scale="2" /></button>
    <div>
      <b>{{ now.name }}</b>
      <p class="a-small a-muted">“{{ now.taunt }}”</p>
      <p v-if="!chosen" class="a-small a-muted">Picked by the site, because you haven't chosen one.</p>
      <div class="a-row">
        <button type="button" class="a-btn a-btn-sm" @click="open = true">Choose a boss</button>
        <button type="button" class="a-btn a-btn-ghost a-btn-sm" @click="film = now">Watch it fall</button>
      </div>
    </div>
  </div>

  <AModal v-if="open" :title="`Choose a boss (${BOSSES.length})`" width="min(1000px, 100vw)" @close="open = false">
    <div class="a-row" style="margin-bottom: 14px">
      <input v-model="query" class="a-input" type="search" placeholder="Name, fire, ice, ocean…" style="flex: 1" aria-label="Search bosses" />
      <button type="button" class="a-btn" @click="pick(null)">Let the site pick</button>
    </div>
    <ul v-if="visible.length" class="gallery">
      <li v-for="boss in visible" :key="boss.id">
        <button type="button" :class="{ on: chosen === boss.id }" :aria-pressed="chosen === boss.id" @click="pick(boss.id)">
          <BossSprite :boss="boss.id" :scale="1.5" still />
          <b>{{ boss.name }}</b>
          <small v-if="taken?.has(boss.id)" class="a-muted">In {{ taken.get(boss.id) }}</small>
        </button>
      </li>
    </ul>
    <div v-else class="a-empty"><b>No boss like that</b>Try another word.</div>
  </AModal>
  <BossFilm v-if="film" :boss="film" title="Only a preview" @close="film = null" />
</template>

<style scoped>
.now { display: flex; flex-wrap: wrap; align-items: center; gap: 16px; }
.now > div { flex: 1; min-width: 200px; }
.now b { font-size: 17px; }
.now p { margin: 4px 0 0; }
.now .a-row { margin-top: 10px; }
.den { display: grid; place-items: end center; width: 172px; height: 140px; padding: 8px; border: 2px solid #000; background: #33206b; cursor: var(--cursor-pointer); }
.den:hover { background: #46307a; }
.gallery { list-style: none; margin: 0; padding: 0; display: grid; gap: 10px; grid-template-columns: repeat(auto-fill, minmax(138px, 1fr)); }
.gallery button { display: grid; grid-template-rows: 96px auto auto; justify-items: center; align-items: end; gap: 6px; width: 100%; height: 100%; padding: 10px 8px; border: 2px solid #000; background: #24154a; color: inherit; text-align: center; cursor: var(--cursor-pointer); }
.gallery button:hover { background: #33206b; }
.gallery button.on { border-color: var(--color-gold); background: #46307a; }
.gallery b { align-self: start; font-size: 13px; line-height: 1.25; }
</style>
