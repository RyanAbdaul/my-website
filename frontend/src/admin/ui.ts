import { reactive, ref } from 'vue'
import { api } from '@/lib/api'

// ------------------------------------------------------------------ toasts

export type ToastAction = { label: string; run: () => void }
export type Toast = { id: number; kind: 'success' | 'error' | 'info'; message: string; action?: ToastAction }
export const toasts = ref<Toast[]>([])
let nextToast = 1

export function toast(message: string, kind: Toast['kind'] = 'success', action?: ToastAction) {
  const id = nextToast++
  toasts.value.push({ id, kind, message, action })
  setTimeout(() => closeToast(id), kind === 'error' ? 7000 : action ? 9000 : 3500)
}
export function closeToast(id: number) {
  toasts.value = toasts.value.filter((item) => item.id !== id)
}

export type TrashKind = 'course' | 'path' | 'section' | 'unit' | 'lesson' | 'article' | 'short' | 'event' | 'service-request' | 'service-package'
/** Says that something was deleted and offers to bring it back; `after` refreshes the page once it is. */
export function deletedToast(message: string, kind: TrashKind, id: string, after: () => unknown) {
  toast(message, 'success', {
    label: 'Undo',
    run: async () => {
      if (await run(() => api(`/admin/trash/${kind}/${id}/restore`, { method: 'POST' }).then(() => true), 'Restored.')) await after()
    },
  })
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
