import './assets/main.css'
import './assets/site.css'

import { createApp } from 'vue'

import App from './App.vue'
import { startTracking } from './lib/track'
import router from './router'

const app = createApp(App)

app.use(router)
startTracking(router)

app.mount('#app')
