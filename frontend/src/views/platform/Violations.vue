<template>
  <div>
    <div class="page-head">
      <div>
        <h2>违章处理</h2>
        <p>违章罚款从订单押金中扣除并出具明细；扣款金额不得超过押金余额。</p>
      </div>
    </div>

    <TablePage ref="table" :columns="columns" :fetch="api.platform.violations" :filters="filters" :ops-width="140">
      <template #no="{ row }">
        <div class="mono">{{ row.violationNo }}</div>
        <div class="small muted">{{ row.orderNo || '未关联订单' }}</div>
      </template>
      <template #rv="{ row }">
        <div>{{ row.plateNo }}</div>
        <div class="small muted">{{ row.model }}</div>
      </template>
      <template #when="{ row }">
        <div class="small">{{ fmtTime(row.happenTime) }}</div>
        <div class="small muted">{{ row.place }}</div>
      </template>
      <template #fine="{ row }">
        <div class="price">¥{{ money(row.fine) }}</div>
        <div class="small muted">扣 {{ row.points }} 分</div>
      </template>
      <template #status="{ row }">
        <el-tag :type="VIOLATION_TAG[row.status]" size="small" effect="light">{{ VIOLATION_STATUS[row.status] }}</el-tag>
      </template>
      <template #deduct="{ row }">
        <span v-if="row.status === 1" class="price">¥{{ money(row.deductAmount) }}</span>
        <span v-else class="muted">—</span>
      </template>
      <template #ops="{ row }">
        <el-button v-if="row.status !== 1" link type="primary" @click="open(row)">扣款处理</el-button>
        <el-button v-if="row.status === 0" link @click="appeal(row)">转申诉</el-button>
        <span v-if="row.status === 1" class="small muted">{{ fmtTime(row.handleTime) }}</span>
      </template>
    </TablePage>

    <el-dialog v-model="visible" title="违章扣款" width="480px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="违章">
          <span>{{ form.plateNo }} · {{ form.reason }}</span>
        </el-form-item>
        <el-form-item label="关联订单">
          <span>{{ form.orderNo || '—' }}</span>
        </el-form-item>
        <el-form-item label="罚款金额">
          <span class="price">¥{{ money(form.fine) }}</span>
        </el-form-item>
        <el-form-item label="扣款金额">
          <el-input v-model="form.deductAmount" placeholder="默认等于罚款金额" />
        </el-form-item>
      </el-form>
      <div class="tip-bar">扣款将计入该订单押金结算，租客在订单详情可见扣款明细。</div>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">确认扣款</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import TablePage from '../../components/TablePage.vue'
import { api } from '../../api'
import { fmtTime, money, VIOLATION_STATUS, VIOLATION_TAG } from '../../utils/format'

const table = ref(null)
const visible = ref(false)
const saving = ref(false)
const form = ref({})

const filters = [
  {
    key: 'status',
    type: 'select',
    label: '处理状态',
    options: [
      { value: 0, label: '待处理' },
      { value: 1, label: '已扣款' },
      { value: 2, label: '申诉中' }
    ]
  }
]

const columns = [
  { label: '违章编号', slot: 'no', minWidth: 170 },
  { label: '车辆', slot: 'rv', minWidth: 120 },
  { label: '时间 / 地点', slot: 'when', minWidth: 180 },
  { label: '事由', prop: 'reason', minWidth: 130 },
  { label: '罚款', slot: 'fine', minWidth: 100 },
  { label: '状态', slot: 'status', minWidth: 90 },
  { label: '已扣金额', slot: 'deduct', minWidth: 100 }
]

function open(row) {
  form.value = { ...row, deductAmount: row.fine }
  visible.value = true
}

async function submit() {
  saving.value = true
  try {
    await api.platform.handleViolation(form.value.id, { deductAmount: form.value.deductAmount, status: 1 })
    ElMessage.success('已从押金扣除')
    visible.value = false
    table.value.reload(1)
  } finally {
    saving.value = false
  }
}

async function appeal(row) {
  await api.platform.handleViolation(row.id, { status: 2 })
  ElMessage.success('已转申诉')
  table.value.reload(1)
}
</script>
