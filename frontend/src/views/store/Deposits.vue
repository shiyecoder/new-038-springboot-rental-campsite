<template>
  <div>
    <div class="page-head">
      <div>
        <h2>押金处理</h2>
        <p>还车后进入待结算；违章押金 30 天后释放，期间有违章则扣除。结算金额 = 押金 − 各项扣款。</p>
      </div>
    </div>

    <div class="tip-bar blue">应退押金 = 押金 − 损伤定损 − 油量差额 − 超时费 − 已扣违章</div>

    <TablePage ref="table" :columns="columns" :fetch="api.store.deposits" :filters="filters" :ops-width="120">
      <template #order="{ row }">
        <div class="mono">{{ row.orderNo }}</div>
        <div class="small muted">{{ row.customerName }} · {{ row.rvModel }}</div>
      </template>
      <template #ret="{ row }">
        <div class="small">{{ fmtTime(row.returnTime) }}</div>
        <div class="small muted">{{ row.depositReleaseDate ? '释放日 ' + row.depositReleaseDate : '—' }}</div>
      </template>
      <template #deduct="{ row }">
        <div class="small">损伤 ¥{{ money(row.damageFee) }}</div>
        <div class="small muted">油量 ¥{{ money(row.fuelFee) }} · 超时 ¥{{ money(row.overtimeFee) }}</div>
      </template>
      <template #refund="{ row }">
        <div class="price">¥{{ money(row.expectedRefund) }}</div>
        <div class="small muted">押金 ¥{{ money(row.deposit) }}</div>
      </template>
      <template #status="{ row }">
        <el-tag v-if="row.status === 4" type="success" size="small" effect="light">已结算</el-tag>
        <el-tag v-else-if="row.releaseReady" type="warning" size="small" effect="light">可结算</el-tag>
        <el-tag v-else type="info" size="small" effect="plain">剩 {{ row.daysLeft }} 天</el-tag>
      </template>
      <template #ops="{ row }">
        <el-button v-if="row.status === 3" link type="primary" @click="settle(row)">结算押金</el-button>
        <span v-else class="small muted">已退 ¥{{ money(row.settlementAmount) }}</span>
      </template>
    </TablePage>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import TablePage from '../../components/TablePage.vue'
import { api } from '../../api'
import { fmtTime, money } from '../../utils/format'

const table = ref(null)

const filters = [
  {
    key: 'state',
    type: 'select',
    label: '结算状态',
    options: [
      { value: 'pending', label: '待结算' },
      { value: 'done', label: '已结算' }
    ]
  }
]

const columns = [
  { label: '订单', slot: 'order', minWidth: 180 },
  { label: '还车时间', slot: 'ret', minWidth: 160 },
  { label: '扣款项', slot: 'deduct', minWidth: 160 },
  { label: '应退押金', slot: 'refund', minWidth: 120 },
  { label: '状态', slot: 'status', minWidth: 100 }
]

async function settle(row) {
  await ElMessageBox.confirm(
    `确认结算订单 ${row.orderNo}？应退押金 ¥${money(row.expectedRefund)}。`,
    '结算押金',
    { type: 'warning' }
  )
  const res = await api.store.settle(row.id)
  ElMessage.success('已结算，退还 ¥' + money(res.settlementAmount))
  table.value.reload(1)
}
</script>
