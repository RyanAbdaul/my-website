<script setup lang="ts">
import { ref, watch } from 'vue'
import { api } from '@/lib/api'
import CodeCheckCases from './CodeCheckCases.vue'
import type { CodeCheck } from '../types'
import { run } from '../ui'

/** What a student's answer is run with. The model solution runs the same way, so the expected result is never typed in. */
const checks = defineModel<{ before: string; typed: string; after: string }[]>({ required: true })
const props = defineProps<{ language: string; solution: string }>()

const busy = ref(false)
const tried = ref<CodeCheck>()
watch(() => [checks.value, props.solution, props.language], () => (tried.value = undefined), { deep: true })

async function tryThem() {
  busy.value = true
  tried.value = await run(() => api<CodeCheck>('/admin/assignments/try-checks', { method: 'POST', body: JSON.stringify({ language: props.language, solution: props.solution, checks: checks.value }) }))
  busy.value = false
}
</script>

<template>
  <div class="a-stack">
    <div>
      <h3>Automatic check</h3>
      <p class="a-hint">Each answer runs with these, and so does your model solution. You see in Review code whether they agree. Students never see it. Without any, answers are only reviewed by hand.</p>
    </div>
    <fieldset v-for="(check, index) in checks" :key="index" class="a-card a-card-pad check">
      <legend class="s-sr-only">Run {{ index + 1 }}</legend>
      <div class="a-row"><b>Run {{ index + 1 }}</b><span class="a-spacer" /><button type="button" class="a-btn a-btn-ghost a-btn-sm" :aria-label="`Remove run ${index + 1}`" @click="checks.splice(index, 1)">Remove</button></div>
      <label><span class="a-label">Runs first (optional): {{ language === 'sql' ? 'tables and rows' : 'values the task gives, or sample files' }}</span><textarea v-model="check.before" class="a-textarea a-mono" rows="3" maxlength="20000" spellcheck="false" :placeholder="language === 'sql' ? 'CREATE TABLE products (…);' : 'nums = [5, 3, 8]'" /></label>
      <label v-if="language === 'python'"><span class="a-label">What the user types (optional): one line for each question</span><textarea v-model="check.typed" class="a-textarea a-mono" rows="2" maxlength="4000" spellcheck="false" /></label>
      <label><span class="a-label">Runs after (optional): {{ language === 'sql' ? 'a query that looks at the result' : 'calls to the student\'s functions' }}. Then only this is compared</span><textarea v-model="check.after" class="a-textarea a-mono" rows="3" maxlength="20000" spellcheck="false" :placeholder="language === 'sql' ? 'SELECT * FROM students;' : 'Solution().twoSum([2, 7], 9)'" /></label>
    </fieldset>
    <div class="a-row">
      <button v-if="checks.length < 10" type="button" class="a-btn" @click="checks.push({ before: '', typed: '', after: '' })">+ Add a run</button>
      <button v-if="checks.length" type="button" class="a-btn" :disabled="busy || !solution.trim()" @click="tryThem">{{ busy ? 'Running…' : 'Try the model solution' }}</button>
    </div>
    <div v-if="tried" class="a-card a-card-pad a-stack" role="status">
      <b v-if="tried.reason" style="color: var(--a-danger)">{{ tried.reason }}</b>
      <template v-else><b>Students' answers must give this:</b><CodeCheckCases :cases="tried.cases" expected-only /></template>
    </div>
  </div>
</template>

<style scoped>
.check { display: grid; gap: 10px; margin-inline: 0; }
.check label { display: block; }
</style>
