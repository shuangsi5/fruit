<template>
  <div class="freshness" v-if="remainingDays !== null && remainingDays !== undefined">
    <div class="fresh-head">
      <span class="fresh-label">新鲜度</span>
      <span class="fresh-status" :class="'lv-' + level">{{ statusText }}</span>
      <span class="fresh-days">{{ dayText }}</span>
    </div>
    <div class="fresh-track">
      <div class="fresh-fill" :class="'lv-' + level" :style="{ width: percent + '%' }"></div>
    </div>
    <div class="fresh-foot">
      <span>{{ producedText }}</span>
      <span>{{ expiresText }}</span>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  remainingDays: { type: Number, default: null },
  freshnessPercent: { type: Number, default: null },
  productionDate: { type: String, default: '' },
  shelfLifeDays: { type: Number, default: null }
})

const level = computed(() => {
  const d = props.remainingDays
  if (d === null || d === undefined) return 0
  if (d > 30) return 0
  if (d > 7) return 1
  if (d > 3) return 2
  return 3
})
const statusText = computed(() => ['新鲜', '注意', '临期', '紧急'][level.value])
const percent = computed(() => {
  if (props.freshnessPercent !== null && props.freshnessPercent !== undefined) return Math.max(0, Math.min(100, props.freshnessPercent))
  return 0
})
const dayText = computed(() => {
  const d = props.remainingDays
  if (d > 0) return '剩余 ' + d + ' 天'
  if (d === 0) return '今日到期'
  return '已过期 ' + Math.abs(d) + ' 天'
})
const producedText = computed(() => props.productionDate ? '生产 ' + props.productionDate : '')
const expiresText = computed(() => props.shelfLifeDays ? '保质期 ' + props.shelfLifeDays + ' 天' : '')
</script>

<style scoped>
.freshness { width: 100%; }
.fresh-head { display: flex; align-items: center; gap: 8px; font-size: 12px; margin-bottom: 6px; }
.fresh-label { color: var(--text-light); }
.fresh-status { font-weight: 600; padding: 1px 6px; border-radius: 4px; }
.fresh-days { margin-left: auto; color: var(--text-light); }
.fresh-track { height: 6px; border-radius: 3px; background: var(--primary-light, #e8f5ee); overflow: hidden; }
.fresh-fill { height: 100%; border-radius: 3px; transition: width 0.3s; }
.fresh-fill.lv-0 { background: #2e9e5b; }
.fresh-fill.lv-1 { background: #d4a017; }
.fresh-fill.lv-2 { background: #e07b39; }
.fresh-fill.lv-3 { background: var(--danger, #d0453b); }
.fresh-status.lv-0 { color: #2e9e5b; }
.fresh-status.lv-1 { color: #b8860b; }
.fresh-status.lv-2 { color: #c0661f; }
.fresh-status.lv-3 { color: var(--danger, #d0453b); }
.fresh-foot { display: flex; justify-content: space-between; font-size: 11px; color: var(--text-light); margin-top: 4px; }
</style>
