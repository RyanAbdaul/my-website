<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api } from '@/lib/api'
import AModal from '../components/AModal.vue'
import { formatDate } from '../format'
import type { Certificate, Project, WorkExperience } from '../types'
import ImageUpload from '../components/ImageUpload.vue'
import { confirm, run, toast } from '../ui'

type Kind = 'projects' | 'work-experiences' | 'certificates'
const tab = ref<Kind>('projects')
const projects = ref<Project[]>([])
const experiences = ref<WorkExperience[]>([])
const certificates = ref<Certificate[]>([])
const editing = ref<{ kind: Kind; id: string | null; form: Record<string, string> } | null>(null)

const labels: Record<Kind, string> = { projects: 'Project', 'work-experiences': 'Experience', certificates: 'Certificate' }

async function load() {
  await run(async () => {
    ;[projects.value, experiences.value, certificates.value] = await Promise.all([
      api<Project[]>('/projects'),
      api<WorkExperience[]>('/work-experiences'),
      api<Certificate[]>('/certificates'),
    ])
  })
}
onMounted(load)

function open(kind: Kind, item?: Project | WorkExperience | Certificate) {
  const v = (item ?? {}) as Record<string, unknown>
  const str = (key: string) => (v[key] == null ? '' : String(v[key]))
  const forms: Record<Kind, Record<string, string>> = {
    projects: { title: str('title'), description: str('description'), projectUrl: str('projectUrl'), repoUrl: str('repoUrl'), technologies: Array.isArray(v.technologies) ? (v.technologies as string[]).join(', ') : '', imagePath: str('imagePath'), displayOrder: str('displayOrder') || '0' },
    'work-experiences': {
      company: str('company'), role: str('role'), startDate: str('startDate'), endDate: str('endDate'), summary: str('summary'),
      highlights: Array.isArray(v.highlights) ? (v.highlights as string[]).join('\n') : '', displayOrder: str('displayOrder') || '0',
    },
    certificates: { title: str('title'), issuer: str('issuer'), issuedDate: str('issuedDate'), imagePath: str('imagePath'), displayOrder: str('displayOrder') || '0' },
  }
  editing.value = { kind, id: (v.id as string) ?? null, form: forms[kind] }
}

function body(kind: Kind, f: Record<string, string>) {
  const blank = (value: string | undefined) => (value?.trim() ? value.trim() : null)
  const order = Number(f.displayOrder) || 0
  if (kind === 'projects') return { title: f.title, description: blank(f.description), projectUrl: blank(f.projectUrl), repoUrl: blank(f.repoUrl), technologies: (f.technologies ?? '').split(',').map((name) => name.trim()).filter(Boolean), imagePath: blank(f.imagePath), displayOrder: order }
  if (kind === 'certificates') return { title: f.title, issuer: blank(f.issuer), issuedDate: blank(f.issuedDate), imagePath: f.imagePath, displayOrder: order }
  return {
    company: f.company, role: f.role, startDate: f.startDate, endDate: blank(f.endDate), summary: f.summary,
    highlights: (f.highlights ?? '').split('\n').map((line) => line.replace(/^[•\-*]\s*/, '').trim()).filter(Boolean), displayOrder: order,
  }
}

async function save() {
  const item = editing.value
  if (!item) return
  const missingImage = fields[item.kind].find((field) => field.type === 'image' && field.required && !item.form[field.key])
  if (missingImage) return void toast(`Please upload the ${missingImage.label.toLowerCase()}.`, 'error')
  if (item.kind === 'projects' && !item.form.projectUrl?.trim() && !item.form.repoUrl?.trim()) return void toast('Add a live link, a code link, or both.', 'error')
  const path = item.id ? `/admin/${item.kind}/${item.id}` : `/admin/${item.kind}`
  const ok = await run(() => api(path, { method: item.id ? 'PUT' : 'POST', body: JSON.stringify(body(item.kind, item.form)) }).then(() => true), `${labels[item.kind]} saved.`)
  if (ok) {
    editing.value = null
    await load()
  }
}
async function remove(kind: Kind, id: string, name: string) {
  if (!(await confirm({ title: `Delete “${name}”?`, confirmLabel: 'Delete', danger: true }))) return
  await run(() => api(`/admin/${kind}/${id}`, { method: 'DELETE' }), 'Deleted.')
  await load()
}

const fields: Record<Kind, { key: string; label: string; type?: string; required?: boolean; area?: boolean; hint?: string; placeholder?: string }[]> = {
  projects: [
    { key: 'title', label: 'Title', required: true },
    { key: 'projectUrl', label: 'Live site link', type: 'url', placeholder: 'https://…', hint: 'Where people can try it. Leave empty if it isn’t online.' },
    { key: 'repoUrl', label: 'Code link', type: 'url', placeholder: 'https://github.com/…', hint: 'The repository. You need at least one of the two links.' },
    { key: 'description', label: 'Description', area: true, hint: 'What it does and what you built, in one or two sentences.' },
    { key: 'technologies', label: 'Technologies', placeholder: 'Java, Spring Boot, PostgreSQL', hint: 'Separate them with commas.' },
    { key: 'imagePath', label: 'Image', type: 'image' },
    { key: 'displayOrder', label: 'Order (lower shows first)', type: 'number', hint: 'The first project gets the big spot on the About page.' },
  ],
  'work-experiences': [
    { key: 'company', label: 'Company', required: true },
    { key: 'role', label: 'Role', required: true },
    { key: 'startDate', label: 'Start date', type: 'date', required: true },
    { key: 'endDate', label: 'End date', type: 'date', hint: 'Leave empty if this is your current job.' },
    { key: 'summary', label: 'Summary', area: true, required: true },
    { key: 'highlights', label: 'Highlights — one per line', area: true },
    { key: 'displayOrder', label: 'Order', type: 'number' },
  ],
  certificates: [
    { key: 'title', label: 'Title', required: true },
    { key: 'issuer', label: 'Issuer' },
    { key: 'issuedDate', label: 'Issued', type: 'date' },
    { key: 'imagePath', label: 'Certificate image', type: 'image', required: true },
    { key: 'displayOrder', label: 'Order', type: 'number' },
  ],
}
</script>

<template>
  <div class="a-page">
    <div class="a-page-head">
      <div><h1>Portfolio</h1><p>What visitors see on your about page.</p></div>
      <button class="a-btn a-btn-primary" @click="open(tab)">+ Add {{ labels[tab].toLowerCase() }}</button>
    </div>
    <div class="a-tabs" style="margin-bottom: 14px">
      <button class="a-tab" :aria-selected="tab === 'projects'" @click="tab = 'projects'">Projects <span class="a-muted">{{ projects.length }}</span></button>
      <button class="a-tab" :aria-selected="tab === 'work-experiences'" @click="tab = 'work-experiences'">Experience <span class="a-muted">{{ experiences.length }}</span></button>
      <button class="a-tab" :aria-selected="tab === 'certificates'" @click="tab = 'certificates'">Certificates <span class="a-muted">{{ certificates.length }}</span></button>
    </div>

    <section class="a-card">
      <template v-if="tab === 'projects'">
        <div v-if="!projects.length" class="a-empty"><b>No projects</b></div>
        <div v-for="item in projects" :key="item.id" class="line">
          <div><b>{{ item.title }}</b><div class="a-small a-muted">{{ [item.projectUrl, item.repoUrl].filter(Boolean).join(' · ') }}</div></div>
          <button class="a-btn a-btn-ghost a-btn-sm" @click="open('projects', item)">Edit</button>
          <button class="a-btn a-btn-ghost a-btn-sm" @click="remove('projects', item.id, item.title)">Delete</button>
        </div>
      </template>
      <template v-else-if="tab === 'work-experiences'">
        <div v-if="!experiences.length" class="a-empty"><b>No experience entries</b></div>
        <div v-for="item in experiences" :key="item.id" class="line">
          <div><b>{{ item.role }}</b> · {{ item.company }}<div class="a-small a-muted">{{ formatDate(item.startDate) }} – {{ item.endDate ? formatDate(item.endDate) : 'Present' }}</div></div>
          <button class="a-btn a-btn-ghost a-btn-sm" @click="open('work-experiences', item)">Edit</button>
          <button class="a-btn a-btn-ghost a-btn-sm" @click="remove('work-experiences', item.id, item.role)">Delete</button>
        </div>
      </template>
      <template v-else>
        <div v-if="!certificates.length" class="a-empty"><b>No certificates</b></div>
        <div v-for="item in certificates" :key="item.id" class="line">
          <div><b>{{ item.title }}</b><div class="a-small a-muted">{{ item.issuer }} {{ item.issuedDate ? '· ' + formatDate(item.issuedDate) : '' }}</div></div>
          <button class="a-btn a-btn-ghost a-btn-sm" @click="open('certificates', item)">Edit</button>
          <button class="a-btn a-btn-ghost a-btn-sm" @click="remove('certificates', item.id, item.title)">Delete</button>
        </div>
      </template>
    </section>

    <AModal v-if="editing" :title="`${editing.id ? 'Edit' : 'Add'} ${labels[editing.kind].toLowerCase()}`" width="600px" @close="editing = null">
      <form id="portfolio-form" @submit.prevent="save">
        <div v-for="field in fields[editing.kind]" :key="field.key" class="a-field">
          <ImageUpload v-if="field.type === 'image'" v-model="editing.form[field.key]" :folder="editing.kind === 'projects' ? 'projects' : 'certificates'" :label="field.label" :aspect="editing.kind === 'projects' ? '16 / 9' : '1.55'" :removable="!field.required" />
          <template v-else>
          <label class="a-label" :for="`pf-${field.key}`">{{ field.label }}</label>
          <textarea v-if="field.area" :id="`pf-${field.key}`" v-model="editing.form[field.key]" class="a-textarea" :required="field.required" />
          <input v-else :id="`pf-${field.key}`" v-model="editing.form[field.key]" class="a-input" :type="field.type ?? 'text'" :placeholder="field.placeholder" :required="field.required" />
          </template>
          <p v-if="field.hint" class="a-hint">{{ field.hint }}</p>
        </div>
      </form>
      <template #footer>
        <button class="a-btn" @click="editing = null">Cancel</button>
        <button class="a-btn a-btn-primary" form="portfolio-form">Save</button>
      </template>
    </AModal>
  </div>
</template>

<style scoped>
.line { display: flex; align-items: center; gap: 8px; padding: 12px 18px; border-bottom: 1px solid var(--a-border); }
.line > :first-child { flex: 1; min-width: 0; }
.line > :first-child .a-small { overflow-wrap: anywhere; }
.line:last-child { border-bottom: 0; }
</style>
