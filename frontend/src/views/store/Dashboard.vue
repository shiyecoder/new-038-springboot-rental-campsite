<template>
  <div class="dash">
    <div class="stat-row">
      <div class="stat-card">
        <div class="label">本店车辆</div>
        <div class="value">{{ d.rvTotal || 0 }}<span class="unit">台</span></div>
        <div class="hint">可租 {{ rvIdle }} 台 · 维修 {{ rvRepair }} 台</div>
      </div>
      <div class="stat-card gold">
        <div class="label">本月订单</div>
        <div class="value">{{ d.monthOrders || 0 }}<span class="unit">单</span></div>
        <div class="hint">累计 {{ d.orderTotal || 0 }} 单</div>
      </div>
      <div class="stat-card gold">
        <div class="label">本月营收</div>
        <div class="value">¥{{ money(d.monthRevenue) }}</div>
        <div class="hint">累计 ¥{{ money(d.revenue) }}</div>
      </div>
      <div class="stat-card">
        <div class="label">待取车</div>
        <div class="value">{{ d.pendingPickup || 0 }}<span class="unit">单</span></div>
        <div class="hint">需先提交取车验车</div>
      </div>
      <div class="stat-card">
        <div class="label">待还车 / 待结算</div>
        <div class="value">{{ d.pendingReturn || 0 }}<span class="unit">单</span></div>
        <div class="hint">还车后进入押金结算</div>
      </div>
    </div>

    <div class="chart-grid" style="grid-template-columns: 1.5fr 1fr 1fr 1fr; grid-template-rows: 1fr 1fr">
      <div class="chart-card" style="grid-column: span 2">
        <h4>近 6 个月营收与订单<span>柱：营收（元） · 线：订单量（单）</span></h4>
        <ChartBox :option="trendOption" height="100%" />
      </div>
      <div class="chart-card">
        <h4>订单状态<span>{{ d.orderTotal }} 单</span></h4>
        <ChartBox :option="statusOption" height="100%" />
      </div>
      <div class="chart-card">
        <h4>车辆状态<span>{{ d.rvTotal }} 台</span></h4>
        <ChartBox :option="rvOption" height="100%" />
      </div>
      <div class="chart-card">
        <h4>车辆出租天数<span>Top 6</span></h4>
        <ChartBox :option="utilOption" height="100%" />
      </div>
      <div class="chart-card">
        <h4>待办事项<span>累计验车 {{ d.inspectionCount || 0 }} 条</span></h4>
        <ChartBox :option="todoOption" height="100%" />
      </div>
      <div class="chart-card" style="grid-column: span 2; overflow: hidden">
        <h4>最近订单<span>最新 6 单</span></h4>
        <div style="overflow: auto; height: calc(100% - 26px)">
          <el-table :data="d.recentOrders || []" size="small" :show-header="true">
            <el-table-column prop="orderNo" label="订单号" min-width="140">
              <template #default="{ row }"><span class="mono">{{ row.orderNo }}</span></template>
            </el-table-column>
            <el-table-column prop="customerName" label="租客" min-width="70" />
            <el-table-column label="状态" min-width="80">
              <template #default="{ row }">
                <el-tag :type="ORDER_TAG[row.status]" size="small" effect="light">{{ ORDER_STATUS[row.status] }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="租金" min-width="84" align="right">
              <template #default="{ row }"><span class="price">¥{{ money(row.amount) }}</span></template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import ChartBox from '../../components/ChartBox.vue'
import { api } from '../../api'
import { money, ORDER_STATUS, ORDER_TAG } from '../../utils/format'

const d = ref({})

onMounted(async () => {
  d.value = await api.store.dashboard()
})

const rvIdle = computed(() => (d.value.rvStatus || []).find((r) => r.name === '可租')?.value || 0)
const rvRepair = computed(() => (d.value.rvStatus || []).find((r) => r.name === '维修')?.value || 0)
const trend = computed(() => d.value.trend || { labels: [], counts: [], amounts: [] })

const trendOption = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  legend: { right: 0, top: 0, itemWidth: 10, itemHeight: 8, textStyle: { fontSize: 11 } },
  grid: { left: 6, right: 6, top: 34, bottom: 2, containLabel: true },
  xAxis: { type: 'category', data: trend.value.labels, axisTick: { show: false }, axisLine: { lineStyle: { color: '#E0E4EC' } } },
  yAxis: [
    { type: 'value', name: '元', nameTextStyle: { fontSize: 10 }, splitLine: { lineStyle: { color: '#F0F3F8' } } },
    { type: 'value', name: '单', nameTextStyle: { fontSize: 10 }, splitLine: { show: false } }
  ],
  series: [
    { name: '营收', type: 'bar', barWidth: 22, itemStyle: { borderRadius: [5, 5, 0, 0], color: '#20463F' }, data: trend.value.amounts },
    { name: '订单量', type: 'line', yAxisIndex: 1, smooth: true, symbolSize: 6, lineStyle: { width: 2.4, color: '#D9A24A' }, itemStyle: { color: '#D9A24A' }, data: trend.value.counts }
  ]
}))

const statusOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, itemWidth: 9, itemHeight: 9, textStyle: { fontSize: 10 } },
  series: [{ type: 'pie', radius: ['42%', '66%'], center: ['50%', '44%'], label: { show: false }, data: d.value.statusDist || [] }]
}))

const rvOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, itemWidth: 9, itemHeight: 9, textStyle: { fontSize: 10 } },
  series: [{ type: 'pie', radius: ['46%', '68%'], center: ['50%', '44%'], label: { show: false }, data: d.value.rvStatus || [] }]
}))

const utilOption = computed(() => {
  const rows = d.value.util || []
  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, formatter: (p) => `${p[0].name}<br/>出租 ${p[0].value} 天` },
    grid: { left: 4, right: 26, top: 12, bottom: 2, containLabel: true },
    xAxis: { type: 'value', splitLine: { lineStyle: { color: '#F0F3F8' } } },
    yAxis: { type: 'category', data: rows.map((r) => r.name), axisTick: { show: false }, axisLine: { show: false } },
    series: [{ type: 'bar', barWidth: 14, itemStyle: { borderRadius: [0, 4, 4, 0], color: '#2B4C7E' }, label: { show: true, position: 'right', fontSize: 10 }, data: rows.map((r) => r.value) }]
  }
})

const todoOption = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  grid: { left: 6, right: 14, top: 16, bottom: 2, containLabel: true },
  xAxis: { type: 'category', data: ['待取车', '待还车', '待审驾照'], axisTick: { show: false }, axisLabel: { fontSize: 10, interval: 0 } },
  yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#F0F3F8' } } },
  series: [
    {
      type: 'bar',
      barWidth: 20,
      itemStyle: { borderRadius: [4, 4, 0, 0] },
      label: { show: true, position: 'top', fontSize: 11 },
      data: [
        { value: d.value.pendingPickup || 0, itemStyle: { color: '#B8801F' } },
        { value: d.value.pendingReturn || 0, itemStyle: { color: '#D9A24A' } },
        { value: d.value.pendingLicense || 0, itemStyle: { color: '#3E8A6B' } }
      ]
    }
  ]
}))
</script>
