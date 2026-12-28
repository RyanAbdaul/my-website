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
    if (url.pathname.startsWith('/assets/')) return appFile(await env.ASSETS.fetch(request))
    if (request.method === 'GET' && isPreviewBot(request)) return previewPage(request, env)
    return protect(await env.ASSETS.fetch(request))
  },
}

/** No other site may show this one inside a frame, where it could trick the admin into pressing a button they don't see. */
function protect(page) {
  const safe = new Response(page.body, page)
  safe.headers.set('Content-Security-Policy', "frame-ancestors 'none'")
  safe.headers.set('X-Frame-Options', 'DENY')
  safe.headers.set('X-Content-Type-Options', 'nosniff')
  // Video players need to know the site, but nobody needs the private address of a client's project.
  safe.headers.set('Referrer-Policy', 'strict-origin-when-cross-origin')
  return safe
}

/**
 * A built file gets a new name whenever it changes, so browsers may keep it without asking again. During an update a
 * page can ask for a file that isn't there. The answer to that would be index.html, which must never be kept as the file.
 */
function appFile(file) {
  if (file.headers.get('content-type')?.startsWith('text/html')) {
    return new Response('Not found', { status: 404, headers: { 'Cache-Control': 'no-store' } })
  }
  if (!file.ok && file.status !== 304) return file
  const kept = new Response(file.body, file)
  kept.headers.set('Cache-Control', 'public, max-age=31536000, immutable')
  return kept
}
