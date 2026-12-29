import { fileURLToPath, URL } from 'node:url'

import { defineConfig, type Plugin } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'
import tailwindcss from '@tailwindcss/vite'
import { fakePaths } from './dev/fakePaths'

/**
 * The Arabic texts are a file of their own (see src/lib/i18n.ts). Most visitors need it, so the page asks for it at once
 * instead of finding out when the app runs. Visitors who picked English skip it.
 */
function arabicEarly(): Plugin {
  return {
    name: 'arabic-early',
    transformIndexHtml: {
      order: 'post',
      handler(_html, { bundle }) {
        if (!bundle) return // The dev server
        const file = Object.values(bundle).find((built) => built.type === 'chunk' && built.name === 'ar')
        if (!file) throw new Error('The Arabic texts are no longer a file of their own.')
        const children = `(function(){try{if(localStorage.getItem('site-language')==='en')return}catch(e){}var l=document.createElement('link');l.rel='modulepreload';l.crossOrigin='';l.href='/${file.fileName}';document.head.appendChild(l)})()`
        return [{ tag: 'script', injectTo: 'head', children }]
      },
    },
  }
}

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    tailwindcss(),
    vueDevTools(),
    arabicEarly(),
    ...(process.env.FAKE_PATHS ? [fakePaths()] : []),
  ],
  build: {
    // Small files are put inside the CSS, but a font is only needed for its own letters.
    assetsInlineLimit: (file) => (file.endsWith('.woff2') ? false : undefined),
  },
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
