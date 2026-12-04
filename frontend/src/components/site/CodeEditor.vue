<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, shallowRef, watch } from 'vue'
import type { EditorView } from '@codemirror/view'

/**
 * IDE-style code editor (CodeMirror 6, One Dark colours, line numbers, bracket matching, Tab indents).
 * Language packs load on demand so pages without an editor stay light.
 */
const model = defineModel<string>({ default: '' })
const props = withDefaults(defineProps<{ language?: string; readonly?: boolean; filename?: string; minHeight?: string; label?: string }>(), {
  language: 'text',
  readonly: false,
  filename: '',
  minHeight: '220px',
  label: 'Code editor',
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

async function build() {
  const [{ basicSetup }, { EditorView: View, keymap }, { EditorState }, { indentWithTab }, { oneDark }] = await Promise.all([
    import('codemirror'),
    import('@codemirror/view'),
    import('@codemirror/state'),
    import('@codemirror/commands'),
    import('@codemirror/theme-one-dark'),
  ])
  view.value?.destroy()
  view.value = new View({
    parent: host.value!,
    state: EditorState.create({
      doc: model.value,
      extensions: [
        basicSetup,
        keymap.of([indentWithTab]),
        oneDark,
        await languageSupport(props.language),
        EditorState.readOnly.of(props.readonly),
        View.editable.of(!props.readonly),
        View.contentAttributes.of({ 'aria-label': props.label }),
        View.theme({
          '&': { minHeight: props.minHeight, fontSize: '14px', backgroundColor: '#1e2127' },
          '.cm-scroller': { fontFamily: "'JetBrains Mono', 'Fira Code', ui-monospace, Menlo, monospace", lineHeight: '1.6' },
          '.cm-content': { minHeight: props.minHeight },
          '.cm-gutters': { backgroundColor: '#1a1d23', borderRight: '1px solid #2c313a' },
        }),
        View.updateListener.of((update) => {
          if (update.docChanged) model.value = update.state.doc.toString()
        }),
      ],
    }),
  })
}

onMounted(build)
onBeforeUnmount(() => view.value?.destroy())
watch(() => [props.language, props.readonly], build)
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
      <span v-if="readonly" class="ro">read-only</span>
      <slot name="actions" />
    </div>
    <div ref="host" class="ide-body" />
  </div>
</template>

<style scoped>
.ide { border-radius: 12px; overflow: hidden; border: 1px solid #2c313a; background: #1e2127; box-shadow: 0 18px 40px -20px rgb(0 0 0 / 80%); text-align: left; }
.ide-bar { display: flex; align-items: center; gap: 10px; padding: 8px 12px; background: #21252b; border-bottom: 1px solid #181a1f; font: 12px ui-monospace, Menlo, monospace; color: #9da5b4; }
.dots { display: inline-flex; gap: 6px; }
.dots i { width: 11px; height: 11px; border-radius: 50%; background: #ff5f56; }
.dots i:nth-child(2) { background: #ffbd2e; }
.dots i:nth-child(3) { background: #27c93f; }
.file { color: #d7dae0; padding: 2px 8px; border-radius: 6px; background: #282c34; }
.lang { margin-left: auto; color: #61afef; }
.ro { color: #e5c07b; }
.ide-body :deep(.cm-editor) { outline: none; }
.ide-body :deep(.cm-editor.cm-focused) { outline: none; }
</style>
