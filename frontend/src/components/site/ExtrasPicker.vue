<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { inLanguage, t } from '@/lib/i18n'
import { DATABASE, DATABASE_ADVICE, EXTRA_GROUPS, isDatabase, isExternalDatabase, isRecommended, pricePer } from '@/lib/services'
import type { ExtraOffer, ServiceOffers, ServicePackage } from '@/lib/types'
import AdviceMark from './AdviceMark.vue'
import DatabaseSizes from './DatabaseSizes.vue'

/** Extras in plain words, as checkboxes in groups. The database is one choice: outside the server in some size, or on it. */
const props = defineProps<{
  offers: ServiceOffers
  /** The chosen server, which some prices and recommendations depend on. */
  plan: string
  /** What can be ticked. */
  codes: string[]
  /** The ready-made service, for its own recommendations and free extras. */
  chosenService?: ServicePackage | null
  /** For someone who already has things: the first database choice then means "no change". */
  adding?: boolean
}>()
const chosen = defineModel<string[]>({ required: true })

const outside = computed(() => props.codes.filter(isExternalDatabase))
/** Without sizes to choose from, looking after the database is a checkbox like the others. */
const asChoice = computed(() => outside.value.length > 0)
const groups = computed(() => EXTRA_GROUPS.map((group) => ({
  ...group,
  extras: props.offers.extras.filter((extra) => props.codes.includes(extra.code)
    && (extra.group === group.id || (group.id === 'CARE' && extra.code === DATABASE && !asChoice.value))),
})).filter((group) => group.extras.length))

const database = computed(() => chosen.value.find((code) => isDatabase(code) && props.codes.includes(code)))
const size = ref('')
watch([database, outside], ([code, sizes]) => {
  if (code && isExternalDatabase(code)) size.value = code
  else if (!sizes.includes(size.value)) size.value = sizes[0] ?? ''
}, { immediate: true })
const setDatabase = (code: string) => (chosen.value = [...chosen.value.filter((item) => !isDatabase(item)), ...(code ? [code] : [])])
const toggle = (code: string) => (chosen.value = chosen.value.includes(code) ? chosen.value.filter((item) => item !== code) : [...chosen.value, code])

const prices = computed(() => props.offers.plans.find((item) => item.code === props.plan)?.extras ?? props.offers.withoutServer)
const offered = (code: string) => props.offers.extras.find((extra) => extra.code === code)
const extraPrice = (code: string) => pricePer(prices.value[code], offered(code)?.period ?? 'ONCE')
/** Another company's own price, not mine. */
const atCost = (code: string) => !!prices.value[code] && !!offered(code)?.atCost
const promised = (extra: ExtraOffer) => !!props.chosenService?.free.includes(extra.code)
const recommended = (extra: ExtraOffer) => isRecommended(props.offers, extra, props.plan, props.chosenService)
</script>

<template>
  <div>
    <fieldset v-if="asChoice">
      <legend class="s-h3">{{ t('Where your data is kept') }}</legend>
      <p class="s-muted s-small lead">{{ t('Customers, orders, articles: everything the website has to remember is kept in a database.') }}</p>
      <div class="extra outside" :class="{ on: database && isExternalDatabase(database) }">
        <span class="mark">{{ t('Recommended') }}</span>
        <label class="s-check">
          <input type="radio" name="database" :checked="!!database && isExternalDatabase(database)" @change="setDatabase(size)" />
          <span class="about">
            <span class="name"><b>{{ t('With a company that only looks after data') }}</b><AdviceMark :text="t(DATABASE_ADVICE.COMPANY.text)" :example="t(DATABASE_ADVICE.COMPANY.example)" /></span>
            <span class="tech">{{ 'Managed database, PostgreSQL' }}</span>
            <span class="s-muted s-small">{{ t('Your data lives away from your website, and specialists look after it. You pay for the size you use. A very busy month can cost more.') }}</span>
          </span>
          <span class="add">{{ extraPrice(size) }}<span v-if="atCost(size)" class="s-chip">{{ t('At cost') }}</span></span>
        </label>
        <DatabaseSizes :model-value="size" class="sizes" :codes="outside" @update:model-value="setDatabase" />
      </div>
      <label v-if="codes.includes(DATABASE)" class="extra s-check" :class="{ on: database === DATABASE }">
        <input type="radio" name="database" :checked="database === DATABASE" @change="setDatabase(DATABASE)" />
        <span class="about">
          <span class="name"><b>{{ t('On the same server as the website') }}</b><AdviceMark :text="t(DATABASE_ADVICE.SERVER.text)" :example="t(DATABASE_ADVICE.SERVER.example)" /></span>
          <span class="tech">{{ 'Self-hosted database' }}</span>
          <span class="s-muted s-small">{{ t('It uses the space of your own server, so there is a lot more of it. I look after it for you.') }}</span>
        </span>
        <span class="add">{{ extraPrice(DATABASE) }}</span>
      </label>
      <label class="extra s-check" :class="{ on: !database }">
        <input type="radio" name="database" :checked="!database" @change="setDatabase('')" />
        <span class="about"><span class="name"><b>{{ adding ? t('Leave it as it is') : t('No database') }}</b></span><span v-if="!adding" class="s-muted s-small">{{ t('For a page that only shows things, like a CV. Or if you look after one yourself.') }}</span></span>
      </label>
    </fieldset>
    <fieldset v-for="group in groups" :key="group.id">
      <legend class="s-h3">{{ t(group.title) }}</legend>
      <label v-for="extra in group.extras" :key="extra.code" class="extra s-check" :class="{ on: chosen.includes(extra.code) }">
        <span v-if="promised(extra)" class="mark free">{{ t('Free with this service') }}</span>
        <span v-else-if="recommended(extra)" class="mark">{{ t('Recommended') }}</span>
        <input type="checkbox" :checked="chosen.includes(extra.code)" @change="toggle(extra.code)" />
        <span class="about">
          <span class="name"><b>{{ inLanguage(extra.nameEn, extra.nameAr) }}</b><AdviceMark v-if="extra.adviceEn || extra.adviceAr" :text="inLanguage(extra.adviceEn, extra.adviceAr)" :example="inLanguage(extra.exampleEn, extra.exampleAr)" /></span>
          <span v-if="extra.techName" class="tech">{{ extra.techName }}</span>
          <span class="s-muted s-small">{{ inLanguage(extra.textEn, extra.textAr) }}</span>
        </span>
        <span class="add">{{ extraPrice(extra.code) }}<span v-if="atCost(extra.code)" class="s-chip">{{ t('At cost') }}</span></span>
      </label>
    </fieldset>
  </div>
</template>

<style scoped>
fieldset { min-width: 0; margin: 2.25rem 0 0; padding: 0; border: 0; }
legend { padding: 0; margin-bottom: .9rem; }
.lead { margin: -.3rem 0 1rem; line-height: 1.6; }
.extra { position: relative; display: flex; align-items: flex-start; gap: .9rem; padding: 1rem 1.1rem 1.1rem; background: var(--color-surface); line-height: 1.6; cursor: var(--cursor-pointer); }
.extra + .extra { margin-top: 6px; }
.extra:hover, .extra.on { background: var(--color-surface-raised); }
/* The bubble of an advice mark covers the row below. */
.extra:has(.open), .extra:hover { z-index: 2; }
.extra:has(.mark) { padding-top: 2.1rem; }
.mark { position: absolute; top: 0; inset-inline-end: 0; padding: .2rem .7rem .3rem; background: var(--color-gold); color: #000; font-family: var(--font-pixel); font-weight: 600; font-size: 1.1rem; line-height: 1.1; }
.mark.free { background: #6fe09c; }
.about { flex: 1; min-width: 0; display: grid; gap: .1rem; }
.about b { font-weight: 600; font-size: 1.06rem; }
.name { display: flex; flex-wrap: wrap; align-items: center; gap: .2rem .55rem; }
.tech { direction: ltr; justify-self: start; font-size: .8rem; line-height: 1.4; color: var(--color-accent); }
.outside { flex-direction: column; align-items: stretch; }
.outside label { display: flex; align-items: flex-start; gap: .9rem; cursor: inherit; }
.sizes { padding-inline-start: 2.2rem; }
.add { display: grid; justify-items: end; gap: .4rem; font-family: var(--font-pixel); font-size: 1.3rem; line-height: 1.2; color: var(--color-gold); white-space: nowrap; }
@media (max-width: 560px) {
  .extra, .outside label { flex-wrap: wrap; }
  .about { flex-basis: calc(100% - 3rem); }
  .add { flex-basis: 100%; display: flex; align-items: center; gap: .75rem; padding-inline-start: 2.4rem; }
}
</style>
