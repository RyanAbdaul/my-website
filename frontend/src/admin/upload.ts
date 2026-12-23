import { api } from '@/lib/api'

export type UploadFolder = 'courses' | 'projects' | 'certificates' | 'site' | 'payments' | 'general'

const ACCEPTED = ['image/png', 'image/jpeg', 'image/webp']
const SERVER_LIMIT = 5 * 1024 * 1024

/**
 * Uploads an image picked by the admin and returns its public URL.
 * Large pictures are scaled down and re-encoded in the browser first (keeping transparency),
 * so pages stay fast and uploads stay small.
 */
export async function uploadImage(file: File, folder: UploadFolder, maxDimension = 1600): Promise<string> {
  if (!ACCEPTED.includes(file.type)) throw new Error('Please choose a PNG, JPG or WebP image.')
  const optimized = await shrink(file, maxDimension).catch(() => file)
  if (optimized.size > SERVER_LIMIT) throw new Error('This image is too large even after compressing. Please use a smaller one (max 5 MB).')
  const form = new FormData()
  form.append('file', optimized)
  form.append('folder', folder)
  const { url } = await api<{ url: string }>('/admin/uploads/images', { method: 'POST', body: form })
  return url
}

async function shrink(file: File, maxDimension: number): Promise<File> {
  const bitmap = await createImageBitmap(file)
  const scale = Math.min(1, maxDimension / Math.max(bitmap.width, bitmap.height))
  if (scale === 1 && file.size < 400 * 1024) return file
  const canvas = document.createElement('canvas')
  canvas.width = Math.round(bitmap.width * scale)
  canvas.height = Math.round(bitmap.height * scale)
  canvas.getContext('2d')!.drawImage(bitmap, 0, 0, canvas.width, canvas.height)
  bitmap.close()
  // WebP keeps transparency and is small; browsers that can't encode it fall back to PNG/JPEG.
  let blob = await toBlob(canvas, 'image/webp', 0.86)
  if (blob.type !== 'image/webp') blob = await toBlob(canvas, file.type === 'image/jpeg' ? 'image/jpeg' : 'image/png', 0.88)
  if (blob.size >= file.size && scale === 1) return file
  const extension = blob.type.split('/')[1]
  return new File([blob], file.name.replace(/\.\w+$/, '') + '.' + extension, { type: blob.type })
}

function toBlob(canvas: HTMLCanvasElement, type: string, quality: number) {
  return new Promise<Blob>((resolve, reject) =>
    canvas.toBlob((blob) => (blob ? resolve(blob) : reject(new Error('encode failed'))), type, quality),
  )
}
