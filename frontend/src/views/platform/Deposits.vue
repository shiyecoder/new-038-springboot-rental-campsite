<template>
  <div>
    <div class="page-head">
      <div>
        <h2>押金释放</h2>
        <p>还车后违章押金保留 30 天，期间有违章则从押金扣除；到期无异常即可释放。</p>
      </div>
    </div>

    <div class="tip-bar blue">应退押金 = 押金 − 损伤定损 − 油量差额 − 超时费 − 已扣违章</div>

    <TablePage ref="table" :columns="columns" :fetch="api.platform.deposits" :filters="filters" :ops-width="120">
      <template #order="{ row }">
        <div class="mono">{{ row.orderNo }}</div>
        <div class="small muted">{{ row.customerName }} · {{ row.rvModel }}</div>
      </template>
      <template #ret="{ row }">
        <div class="small">{{ fmtTime(row.returnTime) }}</div>
        <div class="small muted">{{ row.depositReleaseDate ? '释放日 ' + row.depositReleaseDate : '未设置' }}</div>
      </template>
      <template #deduct="{ row }">
        <div class="small">损伤 ¥{{ money(row.damageFee) }}</div>
        <div class="small">油量 ¥{{ money(row.fuelFee) }} · 超时 ¥{{ money(row.overtimeFee) }}</div>
      </template>
      <template #refund="{ row }">
        <div class="price">¥{{ money(row.expectedRefund) }}</div>
        <div class="small muted">押金 ¥{{ money(row.deposit) }}</div>
      </template>
      <template #ready="{ row }">
        <el-tag v-if="row.status === 4" type="success" size="small" effect="light">已结算</el-tag>
        <el-tag v-else-if="row.releaseReady" type="warning" size="small" effect="light">可释放</el-tag>
        <el-tag v-else type="info" size="small" effect="plain">剩 {{ row.daysLeft }} 天</el-tag>
      </template>
      <template #ops="{ row }">
        <el-button v-if="row.status === 3" link type="primary" @click="release(row)">释放押金</el-button>
        <span v-else class="small muted">已释放 ¥{{ money(row.settlementAmount) }}</span>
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
      { value: 'pending', label: '待释放' },
      { value: 'done', label: '已释放' }
    ]
  }
]

const columns = [
  { label: '订单', slot: 'order', minWidth: 180 },
  { label: '还车时间', slot: 'ret', minWidth: 160 },
  { label: '扣款项', slot: 'deduct', minWidth: 150 },
  { label: '应退押金', slot: 'refund', minWidth: 120 },
  { label: '释放状态', slot: 'ready', minWidth: 110 }
]

async function release(row) {
  await ElMessageBox.confirm(
    `确认为订单 ${row.orderNo} 释放押金 ¥${money(row.expectedRefund)}？释放后不可撤回。`,
    '释放押金',
    { type: 'warning' }
  )
  await api.platform.release(row.id)
  ElMessage.success('押金已释放')
  table.value.reload(1)
}
</script>
