<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { api } from '@/lib/api'
import type { ContentText } from '../types'
import { run } from '../ui'

const texts = ref<ContentText[]>()
const show = ref<'MISSING' | 'DONE'>('MISSING')
const kind = ref('')
const query = ref('')
/** What you typed, by original text. */
const drafts = reactive<Record<string, string>>({})
const saving = ref('')
/** Saved just now: stays in the list until you leave, so nothing jumps while you work. */
const fresh = reactive(new Set<string>())

onMounted(async () => (texts.value = await run(() => api<ContentText[]>('/admin/translations'))))
const missing = computed(() => texts.value?.filter((item) => item.translation == null).length ?? 0)
const kinds = computed(() => [...new Set(texts.value?.map((item) => item.kind))])
const shown = computed(() => (texts.value ?? []).filter((item) =>
  (show.value === 'MISSING' ? item.translation == null || fresh.has(item.text) : item.translation != null)
  && (!kind.value || item.kind === kind.value)
  && (!query.value.trim() || `${item.text} ${item.translation ?? ''}`.toLowerCase().includes(query.value.trim().toLowerCase()))))
const value = (item: ContentText) => drafts[item.text] ?? item.translation ?? ''
const changed = (item: ContentText) => value(item).trim() !== (item.translation ?? '')

async function save(item: ContentText) {
  const translation = value(item).trim()
  saving.value = item.text
  const saved = await run(() => api('/admin/translations', { method: 'PUT', body: JSON.stringify({ text: item.text, translation }) }).then(() => true), translation ? 'Saved. Visitors see it now.' : 'Removed.')
  saving.value = ''
  if (!saved) return
  item.translation = translation || null
  fresh.add(item.text)
  delete drafts[item.text]
}
</script>

<template>
  <div class="a-page">
    <div class="a-page-head">
      <div>
        <h1>Translations</h1>
        <p>Your courses, lessons, articles and the rest, in the other language. If you change a text later, it comes back here as missing.</p>
      </div>
    </div>
    <div class="a-row" style="margin-bottom: 14px">
      <div class="a-tabs" role="tablist">
        <button class="a-tab" role="tab" :aria-selected="show === 'MISSING'" @click="show = 'MISSING'">Missing <span v-if="missing" class="a-count">{{ missing }}</span></button>
        <button class="a-tab" role="tab" :aria-selected="show === 'DONE'" @click="show = 'DONE'">Translated</button>
      </div>
      <select v-model="kind" class="a-select kind" aria-label="Kind"><option value="">Everything</option><option v-for="name in kinds" :key="name" :value="name">{{ name }}</option></select>
      <input v-model="query" class="a-input search" type="search" placeholder="Search…" />
    </div>
    <div v-if="!texts" class="a-skeleton" style="height: 240px" />
    <div v-else-if="!shown.length" class="a-card a-empty"><b>{{ show === 'MISSING' ? 'Everything is translated' : 'Nothing here' }}</b>{{ show === 'MISSING' ? 'New courses, lessons and articles show up here by themselves.' : 'Try another kind or search.' }}</div>
    <section v-else class="a-card">
      <form v-for="item in shown" :key="item.text" class="text" @submit.prevent="save(item)">
        <div><span class="a-badge">{{ item.kind }}</span><p :dir="item.to === 'ar' ? 'ltr' : 'rtl'" :class="{ long: item.text.length > 600 }">{{ item.text }}</p></div>
        <div>
          <textarea :value="value(item)" class="a-textarea" :class="{ short: item.text.length < 90, tall: item.text.length > 600 }" :dir="item.to === 'ar' ? 'rtl' : 'ltr'" :aria-label="`${item.to === 'ar' ? 'Arabic' : 'English'} for: ${item.text.slice(0, 60)}`" :placeholder="item.to === 'ar' ? 'بالعربي' : 'In English'" @input="drafts[item.text] = ($event.target as HTMLTextAreaElement).value" />
          <button v-if="changed(item)" class="a-btn a-btn-primary a-btn-sm" :disabled="saving === item.text">Save</button>
          <span v-else-if="fresh.has(item.text) && item.translation" class="a-small" style="color: var(--a-ok)">✓ Saved</span>
        </div>
      </form>
    </section>
  </div>
</template>

<style scoped>
.kind { width: 160px; }
.search { width: 240px; }
.text { display: grid; grid-template-columns: 1fr 1fr; gap: 18px; padding: 14px 18px; border-bottom: 1px solid var(--a-border); }
.text:last-child { border-bottom: 0; }
.text > div { min-width: 0; display: grid; gap: 8px; align-content: start; justify-items: start; }
.text p { margin: 0; width: 100%; white-space: pre-wrap; overflow-wrap: anywhere; line-height: 1.6; }
.text p.long { max-height: 420px; overflow-y: auto; }
.a-textarea.short { min-height: 46px; }
.a-textarea.tall { min-height: 420px; }
@media (max-width: 760px) { .text { grid-template-columns: 1fr; gap: 10px; padding-inline: 14px; } .search, .kind { width: 100%; } }
</style>
