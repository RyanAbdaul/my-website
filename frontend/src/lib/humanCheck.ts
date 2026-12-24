import { computed, ref } from 'vue'
import { api } from './api'
import { t } from './i18n'
import type HumanCheck from '@/components/site/HumanCheck.vue'

type AuthOptions = { passwordReset: boolean; humanCheckKey?: string | null }

/** Everything a sign-in form needs for the "I'm not a robot" box. The server decides whether there is one. */
export function useHumanCheck() {
  const options = ref<AuthOptions>()
  const siteKey = computed(() => options.value?.humanCheckKey ?? null)
  const answer = ref('')
  const box = ref<InstanceType<typeof HumanCheck> | null>(null)

  const load = async () => (options.value = await api<AuthOptions>('/auth/options').catch(() => options.value))

  /** Sends a form with the answer. An answer works once, so the box starts again when the server says no. */
  async function send<T>(path: string, body: object): Promise<T> {
    if (!options.value) await load()
    if (siteKey.value && !answer.value) throw new Error(t('Please confirm that you\'re not a robot, then try again.'))
    try {
      return await api<T>(path, { method: 'POST', body: JSON.stringify(body), headers: answer.value ? { 'X-Human-Check': answer.value } : {} })
    } catch (reason) {
      box.value?.again()
      throw reason
    }
  }
  return { options, siteKey, answer, box, load, send }
}
