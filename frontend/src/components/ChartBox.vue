<template>
  <div ref="el" class="chart-box" :style="{ height: height }"></div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'

/**
 * 图表容器：统一主题色序与字体，跟随容器尺寸自适应。
 * 看板里所有图都用它，保证多图并排时配色与字号一致（design-system 2.5 图表色序）。
 */
const props = defineProps({
  option: { type: Object, required: true },
  height: { type: String, default: '220px' }
})

const el = ref(null)
let chart = null
let ro = null

const PALETTE = ['#2B4C7E', '#D9A24A', '#3E8A6B', '#B8801F', '#6B7C9B', '#C0563F']

function render() {
  if (!chart) return
  chart.setOption(
    {
      color: PALETTE,
      textStyle: { fontFamily: 'PingFang SC, Microsoft YaHei, sans-serif', color: '#54637A' },
      tooltip: { confine: true, textStyle: { fontSize: 12 } },
      grid: { left: 8, right: 12, top: 28, bottom: 4, containLabel: true },
      ...props.option
    },
    true
  )
}

onMounted(() => {
  chart = echarts.init(el.value)
  render()
  ro = new ResizeObserver(() => chart && chart.resize())
  ro.observe(el.value)
})

watch(() => props.option, render, { deep: true })

onBeforeUnmount(() => {
  ro && ro.disconnect()
  chart && chart.dispose()
  chart = null
})
</script>

<style scoped>
.chart-box {
  width: 100%;
  min-height: 120px;
}
</style>
