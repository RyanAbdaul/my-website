<script setup lang="ts">
import { computed, onMounted, ref, useId } from 'vue'
import { deleteTemplate, loadTemplates, saveTemplate, templates, usePicker, type Draft } from '../templates'
import { byUse, matching, type Template } from '../templateSearch'
import { confirm } from '../ui'
import AModal from './AModal.vue'
import TemplateRows from './TemplateRows.vue'

/** Every template: search, pick, write, edit and delete. `text` is what the box holds now, to save it as a new one. */
const props = defineProps<{ box: string; text: string }>()
const emit = defineEmits<{ pick: [template: Template]; close: [] }>()
const id = useId()
const term = ref('')
const busy = ref(false)
/** The template being written; without an id it is a new one. */
const draft = ref<Draft>()
const found = computed(() => matching(byUse(templates.value ?? [], props.box), term.value, true))
const { marked, onKey } = usePicker(() => found.value, (template) => emit('pick', template))
const vFocus = { mounted: (field: HTMLElement) => field.focus() }

onMounted(loadTemplates)

async function save() {
  if (busy.value || !draft.value?.name.trim() || !draft.value.text.trim()) return
  busy.value = true
  if (await saveTemplate(draft.value)) {
    draft.value = undefined
    term.value = ''
  }
  busy.value = false
}
async function remove(template: Template) {
  if (await confirm({ title: `Delete “${template.name}”?`, message: 'Texts you already pasted stay as they are.', confirmLabel: 'Delete', danger: true })) await deleteTemplate(template.id)
}
</script>

<template>
  <AModal :title="draft ? (draft.id ? 'Edit the template' : 'New template') : 'Templates'" width="600px" @close="draft ? (draft = undefined) : emit('close')">
    <form v-if="draft" class="a-stack" @submit.prevent="save">
      <label style="display: block"><span class="a-label">Name</span><input v-model="draft.name" v-focus class="a-input" dir="auto" maxlength="80" placeholder="e.g. A store with 10 products" /></label>
      <label style="display: block"><span class="a-label">Text</span><textarea v-model="draft.text" class="a-textarea" dir="auto" rows="9" maxlength="5000" /></label>
      <div class="a-row"><button class="a-btn a-btn-primary" :disabled="busy || !draft.name.trim() || !draft.text.trim()">Save the template</button><button type="button" class="a-btn a-btn-ghost" @click="draft = undefined">Cancel</button></div>
    </form>
    <template v-else>
      <div class="top">
        <input
          v-model="term" v-focus class="a-input" dir="auto" placeholder="Search…" autocomplete="off" enterkeyhint="go" role="combobox" aria-label="Search the templates" aria-autocomplete="list"
          :aria-expanded="found.length > 0" :aria-controls="id" :aria-activedescendant="found.length ? `${id}-${marked}` : undefined" @keydown="onKey"
        />
        <button type="button" class="a-btn" @click="draft = { box, name: term.trim(), text }">{{ text.trim() ? 'Save my text' : 'New template' }}</button>
      </div>
      <div class="list">
        <TemplateRows v-if="found.length" v-slot="{ template }" :id="id" :options="found" :marked="marked" @pick="emit('pick', $event)">
          <button type="button" class="a-btn a-btn-ghost a-btn-sm" :aria-label="`Edit ${template.name}`" @click="draft = { ...template }">Edit</button>
          <button type="button" class="a-btn a-btn-ghost a-btn-sm a-icon-btn" :aria-label="`Delete ${template.name}`" @click="remove(template)">✕</button>
        </TemplateRows>
        <p v-else-if="!templates" class="a-empty">Loading…</p>
        <p v-else-if="term.trim()" class="a-empty"><b>Nothing found</b>No template has “{{ term.trim() }}” in it.</p>
        <p v-else class="a-empty"><b>No templates yet</b>Save a text once, then paste it into any box.</p>
      </div>
    </template>
  </AModal>
</template>

<style scoped>
.top { display: flex; gap: 8px; margin-bottom: 12px; }
.top .a-input { flex: 1; min-width: 0; width: auto; }
/* Always the same height, so the window doesn't jump while you type. */
.list { height: min(400px, 52svh); display: grid; grid-template-rows: minmax(0, 1fr); }
.list p { margin: 0; }
</style>
