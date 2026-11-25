<template>
  <div>
    <div class="page-head">
      <div>
        <h2>计费记录</h2>
        <p>按次计费：电量 × 单价，费用自动计入关联租车订单的营地水电费。进行中的记录可现场结束。</p>
      </div>
    </div>

    <TablePage ref="table" :columns="columns" :fetch="api.camp.usages" :filters="filters" :ops-width="120">
      <template #no="{ row }">
        <div class="mono">{{ row.usageNo }}</div>
        <div class="small muted">{{ row.pileNo }} · {{ row.campName }}</div>
      </template>
      <template #user="{ row }">
        <div>{{ row.userName }}</div>
        <div class="small muted">{{ row.orderId ? '订单 #' + row.orderId : '未关联订单' }}</div>
      </template>
      <template #period="{ row }">
        <div class="small">{{ fmtTime(row.startTime) }}</div>
        <div class="small muted">{{ row.endTime ? fmtTime(row.endTime) : '进行中' }}</div>
      </template>
      <template #kwh="{ row }">
        <span v-if="row.kwh !== null">{{ row.kwh }} kWh</span>
        <span v-else class="muted">—</span>
      </template>
      <template #amount="{ row }">
        <span v-if="row.amount !== null" class="price">¥{{ money(row.amount) }}</span>
        <span v-else class="muted">计费中</span>
      </template>
      <template #status="{ row }">
        <el-tag :type="row.status === 1 ? 'warning' : 'success'" size="small" effect="light">
          {{ row.status === 1 ? '进行中' : '已结算' }}
        </el-tag>
      </template>
      <template #ops="{ row }">
        <el-button v-if="row.status === 1" link type="warning" @click="stop(row)">结束充电</el-button>
        <span v-else class="small muted">已完成</span>
      </template>
    </TablePage>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import TablePage from '../../components/TablePage.vue'
import { api } from '../../api'
import { fmtTime, money } from '../../utils/format'

const table = ref(null)

const filters = [
  {
    key: 'status',
    type: 'select',
    label: '计费状态',
    options: [
      { value: 1, label: '进行中' },
      { value: 2, label: '已结算' }
    ]
  }
]

const columns = [
  { label: '使用单号', slot: 'no', minWidth: 190 },
  { label: '使用人', slot: 'user', minWidth: 130 },
  { label: '起止时间', slot: 'period', minWidth: 160 },
  { label: '电量', slot: 'kwh', minWidth: 100 },
  { label: '费用', slot: 'amount', minWidth: 100 },
  { label: '状态', slot: 'status', minWidth: 100 }
]

async function stop(row) {
  const res = await api.pile.stop({ usageId: row.id })
  ElMessage.success(`已结算 ${res.kwh} kWh，¥${money(res.amount)}`)
  table.value.reload(table.value.query.page)
}
</script>
