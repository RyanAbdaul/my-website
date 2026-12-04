import { reactive, ref } from 'vue'

// ------------------------------------------------------------------ toasts

export type Toast = { id: number; kind: 'success' | 'error' | 'info'; message: string }
export const toasts = ref<Toast[]>([])
let nextToast = 1

export function toast(message: string, kind: Toast['kind'] = 'success') {
  const id = nextToast++
  toasts.value.push({ id, kind, message })
  setTimeout(() => (toasts.value = toasts.value.filter((item) => item.id !== id)), kind === 'error' ? 7000 : 3500)
}

export function errorMessage(reason: unknown) {
  return reason instanceof Error ? reason.message : 'Something went wrong.'
}

/** Runs an action, shows a success toast or the server's error message. Returns the result or undefined. */
export async function run<T>(action: () => Promise<T>, success?: string): Promise<T | undefined> {
  try {
    const result = await action()
    if (success) toast(success)
    return result
  } catch (reason) {
    toast(errorMessage(reason), 'error')
    return undefined
  }
}

// ------------------------------------------------------------------ confirm dialog

type ConfirmRequest = {
  title: string
  message?: string
  confirmLabel?: string
  danger?: boolean
  /** When set, the user must type this text to enable the confirm button. */
  typeToConfirm?: string
  resolve: (value: boolean) => void
}
export const confirmState = reactive<{ current: ConfirmRequest | null }>({ current: null })

export function confirm(options: Omit<ConfirmRequest, 'resolve'>) {
  return new Promise<boolean>((resolve) => {
    confirmState.current = { ...options, resolve }
  })
}

export async function copy(text: string, label = 'Copied') {
  try {
    await navigator.clipboard.writeText(text)
    toast(`${label}: ${text}`, 'info')
  } catch {
    toast('Could not copy — select and copy it manually.', 'error')
  }
}
