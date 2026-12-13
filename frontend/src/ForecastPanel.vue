<script setup>
import { computed, ref, watch } from 'vue'

const props = defineProps({ symbol: String })
const horizon = ref(5)
const forecast = ref(null)
const loading = ref(false)
const error = ref('')
const retryCount = ref(0)
const baseline = computed(() => forecast.value?.scores[0])
const selectedScore = computed(() => forecast.value?.scores.find(score => score.model === forecast.value.model))

function price(value) {
  return new Intl.NumberFormat(undefined, {
    style: 'currency', currency: forecast.value.currency, currencyDisplay: 'code'
  }).format(value)
}

watch([() => props.symbol, horizon, retryCount], async ([symbol, sessions], _, onCleanup) => {
  forecast.value = null
  error.value = ''
  loading.value = Boolean(symbol)
  if (!symbol) return

  const request = new AbortController()
  onCleanup(() => request.abort())
  try {
    const response = await fetch(
      `/api/quotes/${encodeURIComponent(symbol)}/forecast?horizon=${sessions}`,
      { signal: request.signal }
    )
    const data = await response.json()
    if (request.signal.aborted) return
    if (!response.ok) {
      error.value = data.error || 'Forecast is temporarily unavailable.'
      return
    }
    forecast.value = data
  } catch {
    if (!request.signal.aborted) error.value = 'Forecast is temporarily unavailable.'
  } finally {
    if (!request.signal.aborted) loading.value = false
  }
}, { immediate: true })
</script>

<template>
  <section class="panel forecast-panel" aria-labelledby="forecast-title">
    <div class="panel-title">
      <div>
        <h3 id="forecast-title">Stock forecast</h3>
        <p class="subtle">{{ symbol || 'Select a US or Hong Kong stock.' }}</p>
      </div>
      <label class="forecast-horizon">
        Trading sessions
        <select v-model.number="horizon" :disabled="!symbol">
          <option :value="1">1 session</option>
          <option :value="5">5 sessions</option>
          <option :value="20">20 sessions</option>
        </select>
      </label>
    </div>

    <p v-if="loading" class="empty" role="status">Evaluating historical forecasts…</p>
    <div v-else-if="error" class="empty">
      <p role="status">{{ error }}</p>
      <button type="button" class="refresh" @click="retryCount++">Retry forecast</button>
    </div>
    <template v-else-if="forecast">
      <div class="forecast-metrics">
        <div>
          <span>Projected price</span>
          <strong>{{ price(forecast.projectedClose) }}</strong>
          <small>{{ forecast.expectedReturnPercent > 0 ? '+' : '' }}{{ forecast.expectedReturnPercent.toFixed(2) }}% from {{ price(forecast.lastClose) }}</small>
        </div>
        <div>
          <span>Historical error range</span>
          <strong>{{ price(forecast.lowerClose) }} to {{ price(forecast.upperClose) }}</strong>
          <small>Estimated from the middle 80% of holdout errors</small>
        </div>
        <div>
          <span>Selected model</span>
          <strong>{{ forecast.model }}</strong>
          <small v-if="selectedScore.holdoutRmse > baseline.holdoutRmse">Last close scored better on the holdout.</small>
        </div>
      </div>
      <p class="subtle forecast-source">
        {{ forecast.source }} · {{ forecast.observations }} adjusted daily closes through {{ forecast.asOf }}.
      </p>
      <details class="forecast-scores">
        <summary>Compare model accuracy</summary>
        <p class="subtle">Root mean squared log-return error in percentage points. Lower is better. The selection window picks the model and the later holdout measures its performance.</p>
        <table>
          <thead><tr><th scope="col">Model</th><th scope="col">Selection ({{ forecast.selectionOrigins }})</th><th scope="col">Holdout ({{ forecast.holdoutOrigins }})</th></tr></thead>
          <tbody>
            <tr v-for="score in forecast.scores" :key="score.model" :class="{ 'forecast-winner': score.model === forecast.model }">
              <th scope="row">{{ score.model }}</th><td>{{ score.selectionRmse.toFixed(2) }}</td><td>{{ score.holdoutRmse.toFixed(2) }}</td>
            </tr>
          </tbody>
        </table>
      </details>
    </template>
  </section>
</template>

<style scoped>
.forecast-panel { margin-top: 20px; }
.forecast-horizon { display: grid; gap: 4px; font-size: 12px; }
.forecast-horizon select { font: inherit; color: inherit; background: #fff; border: 1px solid #dbe4df; border-radius: 6px; padding: 6px; }
.forecast-metrics { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 210px), 1fr)); gap: 12px; }
.forecast-metrics div { display: grid; align-content: start; gap: 6px; padding: 12px; background: #f3f8f5; border-radius: 8px; }
.forecast-metrics span, .forecast-metrics small { font-size: 12px; color: #47665a; }
.forecast-metrics strong { font-size: 16px; }
.forecast-source { margin: 12px 0; }
.forecast-scores summary { cursor: pointer; font-size: 13px; font-weight: 600; }
.forecast-scores p { margin: 8px 0; }
.forecast-scores tbody th { text-align: left; font-weight: inherit; }
.forecast-winner { background: #eff8f3; font-weight: 600; }
</style>
