import './assets/main.css'
import './assets/site.css'

import { createApp } from 'vue'

import App from './App.vue'
import { languageReady } from './lib/i18n'
import { startTracking } from './lib/track'
import router from './router'

function start() {
  const app = createApp(App)

  app.use(router)
  startTracking(router)

  app.mount('#app')
}

// Without its Arabic file (gone after an update) the page loads again. When that doesn't help, English beats an empty page.
languageReady.then(start, () => window.reloadForUpdate?.() || start())
