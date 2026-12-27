<script setup lang="ts">
import { computed, nextTick, ref, useId } from 'vue'
import { countUse, loadTemplates, templates, usePicker } from '../templates'
import { byUse, matching, slashBefore, type Template } from '../templateSearch'
import { toast } from '../ui'
import TemplateRows from './TemplateRows.vue'
import TemplatesWindow from './TemplatesWindow.vue'

/** A label, a Templates button and the text box itself (in the slot). Typing / and a title in the box finds a template too. */
const text = defineModel<string>({ required: true })
const props = defineProps<{ label: string; box: string; max: number }>()
const id = useId()
const open = ref(false)
/** The "/title" being typed, and the place of one that Escape closed. */
const slash = ref<ReturnType<typeof slashBefore>>()
let closedAt: number | undefined
const found = computed(() => (slash.value ? matching(byUse(templates.value ?? [], props.box), slash.value.term) : []))
/** The box holds nothing but a "/title" that no template has: a typo, not something to send to the client. */
const missing = computed(() => slash.value?.from === 0 && !found.value.length)
const { marked, onKey } = usePicker(() => found.value, use)

/** Loaded before the first / is typed, so the menu is there at once. */
function preload() {
  if (!templates.value) void loadTemplates()
}
function look(event: Event) {
  const field = event.target as HTMLInputElement | HTMLTextAreaElement
  const typed = field.selectionStart === field.selectionEnd ? slashBefore(field.value, field.selectionEnd ?? 0) : undefined
  if (typed?.from !== closedAt) closedAt = undefined
  slash.value = closedAt === undefined ? typed : undefined
}
function onFieldKey(event: KeyboardEvent) {
  if (event.key === 'Escape' && (found.value.length || missing.value)) {
    // Closes the menu only, not the window that the box is in.
    event.stopPropagation()
    closedAt = slash.value?.from
    slash.value = undefined
  } else if (event.key === 'Enter' && missing.value) event.preventDefault()
  else onKey(event)
}
/** From the menu it takes the place of the "/title"; from the window it goes below what is already written. */
async function use(template: Template) {
  const at = slash.value
  const before = at ? text.value.slice(0, at.from) + template.text : [text.value.trim(), template.text].filter(Boolean).join('\n')
  const next = before + (at ? text.value.slice(at.to) : '')
  if (next.length > props.max) return toast(`Too long: this box holds ${props.max} characters.`, 'error')
  text.value = next
  slash.value = undefined
  open.value = false
  void countUse(template.id)
  await nextTick()
  const field = document.getElementById(id) as HTMLInputElement | HTMLTextAreaElement | null
  field?.focus()
  field?.setSelectionRange(before.length, before.length)
}
</script>

<template>
  <div>
    <div class="top"><label class="a-label" :for="id">{{ label }}</label><button type="button" class="a-btn a-btn-sm" title="Or type / in the box" aria-haspopup="dialog" @click="open = true">Templates<kbd class="a-key">/</kbd></button></div>
    <div class="box" @focusin="preload" @input="look" @click="look" @keyup="look" @keydown="onFieldKey" @focusout="slash = undefined">
      <slot :id="id" />
    </div>
    <div v-if="found.length || missing" class="anchor" @mousedown.prevent>
      <TemplateRows v-if="found.length" :id="`${id}-menu`" class="menu" :options="found" :marked="marked" @pick="use" />
      <p v-else class="menu a-muted" role="status">{{ templates ? `No template is called “${slash?.term}”. Press Esc to write it as it is.` : 'Loading…' }}</p>
    </div>
    <TemplatesWindow v-if="open" :box="box" :text="text" @pick="use" @close="open = false" />
  </div>
</template>

<style scoped>
.top { display: flex; align-items: flex-end; justify-content: space-between; gap: 8px; margin-bottom: 4px; }
.top .a-label { margin-bottom: 2px; }
.anchor { position: relative; }
p.menu { margin: 0; padding: 10px 12px; }
.menu { position: absolute; z-index: 5; inset: 4px 0 auto; max-height: 264px; background: var(--a-card); border: 2px solid var(--color-gold); }
</style>
