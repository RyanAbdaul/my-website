import { authToken } from './auth'
import { contentLanguage, t } from './i18n'
import { isGatewayError, suspectDown } from './siteStatus'
import { visitId } from './track'

export class ApiError extends Error {
  constructor(public readonly status: number, message: string) {
    super(message)
  }
}

const apiBaseUrl = '/api'

async function errorMessage(response: Response, signedIn: boolean) {
  // A sign-in ends after a day, or with a new password. Whatever is typed on the page stays.
  if (response.status === 401 && signedIn) return t('Your sign-in has ended. Log in again in this tab, then try once more.')
  try {
    const body: unknown = await response.json()
    if (body && typeof body === 'object') {
      // The server's own words. An answer with a `path` is the framework's, where `error` is only the name of the status.
      const { error, message, path } = body as Record<string, unknown>
      const words = path ? null : error ?? message
      if (typeof words === 'string' && words.trim()) return t(words)
    }
    return t('The request could not be completed.')
  } catch {
    return t('The request could not be completed.')
  }
}

export async function api<T>(path: string, options: RequestInit = {}): Promise<T> {
  const headers = new Headers(options.headers)
  headers.set('Accept-Language', contentLanguage.value)
  headers.set('X-Visit', visitId)
  if (authToken.value) headers.set('Authorization', `Bearer ${authToken.value}`)
  if (options.body && !(options.body instanceof FormData) && !headers.has('Content-Type')) headers.set('Content-Type', 'application/json')

  const response = await fetch(`${apiBaseUrl}${path}`, { ...options, headers })
  if (!response.ok) {
    // Closed by the admin, or the server is being updated: the page for that comes by itself.
    if (isGatewayError(response.status)) void suspectDown()
    throw new ApiError(response.status, await errorMessage(response, headers.has('Authorization')))
  }
  if (response.status === 204) return undefined as T

  const body = await response.text()
  return (body ? JSON.parse(body) : undefined) as T
}
