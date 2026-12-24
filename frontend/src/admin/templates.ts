import { ref } from 'vue'
import { api } from '@/lib/api'
import { run } from './ui'

/** Texts to paste into the boxes of a client's project. `box` is where one was written; every box offers all of them. */
export type Template = { id: string; box: string; name: string; text: string }

/** Shared by every box on the page. Undefined until the first one is opened. */
export const templates = ref<Template[]>()

async function change(success: string | undefined, path = '', method = 'GET', body?: object) {
  const all = await run(() => api<Template[]>(`/admin/client-templates${path}`, { method, body: body && JSON.stringify(body) }), success)
  if (all) templates.value = all
  return !!all
}
export const loadTemplates = () => change(undefined)
export const saveTemplate = ({ id, ...template }: Omit<Template, 'id'> & { id?: string }) => (id ? change('Template saved.', `/${id}`, 'PUT', template) : change('Saved. It is one tap away next time.', '', 'POST', template))
export const deleteTemplate = (id: string) => change('Template deleted.', `/${id}`, 'DELETE')
