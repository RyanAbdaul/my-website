/// <reference types="vite/client" />

interface Window {
  /** Defined in index.html, so that it works even when the app's own files are missing. */
  reloadForUpdate?: (path?: string) => boolean
}
