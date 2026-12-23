<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import CourseCover from '@/components/pixel/CourseCover.vue'
import { coverValue, isPictureUrl, ITEM_LABELS, ITEM_SCENE, itemFor, ITEMS, parseCover, SCENES, type ItemName, type SceneName } from '@/lib/sprites'
import ImageUpload from './ImageUpload.vue'

/** Course cover: pick a drawn one (item + background), let the title decide, or upload a picture. */
const model = defineModel<string>({ default: '' })
const props = defineProps<{ title: string }>()

const items = Object.keys(ITEMS) as ItemName[]
const scenes = Object.keys(SCENES) as SceneName[]
const tab = ref<'gallery' | 'upload'>(isPictureUrl(model.value) ? 'upload' : 'gallery')
// Switching tabs keeps both choices; the open tab decides which one is saved.
const picture = ref(isPictureUrl(model.value) ? model.value : '')
const drawn = ref(isPictureUrl(model.value) ? '' : model.value)
watch([tab, picture, drawn], () => (model.value = tab.value === 'upload' && picture.value ? picture.value : drawn.value))

const chosen = computed(() => parseCover(drawn.value))
const shownItem = computed(() => chosen.value?.item ?? itemFor(props.title))
const shownScene = computed(() => chosen.value?.scene ?? ITEM_SCENE[shownItem.value])
// Keep a background the admin picked on purpose when they try other items.
const ownScene = ref<SceneName | null>(chosen.value && chosen.value.scene !== ITEM_SCENE[chosen.value.item] ? chosen.value.scene : null)

function pickItem(item: ItemName) {
  drawn.value = coverValue(item, ownScene.value ?? ITEM_SCENE[item])
}
function pickScene(scene: SceneName) {
  ownScene.value = scene
  drawn.value = coverValue(shownItem.value, scene)
}
function automatic() {
  ownScene.value = null
  drawn.value = ''
}
</script>

<template>
  <fieldset class="picker">
    <legend class="a-label">Cover</legend>
    <div class="a-tabs" role="tablist" aria-label="Cover type">
      <button type="button" class="a-tab" role="tab" :aria-selected="tab === 'gallery'" @click="tab = 'gallery'">Choose a pixel cover</button>
      <button type="button" class="a-tab" role="tab" :aria-selected="tab === 'upload'" @click="tab = 'upload'">Upload a picture</button>
    </div>

    <ImageUpload v-if="tab === 'upload'" v-model="picture" folder="courses" label="Cover picture" aspect="16 / 9" />

    <template v-else>
      <div class="now">
        <CourseCover class="preview" :title="title" :image="drawn" />
        <div class="side">
          <p class="name">{{ ITEM_LABELS[shownItem] }}</p>
          <p class="a-hint">{{ chosen ? 'You chose this cover.' : 'Picked automatically from the course title.' }}</p>
          <p id="cover-scene" class="a-label">Background</p>
          <div class="scenes" role="radiogroup" aria-labelledby="cover-scene">
            <label v-for="scene in scenes" :key="scene" class="scene" :title="SCENES[scene].label" :style="{ background: SCENES[scene].glow }">
              <input type="radio" name="cover-scene" :checked="shownScene === scene" :aria-label="SCENES[scene].label" @change="pickScene(scene)" />
            </label>
          </div>
          <button v-if="chosen" type="button" class="a-btn a-btn-ghost a-btn-sm auto" @click="automatic">Use automatic cover</button>
        </div>
      </div>
      <div class="gallery" role="radiogroup" aria-label="Cover drawing">
        <label v-for="item in items" :key="item" class="option" :title="ITEM_LABELS[item]">
          <input type="radio" name="cover-item" :checked="chosen?.item === item" :aria-label="ITEM_LABELS[item]" @change="pickItem(item)" />
          <CourseCover title="" :image="coverValue(item, ownScene ?? ITEM_SCENE[item])" />
        </label>
      </div>
    </template>
  </fieldset>
</template>

<style scoped>
.picker { display: grid; gap: 14px; margin: 0; padding: 0; border: 0; min-width: 0; justify-items: start; }
.picker legend { padding: 0; }
.now { display: grid; grid-template-columns: minmax(0, 260px) 1fr; gap: 18px; width: 100%; align-items: start; }
.preview { width: 100%; border: 2px solid #000; }
.side { display: grid; justify-items: start; }
.name { margin: 0; font-family: var(--font-pixel); font-weight: 500; font-size: 24px; line-height: 1; }
.side .a-hint { margin: 5px 0 14px; }
.scenes { display: flex; flex-wrap: wrap; gap: 10px; }
.scene { position: relative; width: 26px; height: 26px; border: 2px solid #000; cursor: var(--cursor-pointer); }
.gallery { display: grid; grid-template-columns: repeat(auto-fill, minmax(84px, 1fr)); gap: 12px; width: 100%; padding: 4px; box-sizing: border-box; }
.option { position: relative; display: block; border: 2px solid #000; cursor: var(--cursor-pointer); }
input { position: absolute; inset: 0; width: 100%; height: 100%; margin: 0; opacity: 0; cursor: inherit; z-index: 1; }
.option:hover, .scene:hover { box-shadow: 0 0 0 2px var(--color-accent); }
.option:has(:checked), .scene:has(:checked) { box-shadow: 0 0 0 3px var(--color-gold); }
.option:has(:focus-visible), .scene:has(:focus-visible) { outline: 2px solid #fff; outline-offset: 4px; }
.option :deep(.item) { width: 40%; }
.auto { margin: 12px 0 0 -9px; }
@media (max-width: 520px) { .now { grid-template-columns: 1fr; } }
</style>
