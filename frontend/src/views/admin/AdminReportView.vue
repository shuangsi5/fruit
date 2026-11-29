<template>
  <div class="page-container">
    <div class="page-header">
      <h2 class="page-title" style="margin: 0">平台销售报表</h2>
      <div class="filter-bar" style="margin: 0">
        <input v-model="filters.startDate" type="date" class="form-control" />
        <span>至</span>
        <input v-model="filters.endDate" type="date" class="form-control" />
        <select v-model="filters.granularity" class="form-control" @change="loadReport">
          <option value="DAY">按日</option>
          <option value="WEEK">按周</option>
          <option value="MONTH">按月</option>
        </select>
        <button class="btn btn-primary" @click="loadReport">查询</button>
      </div>
    </div>

    <div class="stat-grid">
      <div class="stat-card">
        <div class="stat-label">平台销售额</div>
        <div class="stat-value price">{{ formatMoney(report.summary?.totalSales || 0) }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">订单总数</div>
        <div class="stat-value">{{ report.summary?.totalOrders || 0 }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">销售件数</div>
        <div class="stat-value">{{ report.summary?.totalUnits || 0 }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">客单价</div>
        <div class="stat-value price">{{ formatMoney(report.summary?.avgOrderAmount || 0) }}</div>
      </div>
    </div>

    <div class="card">
      <h3>销售趋势</h3>
      <div ref="trendChart" class="chart-lg"></div>
    </div>

    <div class="card">
      <h3>商家销售排行 TOP 10</h3>
      <div class="table-wrap" v-if="merchantRank.length">
        <table class="data-table">
          <thead>
            <tr><th>排名</th><th>商家名称</th><th>订单数</th><th>销售件数</th><th>销售额</th></tr>
          </thead>
          <tbody>
            <tr v-for="(m, idx) in merchantRank" :key="m.merchantId">
              <td>{{ idx + 1 }}</td>
              <td>{{ m.merchantName || ('商家#' + m.merchantId) }}</td>
              <td>{{ m.orders }}</td>
              <td>{{ m.units }}</td>
              <td class="price">{{ formatMoney(m.sales) }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <EmptyState v-else text="暂无商家销售数据" />
    </div>

    <div class="card">
      <h3>平台热销商品 TOP 10</h3>
      <div class="table-wrap" v-if="topProducts.length">
        <table class="data-table">
          <thead>
            <tr><th>排名</th><th>商品名称</th><th>销量</th><th>销售额</th></tr>
          </thead>
          <tbody>
            <tr v-for="(p, idx) in topProducts" :key="p.productId">
              <td>{{ idx + 1 }}</td>
              <td>{{ p.productName || ('商品#' + p.productId) }}</td>
              <td>{{ p.quantity }}</td>
              <td class="price">{{ formatMoney(p.amount) }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <EmptyState v-else text="暂无商品销售数据" />
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import * as echarts from 'echarts'
import { getPlatformReport } from '../../api/admin'
import { formatMoney, today, daysAgo } from '../../utils/format'
import EmptyState from '../../components/EmptyState.vue'

const filters = reactive({ startDate: daysAgo(30), endDate: today(), granularity: 'DAY' })
const report = ref({ summary: {}, trend: [], merchantRank: [], topProducts: [] })
const trendChart = ref(null)
let chartInstance = null

const merchantRank = computed(() => report.value.merchantRank || [])
const topProducts = computed(() => report.value.topProducts || [])

async function loadReport() {
  try {
    report.value = await getPlatformReport({
      startDate: filters.startDate,
      endDate: filters.endDate,
      granularity: filters.granularity
    })
  } catch (e) {
    report.value = { summary: {}, trend: [], merchantRank: [], topProducts: [] }
  }
  await nextTick()
  renderChart()
}

function renderChart() {
  if (!trendChart.value) return
  if (chartInstance) chartInstance.dispose()
  chartInstance = echarts.init(trendChart.value)
  const trend = report.value.trend || []
  chartInstance.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['订单数', '销售额'] },
    grid: { left: 60, right: 70, top: 40, bottom: 50 },
    xAxis: {
      type: 'category',
      data: trend.map((t) => t.date),
      axisLabel: { rotate: trend.length > 12 ? 45 : 0 }
    },
    yAxis: [
      { type: 'value', name: '订单数' },
      { type: 'value', name: '销售额(元)' }
    ],
    series: [
      {
        name: '订单数', type: 'bar', barMaxWidth: 28,
        data: trend.map((t) => t.orders),
        itemStyle: { color: '#2e9e5b' }
      },
      {
        name: '销售额', type: 'line', yAxisIndex: 1, smooth: true,
        data: trend.map((t) => t.sales),
        lineStyle: { color: '#f5a623', width: 3 },
        itemStyle: { color: '#f5a623' }
      }
    ]
  })
}

onMounted(loadReport)
onBeforeUnmount(() => {
  if (chartInstance) chartInstance.dispose()
})
</script>

<style scoped>
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}
.stat-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 16px;
  margin-bottom: 20px;
}
.stat-card {
  background: #fff;
  border-radius: var(--radius);
  box-shadow: var(--shadow);
  padding: 20px;
}
.stat-label {
  color: var(--text-secondary);
  font-size: 13px;
}
.stat-value {
  font-size: 26px;
  font-weight: 700;
  margin-top: 8px;
}
.card h3 {
  font-size: 16px;
  margin-bottom: 16px;
}
.chart-lg {
  height: 360px;
  width: 100%;
}
</style>
