import { isPreviewBot, previewPage } from './share.js'

// Serves the built Vue app, forwards /api/* to the Spring Boot backend on the VPS, and gives
// link-preview bots pages with their own title and picture.
export default {
  async fetch(request, env) {
    const url = new URL(request.url)
    if (url.pathname.startsWith('/api/')) {
      const target = new URL(url.pathname + url.search, env.API_ORIGIN)
      const forwarded = new Request(target, request)
      // For the admin's log. Always written here, so a visitor can't make one up through the site.
      forwarded.headers.set('X-Visitor-Address', request.headers.get('CF-Connecting-IP') ?? '')
      try {
        return await fetch(forwarded)
      } catch {
        // The server doesn't answer; the site shows its "back in a minute" page.
        return Response.json({ error: 'The site is being updated. Please try again in a minute.' }, { status: 502 })
      }
    }
    if (request.method === 'GET' && isPreviewBot(request)) return previewPage(request, env)
    return env.ASSETS.fetch(request)
  },
}
