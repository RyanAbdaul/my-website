import { computed, ref, watch } from 'vue'
import { api } from '@/lib/api'
import type { Template } from './templateSearch'
import { run } from './ui'

/** Shared by every box on the page. Undefined until the first one is used. */
export const templates = ref<Template[]>()

async function change(success: string | undefined, path = '', method = 'GET', body?: object) {
  const all = await run(() => api<Template[]>(`/admin/client-templates${path}`, { method, body: body && JSON.stringify(body) }), success)
  if (all) templates.value = all
  return !!all
}
export const loadTemplates = () => change(undefined)
export type Draft = Pick<Template, 'box' | 'name' | 'text'> & { id?: string }
export const saveTemplate = ({ id, box, name, text }: Draft) => (id ? change('Template saved.', `/${id}`, 'PUT', { box, name, text }) : change('Saved. Type / and its name to use it.', '', 'POST', { box, name, text }))
export const deleteTemplate = (id: string) => change('Template deleted.', `/${id}`, 'DELETE')
/** Only for the order of the list, so a failure is nothing to bother you with. */
export const countUse = (id: string) => api<Template[]>(`/admin/client-templates/${id}/use`, { method: 'POST' }).then((all) => void (templates.value = all), () => {})

/** The arrows mark a template and Enter picks it. The first one is marked whenever the list changes. */
export function usePicker(options: () => Template[], pick: (template: Template) => void) {
  const marked = ref(0)
  watch(() => options().map(({ id }) => id).join(), () => (marked.value = 0))
  const current = computed(() => options()[marked.value])
  function onKey(event: KeyboardEvent) {
    const count = options().length
    if (event.isComposing || !count) return
    if (event.key === 'Enter' && current.value) pick(current.value)
    else if (event.key === 'ArrowDown' || event.key === 'ArrowUp') marked.value = (marked.value + (event.key === 'ArrowDown' ? 1 : -1) + count) % count
    else return
    event.preventDefault()
  }
  return { marked, current, onKey }
}
