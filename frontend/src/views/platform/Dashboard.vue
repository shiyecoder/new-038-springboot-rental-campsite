<template>
  <div class="dash">
    <div class="stat-row">
      <div class="stat-card">
        <div class="label">在册车辆</div>
        <div class="value">{{ d.rvTotal || 0 }}<span class="unit">台</span></div>
        <div class="hint">租用中 {{ d.renting || 0 }} 台 · 门店 {{ d.storeCount || 0 }} 家</div>
      </div>
      <div class="stat-card gold">
        <div class="label">本月订单</div>
        <div class="value">{{ d.monthOrders || 0 }}<span class="unit">单</span></div>
        <div class="hint">累计 {{ d.orderTotal || 0 }} 单 · 客单价 ¥{{ money(d.avgOrder) }}</div>
      </div>
      <div class="stat-card gold">
        <div class="label">本月营收</div>
        <div class="value">¥{{ money(d.monthRevenue) }}</div>
        <div class="hint">含营地水电费 · 累计 ¥{{ money(d.revenue) }}</div>
      </div>
      <div class="stat-card">
        <div class="label">待审核车辆</div>
        <div class="value">{{ d.pendingAudit || 0 }}<span class="unit">台</span></div>
        <div class="hint">驳回需填写原因</div>
      </div>
      <div class="stat-card">
        <div class="label">待处理违章</div>
        <div class="value">{{ d.pendingViolation || 0 }}<span class="unit">条</span></div>
        <div class="hint">从押金扣除并出具明细</div>
      </div>
    </div>

    <div class="chart-grid" style="grid-template-columns: 1.5fr 1fr 1fr 1fr; grid-template-rows: 1fr 1fr">
      <div class="chart-card" style="grid-column: span 2">
        <h4>近 6 个月订单与营收<span>柱：营收（元） · 线：订单量（单）</span></h4>
        <ChartBox :option="trendOption" height="100%" />
      </div>
      <div class="chart-card">
        <h4>订单状态分布<span>{{ d.orderTotal }} 单</span></h4>
        <ChartBox :option="statusOption" height="100%" />
      </div>
      <div class="chart-card">
        <h4>车辆状态<span>{{ d.rvTotal }} 台</span></h4>
        <ChartBox :option="rvOption" height="100%" />
      </div>
      <div class="chart-card">
        <h4>门店营收占比<span>不含押金</span></h4>
        <ChartBox :option="storeOption" height="100%" />
      </div>
      <div class="chart-card">
        <h4>车型构成<span>按分类</span></h4>
        <ChartBox :option="catOption" height="100%" />
      </div>
      <div class="chart-card">
        <h4>保险到期分布<span>临近需续保</span></h4>
        <ChartBox :option="insOption" height="100%" />
      </div>
      <div class="chart-card">
        <h4>营地水电量<span>已结算记录</span></h4>
        <ChartBox :option="campOption" height="100%" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import ChartBox from '../../components/ChartBox.vue'
import { api } from '../../api'
import { money } from '../../utils/format'

const d = ref({})

async function load() {
  d.value = await api.platform.dashboard()
}

onMounted(load)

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
    {
      name: '营收',
      type: 'bar',
      barWidth: 22,
      itemStyle: { borderRadius: [5, 5, 0, 0], color: '#2B4C7E' },
      data: trend.value.amounts
    },
    {
      name: '订单量',
      type: 'line',
      yAxisIndex: 1,
      smooth: true,
      symbolSize: 6,
      lineStyle: { width: 2.4, color: '#D9A24A' },
      itemStyle: { color: '#D9A24A' },
      data: trend.value.counts
    }
  ]
}))

const statusOption = computed(() => ({
  tooltip: { trigger: 'item', formatter: '{b}：{c} 单（{d}%）' },
  legend: { bottom: 0, itemWidth: 9, itemHeight: 9, textStyle: { fontSize: 11 } },
  series: [
    {
      type: 'pie',
      radius: ['42%', '66%'],
      center: ['50%', '44%'],
      avoidLabelOverlap: true,
      label: { show: false },
      data: d.value.statusDist || []
    }
  ]
}))

const rvOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, itemWidth: 9, itemHeight: 9, textStyle: { fontSize: 11 } },
  series: [
    {
      type: 'pie',
      radius: ['48%', '70%'],
      center: ['50%', '44%'],
      label: { show: false },
      data: d.value.rvStatus || []
    }
  ]
}))

const storeOption = computed(() => {
  const rows = d.value.storeShare || []
  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, formatter: (p) => `${p[0].name}<br/>营收 ¥${money(p[0].value)}` },
    grid: { left: 4, right: 46, top: 18, bottom: 2, containLabel: true },
    xAxis: { type: 'value', splitLine: { lineStyle: { color: '#F0F3F8' } } },
    yAxis: { type: 'category', data: rows.map((r) => r.name), axisTick: { show: false }, axisLine: { show: false } },
    series: [
      {
        type: 'bar',
        barWidth: 16,
        itemStyle: { borderRadius: [0, 4, 4, 0], color: '#3E8A6B' },
        label: { show: true, position: 'right', fontSize: 10, formatter: '¥{c}' },
        data: rows.map((r) => r.value)
      }
    ]
  }
})

const catOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, itemWidth: 9, itemHeight: 9, textStyle: { fontSize: 11 } },
  series: [
    {
      type: 'pie',
      radius: '62%',
      center: ['50%', '44%'],
      label: { show: false },
      data: d.value.catDist || []
    }
  ]
}))

const insOption = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  grid: { left: 6, right: 10, top: 14, bottom: 2, containLabel: true },
  xAxis: { type: 'category', data: (d.value.insurance || []).map((r) => r.name), axisTick: { show: false }, axisLabel: { fontSize: 9, interval: 0, rotate: 18 } },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#F0F3F8' } } },
  series: [
    {
      type: 'bar',
      barWidth: 18,
      itemStyle: { borderRadius: [4, 4, 0, 0], color: '#B8801F' },
      data: (d.value.insurance || []).map((r) => r.value)
    }
  ]
}))

const campOption = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  grid: { left: 6, right: 10, top: 14, bottom: 2, containLabel: true },
  xAxis: { type: 'category', data: (d.value.campKwh || []).map((r) => r.name), axisTick: { show: false }, axisLabel: { fontSize: 10 } },
  yAxis: { type: 'value', name: 'kWh', nameTextStyle: { fontSize: 10 }, splitLine: { lineStyle: { color: '#F0F3F8' } } },
  series: [
    {
      type: 'bar',
      barWidth: 18,
      itemStyle: { borderRadius: [4, 4, 0, 0], color: '#6B7C9B' },
      data: (d.value.campKwh || []).map((r) => r.kwh)
    }
  ]
}))
</script>
