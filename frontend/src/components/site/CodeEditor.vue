<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, shallowRef, watch } from 'vue'
import type { EditorView } from '@codemirror/view'
import { t } from '@/lib/i18n'

/**
 * IDE-style code editor (CodeMirror 6, One Dark colours, line numbers, bracket matching, Tab indents).
 * Language packs load on demand so pages without an editor stay light.
 */
const model = defineModel<string>({ default: '' })
/** Whether long lines wrap. With `wrappable`, the bar has a button for it. */
const wrap = defineModel<boolean>('wrap', { default: false })
const props = withDefaults(defineProps<{ language?: string; readonly?: boolean; filename?: string; minHeight?: string; label?: string; wrappable?: boolean }>(), {
  language: 'text',
  readonly: false,
  filename: '',
  minHeight: '220px',
  label: '',
  wrappable: false,
})

const host = ref<HTMLElement>()
const view = shallowRef<EditorView>()
const extensions = { java: 'java', python: 'py', sql: 'sql', javascript: 'js', typescript: 'ts', html: 'html', css: 'css', text: 'txt' } as Record<string, string>

async function languageSupport(language: string) {
  switch (language) {
    case 'java': return (await import('@codemirror/lang-java')).java()
    case 'python': return (await import('@codemirror/lang-python')).python()
    case 'sql': return (await import('@codemirror/lang-sql')).sql()
    case 'javascript': return (await import('@codemirror/lang-javascript')).javascript()
    case 'typescript': return (await import('@codemirror/lang-javascript')).javascript({ typescript: true })
    case 'html': return (await import('@codemirror/lang-html')).html()
    case 'css': return (await import('@codemirror/lang-css')).css()
    default: return []
  }
}

/** Loading takes a moment, so a newer build can start meanwhile: only the newest one may add an editor. */
let newest = 0
async function build() {
  const turn = ++newest
  const [{ basicSetup }, { EditorView: View, keymap }, { EditorState }, { indentWithTab }, { oneDark }, support] = await Promise.all([
    import('codemirror'),
    import('@codemirror/view'),
    import('@codemirror/state'),
    import('@codemirror/commands'),
    import('@codemirror/theme-one-dark'),
    languageSupport(props.language),
  ])
  if (turn !== newest) return
  view.value?.destroy()
  view.value = new View({
    parent: host.value!,
    state: EditorState.create({
      doc: model.value,
      extensions: [
        basicSetup,
        keymap.of([indentWithTab]),
        support,
        EditorState.readOnly.of(props.readonly),
        View.editable.of(!props.readonly),
        wrap.value ? View.lineWrapping : [],
        View.contentAttributes.of({ 'aria-label': props.label || t('Code editor') }),
        View.theme({
          '&': { minHeight: props.minHeight, fontSize: '14px', backgroundColor: '#130929' },
          '.cm-scroller': { fontFamily: 'var(--font-code)', lineHeight: '1.6' },
          '.cm-content': { minHeight: props.minHeight },
          '.cm-gutters': { backgroundColor: '#1c0f3a', borderRight: '3px solid #000' },
        }),
        oneDark, // after our own theme, which wins where both set a value
        View.updateListener.of((update) => {
          if (update.docChanged) model.value = update.state.doc.toString()
        }),
      ],
    }),
  })
}

onMounted(build)
onBeforeUnmount(() => {
  newest++ // a build still loading must not add an editor to a page that is gone
  view.value?.destroy()
})
watch(() => [props.language, props.readonly, wrap.value], build)
// Outside changes (e.g. "reset to starter code") flow into the editor.
watch(model, (value) => {
  const current = view.value?.state.doc.toString()
  if (view.value && current !== value) view.value.dispatch({ changes: { from: 0, to: current!.length, insert: value } })
})
</script>

<template>
  <div class="ide">
    <div class="ide-bar">
      <span class="dots" aria-hidden="true"><i /><i /><i /></span>
      <span class="file">{{ filename || `main.${extensions[language] ?? 'txt'}` }}</span>
      <span class="lang">{{ language.toUpperCase() }}</span>
      <span v-if="readonly" class="ro">{{ t('read-only') }}</span>
      <button v-if="wrappable" type="button" class="wrap" :aria-pressed="wrap" @click="wrap = !wrap">{{ t('Wrap') }}</button>
      <slot name="actions" />
    </div>
    <div ref="host" class="ide-body" />
  </div>
</template>

<style scoped>
.ide { margin: 4px; min-width: 0; background: var(--color-well); box-shadow: var(--outline); text-align: left; direction: ltr; }
.ide-bar { display: flex; align-items: center; gap: 12px; padding: 7px 12px 9px; background: var(--color-tertiary); border-bottom: 4px solid var(--color-line); font-family: var(--font-pixel); font-size: 1.2rem; font-weight: 450; line-height: 1; color: #d9c9f5; }
.dots { display: inline-flex; gap: 6px; }
.dots i { width: 9px; height: 9px; background: #ff6b6b; }
.dots i:nth-child(2) { background: var(--color-gold); }
.dots i:nth-child(3) { background: var(--color-ok); }
.file { color: #fff; }
.lang { margin-left: auto; color: #a9dcff; }
.wrap { margin: -4px 0; padding: 4px 8px 6px; border: 0; background: transparent; color: inherit; font: inherit; }
.wrap[aria-pressed='true'] { background: var(--color-gold); color: #000; }
.ide-body :deep(.cm-editor) { outline: none; }
.ide:has(.cm-focused) { --line-color: var(--color-gold); }
</style>
