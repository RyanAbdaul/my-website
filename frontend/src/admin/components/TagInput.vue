<script setup lang="ts">
import { computed, ref, useId, watch } from 'vue'

/**
 * Tags, all from the keyboard: Tab takes the marked suggestion, the arrows mark another one, Enter or a comma adds
 * what was typed, and Backspace in an empty box takes the last tag away.
 */
const tags = defineModel<string[]>({ required: true })
const props = defineProps<{
  known: { name: string; count?: number }[]
  /** Shown with a #, in small letters and without spaces, like on the feed. */
  hashtags?: boolean
}>()
const id = useId()
const text = ref('')
const field = ref<HTMLInputElement>()
/** The marked suggestion, and whether the arrows chose it. */
const marked = ref(0)
const chosen = ref(false)

const clean = (name: string) => {
  const plain = name.replace(/,/g, '').trim()
  return props.hashtags ? plain.replace(/^#+/, '').trim().toLowerCase().replace(/\s+/g, '-') : plain
}
const has = (name: string) => tags.value.some((tag) => tag.toLowerCase() === name.toLowerCase())
/** What starts with the typed letters comes before what only has them inside. */
const suggestions = computed(() => {
  const term = clean(text.value).toLowerCase()
  if (!term) return []
  const place = (name: string) => (name.toLowerCase() === term ? 0 : name.toLowerCase().startsWith(term) ? 1 : 2)
  return props.known.filter(({ name }) => name.toLowerCase().includes(term) && !has(name)).sort((a, b) => place(a.name) - place(b.name)).slice(0, 6)
})
watch(text, () => {
  marked.value = 0
  chosen.value = false
})

function add(name = text.value) {
  const tag = clean(name)
  if (tag && !has(tag)) tags.value = [...tags.value, tag]
  text.value = ''
}
function onKey(event: KeyboardEvent) {
  if (event.isComposing) return
  const options = suggestions.value
  const option = options[marked.value]
  if (event.key === 'Tab' && !event.shiftKey && option) {
    event.preventDefault()
    add(option.name)
  } else if (event.key === 'Enter' || event.key === ',') {
    event.preventDefault()
    add(event.key === 'Enter' && chosen.value && option ? option.name : undefined)
  } else if ((event.key === 'ArrowDown' || event.key === 'ArrowUp') && options.length) {
    event.preventDefault()
    marked.value = (marked.value + (event.key === 'ArrowDown' ? 1 : -1) + options.length) % options.length
    chosen.value = true
  } else if (event.key === 'Backspace' && !text.value) tags.value = tags.value.slice(0, -1)
}
</script>

<template>
  <div>
    <div class="box a-input" @click="field?.focus()">
      <span v-for="tag in tags" :key="tag" class="a-badge a-badge-accent">{{ hashtags ? '#' : '' }}{{ tag }}<button type="button" class="x" :aria-label="`Remove ${tag}`" @click.stop="tags = tags.filter((other) => other !== tag)">×</button></span>
      <input
        ref="field" v-model="text" placeholder="Add tags…" autocomplete="off" autocapitalize="off" role="combobox" aria-label="Add a tag" aria-autocomplete="list"
        :aria-expanded="suggestions.length > 0" :aria-controls="id" :aria-activedescendant="suggestions.length ? `${id}-${marked}` : undefined" @keydown="onKey" @blur="add()"
      />
    </div>
    <div v-show="suggestions.length" :id="id" class="options" role="listbox" aria-label="Tags you already use">
      <button
        v-for="(tag, index) in suggestions" :id="`${id}-${index}`" :key="tag.name" type="button" role="option" tabindex="-1" :aria-selected="index === marked"
        class="a-btn a-btn-sm" :class="{ marked: index === marked }" @mousedown.prevent="add(tag.name)"
      >{{ hashtags ? '#' : '' }}{{ tag.name }}<span v-if="tag.count" class="a-muted">{{ tag.count }}</span><kbd v-if="index === marked">Tab</kbd></button>
    </div>
  </div>
</template>

<style scoped>
.box { display: flex; flex-wrap: wrap; gap: 6px; align-items: center; cursor: text; }
.box:focus-within { border-color: var(--color-gold); }
.box input { flex: 1; min-width: 120px; border: 0; background: transparent; color: inherit; font: inherit; outline: none; }
.x { border: 0; background: none; color: inherit; cursor: var(--cursor-pointer); padding: 0 0 0 4px; }
.options { display: flex; flex-wrap: wrap; gap: 6px; margin-top: 6px; }
.marked { border-color: var(--color-gold); }
kbd { padding: 1px 5px 2px; background: var(--color-gold); color: #000; font-family: var(--font-pixel); font-size: 14px; line-height: 1; }
/* A phone has no Tab key: there a tap does it. */
@media (hover: none) { kbd { display: none; } }
</style>
