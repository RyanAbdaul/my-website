import { authToken } from './auth'
import { t } from './i18n'

/** Downloads a file that needs the signed-in user's token (private lesson resources). */
export async function downloadWithAuth(url: string, fileName: string) {
  const response = await fetch(url, { headers: { Authorization: `Bearer ${authToken.value}` } })
  if (!response.ok) throw new Error(t('The file could not be downloaded.'))
  saveFile(await response.blob(), fileName)
}

export function saveFile(file: Blob, fileName: string) {
  const blobUrl = URL.createObjectURL(file)
  const link = document.createElement('a')
  link.href = blobUrl
  link.download = fileName
  link.click()
  setTimeout(() => URL.revokeObjectURL(blobUrl), 10_000)
}

export function fileSize(bytes: number | null | undefined) {
  if (!bytes) return ''
  if (bytes < 1024 * 1024) return `${Math.max(1, Math.round(bytes / 1024))} KB`
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}
