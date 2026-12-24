<script setup lang="ts">
import { computed, ref, useId } from 'vue'
import { deleteTemplate, loadTemplates, saveTemplate, templates, type Template } from '../templates'
import { confirm, toast } from '../ui'

/** A label, a Templates button and the text box itself (in the slot). A template goes in with one tap. */
const text = defineModel<string>({ required: true })
const props = defineProps<{ label: string; box: string; max: number }>()
const id = useId()
const open = ref(false)
const busy = ref(false)
/** The template being written; without an id it is a new one. */
const draft = ref<{ id?: string; box: string; name: string; text: string }>()
/** The ones written for this box come first. */
const sorted = computed(() => [...(templates.value ?? [])].sort((a, b) => Number(b.box === props.box) - Number(a.box === props.box)))

function toggle() {
  open.value = !open.value
  draft.value = undefined
  if (open.value) void loadTemplates()
}
function use(template: Template) {
  const next = [text.value.trim(), template.text].filter(Boolean).join('\n')
  if (next.length > props.max) return toast(`Too long: this box holds ${props.max} characters.`, 'error')
  text.value = next
  open.value = false
}
async function save() {
  if (busy.value || !draft.value?.name.trim() || !draft.value.text.trim()) return
  busy.value = true
  if (await saveTemplate(draft.value)) draft.value = undefined
  busy.value = false
}
async function remove(template: Template) {
  if (!(await confirm({ title: `Delete “${template.name}”?`, message: 'Texts you already pasted stay as they are.', confirmLabel: 'Delete', danger: true }))) return
  await deleteTemplate(template.id)
}
</script>

<template>
  <div>
    <div class="top"><label class="a-label" :for="id">{{ label }}</label><button type="button" class="a-btn a-btn-sm" :aria-expanded="open" @click="toggle">Templates</button></div>
    <div v-if="open" class="panel">
      <div v-if="draft" class="a-stack">
        <label><span class="a-label">Name</span><input v-model="draft.name" class="a-input" dir="auto" maxlength="80" placeholder="e.g. A store with 10 products" @keydown.enter.prevent="save" /></label>
        <label style="display: block"><span class="a-label">Text</span><textarea v-model="draft.text" class="a-textarea" dir="auto" maxlength="5000" /></label>
        <div class="a-row"><button type="button" class="a-btn a-btn-primary a-btn-sm" :disabled="busy || !draft.name.trim() || !draft.text.trim()" @click="save">Save the template</button><button type="button" class="a-btn a-btn-ghost a-btn-sm" @click="draft = undefined">Cancel</button></div>
      </div>
      <template v-else>
        <p v-if="!templates" class="a-muted a-small">Loading…</p>
        <p v-else-if="!sorted.length" class="a-muted a-small">No templates yet. Save a text once, and paste it into any box with one tap.</p>
        <ul v-else>
          <li v-for="template in sorted" :key="template.id">
            <button type="button" class="use" @click="use(template)"><b dir="auto">{{ template.name }}</b><small class="a-muted" dir="auto">{{ template.text }}</small></button>
            <button type="button" class="a-btn a-btn-ghost a-btn-sm" :aria-label="`Edit ${template.name}`" @click="draft = { ...template }">Edit</button>
            <button type="button" class="a-btn a-btn-ghost a-btn-sm a-icon-btn" :aria-label="`Delete ${template.name}`" @click="remove(template)">✕</button>
          </li>
        </ul>
        <button type="button" class="a-btn a-btn-sm" @click="draft = { box, name: '', text }">{{ text.trim() ? 'Save my text as a template' : 'New template' }}</button>
      </template>
    </div>
    <slot :id="id" />
  </div>
</template>

<style scoped>
.top { display: flex; align-items: flex-end; justify-content: space-between; gap: 8px; margin-bottom: 4px; }
.top .a-label { margin-bottom: 2px; }
.panel { margin-bottom: 8px; padding: 10px; background: var(--a-raised); }
.panel p { margin: 0 0 10px; }
ul { list-style: none; margin: 0 0 10px; padding: 0; max-height: 260px; overflow-y: auto; }
li { display: flex; align-items: center; gap: 2px; border-bottom: 1px solid var(--a-border); }
.use { flex: 1; min-width: 0; display: grid; gap: 2px; padding: 8px 6px; border: 0; background: none; color: inherit; font: inherit; text-align: start; cursor: var(--cursor-pointer); }
.use:hover b { color: var(--color-gold); }
.use :is(b, small) { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
</style>
