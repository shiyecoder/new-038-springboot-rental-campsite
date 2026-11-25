<template>
  <div class="dash">
    <div class="stat-row">
      <div class="stat-card">
        <div class="label">桩位总数</div>
        <div class="value">{{ d.pileTotal || 0 }}<span class="unit">个</span></div>
        <div class="hint">空闲 {{ d.pileIdle || 0 }} · 使用中 {{ d.pileBusy || 0 }} · 故障 {{ d.pileFault || 0 }}</div>
      </div>
      <div class="stat-card gold">
        <div class="label">本月水电费</div>
        <div class="value">¥{{ money(d.monthAmount) }}</div>
        <div class="hint">本月用电 {{ d.monthKwh || 0 }} kWh</div>
      </div>
      <div class="stat-card">
        <div class="label">累计用电</div>
        <div class="value">{{ d.totalKwh || 0 }}<span class="unit">kWh</span></div>
        <div class="hint">已结算 {{ d.usageCount || 0 }} 笔</div>
      </div>
      <div class="stat-card">
        <div class="label">进行中</div>
        <div class="value">{{ (d.running || []).length }}<span class="unit">笔</span></div>
        <div class="hint">插枪即计费，结束自动结算</div>
      </div>
      <div class="stat-card">
        <div class="label">在线率</div>
        <div class="value">{{ onlineRate }}<span class="unit">%</span></div>
        <div class="hint">(空闲 + 使用中) / 总数</div>
      </div>
    </div>

    <div class="chart-grid" style="grid-template-columns: 1.5fr 1fr 1fr 1fr; grid-template-rows: 1fr 1fr">
      <div class="chart-card" style="grid-column: span 2">
        <h4>近 7 天用电与费用<span>柱：电量（kWh） · 线：费用（元）</span></h4>
        <ChartBox :option="dailyOption" height="100%" />
      </div>
      <div class="chart-card">
        <h4>桩位类型构成<span>{{ d.pileTotal }} 个</span></h4>
        <ChartBox :option="typeOption" height="100%" />
      </div>
      <div class="chart-card">
        <h4>桩位实时状态<span>现场看板</span></h4>
        <ChartBox :option="statusOption" height="100%" />
      </div>
      <div class="chart-card">
        <h4>计费单状态<span>进行中 / 已结算</span></h4>
        <ChartBox :option="billOption" height="100%" />
      </div>
      <div class="chart-card">
        <h4>单桩累计电量<span>Top 6</span></h4>
        <ChartBox :option="compareOption" height="100%" />
      </div>
      <div class="chart-card" style="grid-column: span 2; overflow: hidden">
        <h4>进行中的充电<span>结束即结算</span></h4>
        <div style="overflow: auto; height: calc(100% - 26px)">
          <el-table :data="d.running || []" size="small" empty-text="当前没有进行中的充电">
            <el-table-column prop="pileNo" label="桩号" min-width="60" />
            <el-table-column prop="userName" label="使用人" min-width="70" />
            <el-table-column label="开始时间" min-width="118" :formatter="(r) => fmtTime(r.startTime)" />
            <el-table-column label="已充" min-width="66" :formatter="(r) => (r.runningHours || 0) + ' h'" />
            <el-table-column label="操作" min-width="96" align="right">
              <template #default="{ row }">
                <el-button link type="primary" style="white-space: nowrap" @click="stop(row)">结束充电</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import ChartBox from '../../components/ChartBox.vue'
import { api } from '../../api'
import { fmtTime, money } from '../../utils/format'

const d = ref({})

async function load() {
  d.value = await api.camp.dashboard()
}

onMounted(load)

const onlineRate = computed(() => {
  const total = d.value.pileTotal || 0
  if (!total) return 0
  return Math.round((((d.value.pileIdle || 0) + (d.value.pileBusy || 0)) / total) * 100)
})

const dailyOption = computed(() => {
  const rows = d.value.daily || []
  return {
    tooltip: { trigger: 'axis' },
    legend: { right: 0, top: 0, itemWidth: 10, itemHeight: 8, textStyle: { fontSize: 11 } },
    grid: { left: 6, right: 6, top: 32, bottom: 2, containLabel: true },
    xAxis: { type: 'category', data: rows.map((r) => r.date), axisTick: { show: false }, axisLine: { lineStyle: { color: '#E0E4EC' } } },
    yAxis: [
      { type: 'value', name: 'kWh', nameTextStyle: { fontSize: 10 }, splitLine: { lineStyle: { color: '#F0F3F8' } } },
      { type: 'value', name: '元', nameTextStyle: { fontSize: 10 }, splitLine: { show: false } }
    ],
    series: [
      { name: '电量', type: 'bar', barWidth: 24, itemStyle: { borderRadius: [5, 5, 0, 0], color: '#3A3222' }, data: rows.map((r) => r.kwh) },
      { name: '费用', type: 'line', yAxisIndex: 1, smooth: true, symbolSize: 6, lineStyle: { width: 2.4, color: '#D9A24A' }, itemStyle: { color: '#D9A24A' }, data: rows.map((r) => r.amount) }
    ]
  }
})

const typeOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, itemWidth: 9, itemHeight: 9, textStyle: { fontSize: 10 } },
  series: [{ type: 'pie', radius: ['40%', '66%'], center: ['50%', '42%'], label: { show: false }, data: d.value.typeDist || [] }]
}))

const statusOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, itemWidth: 9, itemHeight: 9, textStyle: { fontSize: 10 } },
  series: [
    {
      type: 'pie',
      radius: ['46%', '68%'],
      center: ['50%', '42%'],
      label: { show: false },
      data: [
        { name: '空闲', value: d.value.pileIdle || 0, itemStyle: { color: '#3E8A6B' } },
        { name: '使用中', value: d.value.pileBusy || 0, itemStyle: { color: '#B8801F' } },
        { name: '故障', value: d.value.pileFault || 0, itemStyle: { color: '#C0563F' } }
      ]
    }
  ]
}))

const billOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, itemWidth: 9, itemHeight: 9, textStyle: { fontSize: 10 } },
  series: [
    {
      type: 'pie',
      radius: '62%',
      center: ['50%', '42%'],
      label: { show: false },
      data: [
        { name: '进行中', value: (d.value.running || []).length, itemStyle: { color: '#D9A24A' } },
        { name: '已结算', value: d.value.usageCount || 0, itemStyle: { color: '#2B4C7E' } }
      ]
    }
  ]
}))

const compareOption = computed(() => {
  const rows = d.value.pileTop || []
  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, formatter: (p) => `${p[0].name}<br/>累计 ${p[0].value} kWh` },
    grid: { left: 4, right: 52, top: 12, bottom: 2, containLabel: true },
    xAxis: { type: 'value', name: 'kWh', nameTextStyle: { fontSize: 10 }, splitLine: { lineStyle: { color: '#F0F3F8' } } },
    yAxis: { type: 'category', inverse: true, data: rows.map((r) => r.name), axisTick: { show: false }, axisLine: { show: false } },
    series: [
      {
        type: 'bar',
        barWidth: 14,
        itemStyle: { borderRadius: [0, 4, 4, 0], color: '#6B7C9B' },
        label: { show: true, position: 'right', fontSize: 10, formatter: (p) => Number(p.value).toFixed(0) },
        data: rows.map((r) => r.value)
      }
    ]
  }
})

async function stop(row) {
  const res = await api.pile.stop({ usageId: row.id })
  ElMessage.success(`已结束充电：${res.kwh} kWh，¥${money(res.amount)}，已计入订单`)
  load()
}
</script>
