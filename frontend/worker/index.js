import { isPreviewBot, previewPage } from './share.js'

// Serves the built Vue app, forwards /api/* to the Spring Boot backend on the VPS, and gives
// link-preview bots pages with their own title and picture.
export default {
  async fetch(request, env) {
    const url = new URL(request.url)
    if (url.pathname.startsWith('/api/')) {
      const target = new URL(url.pathname + url.search, env.API_ORIGIN)
      return fetch(new Request(target, request))
    }
    if (request.method === 'GET' && isPreviewBot(request)) return previewPage(request, env)
    return env.ASSETS.fetch(request)
  },
}
