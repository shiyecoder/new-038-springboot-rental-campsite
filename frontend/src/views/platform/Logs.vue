<template>
  <div>
    <div class="page-head">
      <div>
        <h2>操作日志</h2>
        <p>后台写操作由 AOP 统一记录，含操作人、模块、请求地址与耗时，便于审计追溯。</p>
      </div>
    </div>

    <TablePage :columns="columns" :fetch="api.platform.logs" :filters="filters">
      <template #op="{ row }">
        <div>{{ row.operatorName || '系统' }}</div>
        <div class="small muted">#{{ row.operatorId || '—' }}</div>
      </template>
      <template #req="{ row }">
        <span class="mono">{{ row.requestMethod }} {{ row.requestUri }}</span>
      </template>
      <template #cost="{ row }">
        <span :style="{ color: row.costMs > 500 ? '#C0563F' : 'inherit' }">{{ row.costMs }} ms</span>
      </template>
    </TablePage>
  </div>
</template>

<script setup>
import TablePage from '../../components/TablePage.vue'
import { api } from '../../api'
import { fmtTime } from '../../utils/format'

const filters = [
  { key: 'module', type: 'input', label: '模块名（如 押金 / 桩位）' }
]

const columns = [
  { label: '时间', prop: 'createTime', minWidth: 150, formatter: (r) => fmtTime(r.createTime) },
  { label: '操作人', slot: 'op', minWidth: 110 },
  { label: '模块', prop: 'module', minWidth: 100 },
  { label: '操作', prop: 'action', minWidth: 200 },
  { label: '请求', slot: 'req', minWidth: 240 },
  { label: 'IP', prop: 'ip', minWidth: 120 },
  { label: '耗时', slot: 'cost', minWidth: 90 }
]
</script>
