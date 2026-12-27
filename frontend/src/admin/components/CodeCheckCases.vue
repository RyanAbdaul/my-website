<script setup lang="ts">
import type { CheckCase } from '../types'

/** What went in, what was expected and what came out, the worst first. Runs that are fully right stay closed. */
defineProps<{ cases: CheckCase[]; expectedOnly?: boolean }>()

const right = (one: CheckCase) => one.lines.filter((line) => line.result !== 'FAILED').length
type Line = CheckCase['lines'][number]
const ORDER = { FAILED: 0, PASSED_LOOSELY: 1, PASSED: 2 }
const worstFirst = (one: CheckCase) => [...one.lines].sort((a, b) => ORDER[a.result] - ORDER[b.result])
const exact = (line: Line) => line.result === 'PASSED' && line.expected === line.got
const short = (line: Line) => line.expected.length < 60 && !line.expected.includes('\n')
const MARK = { PASSED: '✓', PASSED_LOOSELY: '≈', FAILED: '✗' }
const SAYS = { PASSED: 'Right', PASSED_LOOSELY: 'Right, with small differences', FAILED: 'Wrong' }
</script>

<template>
  <div class="cases">
    <details v-for="(one, index) in cases" :key="index" :open="expectedOnly || one.result !== 'PASSED'">
      <summary>
        <b :class="one.result">{{ MARK[one.result] }}<span class="s-sr-only">{{ SAYS[one.result] }}</span></b> Run {{ index + 1 }}
        <span v-if="!expectedOnly && one.lines.length > 1" class="a-small a-muted">{{ right(one) }} of {{ one.lines.length }} right</span>
      </summary>
      <p v-if="one.error" class="error">{{ one.error }}</p>
      <div v-if="one.typed" class="given"><span class="a-label">The user types</span><pre>{{ one.typed }}</pre></div>
      <details v-if="one.before" class="given"><summary class="a-small">What runs first</summary><pre>{{ one.before }}</pre></details>
      <div v-for="(line, i) in worstFirst(one)" :key="i" class="line" :class="line.result">
        <p v-if="line.what !== 'Output' || exact(line)" class="what">
          <b :class="line.result">{{ MARK[line.result] }}<span class="s-sr-only">{{ SAYS[line.result] }}</span></b> <code>{{ line.what }}</code>
          <template v-if="exact(line) && short(line)"> <span class="a-small a-muted">{{ expectedOnly ? 'gives' : 'both gave' }}</span> <code>{{ line.expected || 'Nothing' }}</code></template>
        </p>
        <pre v-if="expectedOnly && !short(line)">{{ line.expected }}</pre>
        <div v-else-if="!expectedOnly && !(exact(line) && short(line))" class="both">
          <div><span class="a-label">Student's code gave</span><pre>{{ line.got || 'Nothing' }}</pre></div>
          <div><span class="a-label">Model solution gave</span><pre>{{ line.expected || 'Nothing' }}</pre></div>
        </div>
        <p v-if="line.hint" class="a-small">{{ line.hint }}</p>
      </div>
    </details>
  </div>
</template>

<style scoped>
.cases { display: grid; grid-template-columns: minmax(0, 1fr); gap: 10px; }
summary { cursor: var(--cursor-pointer); }
.PASSED > b, b.PASSED { color: var(--a-ok); }
b.PASSED_LOOSELY { color: var(--a-warn); }
b.FAILED { color: var(--a-danger); }
.error { margin: 8px 0 0; color: var(--a-danger); overflow-wrap: anywhere; }
.given { margin-top: 8px; }
.line { margin-top: 10px; padding-inline-start: 10px; border-inline-start: 3px solid var(--a-border-strong); }
.line.FAILED { border-color: var(--a-danger); }
.line.PASSED_LOOSELY { border-color: var(--a-warn); }
.what { margin: 0; overflow-wrap: anywhere; }
.what + * { margin-top: 6px; }
.both { display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); gap: 10px; }
/* Spaces are often what differs, so they stay as they are and a long line scrolls. */
pre { margin: 0; padding: 7px 9px; max-height: 260px; overflow: auto; background: var(--color-well); font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 13px; line-height: 1.5; tab-size: 8; }
code { font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 13px; }
@media (max-width: 560px) { .both { grid-template-columns: minmax(0, 1fr); } }
</style>
