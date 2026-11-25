<template>
  <div>
    <div class="page-head">
      <div>
        <h2>保险管理</h2>
        <p>按到期日升序排列，临近到期与已过期用颜色标记；保险过期车辆不可对外出租。</p>
      </div>
    </div>

    <div class="stat-row" style="margin-bottom: 14px">
      <div class="stat-card">
        <div class="label">投保车辆</div>
        <div class="value">{{ stat.insuredTotal || 0 }}<span class="unit">台</span></div>
        <div class="hint">已登记保险到期日</div>
      </div>
      <div class="stat-card gold">
        <div class="label">30 天内到期</div>
        <div class="value">{{ stat.expiring30 || 0 }}<span class="unit">台</span></div>
        <div class="hint">建议本周内续保</div>
      </div>
      <div class="stat-card">
        <div class="label">已过期</div>
        <div class="value" :style="{ color: '#C0563F' }">{{ stat.expiredTotal || 0 }}<span class="unit">台</span></div>
        <div class="hint">需立即停租并续保</div>
      </div>
    </div>

    <TablePage ref="table" :columns="columns" :fetch="load" :filters="filters">
      <template #rv="{ row }">
        <img class="table-thumb" :src="row.coverImage" :alt="row.model" style="display: inline-block; vertical-align: middle" />
        <span style="margin-left: 10px; display: inline-block; vertical-align: middle">
          <b>{{ row.model }}</b>
          <div class="small muted">{{ row.plateNo }}</div>
        </span>
      </template>
      <template #store="{ row }">{{ row.storeName || '—' }}</template>
      <template #left="{ row }">
        <el-tag :type="row.expired ? 'danger' : row.daysLeft <= 30 ? 'warning' : 'success'" size="small" effect="light">
          {{ row.expired ? '已过期 ' + Math.abs(row.daysLeft) + ' 天' : '剩 ' + row.daysLeft + ' 天' }}
        </el-tag>
      </template>
      <template #audit="{ row }">
        <el-tag :type="AUDIT_TAG[row.auditStatus]" size="small" effect="plain">{{ AUDIT_STATUS[row.auditStatus] }}</el-tag>
      </template>
    </TablePage>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import TablePage from '../../components/TablePage.vue'
import { api } from '../../api'
import { AUDIT_STATUS, AUDIT_TAG, money } from '../../utils/format'

const table = ref(null)
const stat = ref({})

const filters = [
  {
    key: 'withinDays',
    type: 'select',
    label: '到期范围',
    options: [
      { value: 30, label: '30 天内' },
      { value: 60, label: '60 天内' },
      { value: 90, label: '90 天内' },
      { value: 180, label: '180 天内' },
      { value: 400, label: '全部' }
    ]
  }
]

const columns = [
  { label: '车辆', slot: 'rv', minWidth: 190 },
  { label: '门店', slot: 'store', minWidth: 100 },
  { label: '保险到期日', prop: 'insuranceExpire', minWidth: 120 },
  { label: '剩余', slot: 'left', minWidth: 110 },
  { label: '日租金', prop: 'dailyPrice', minWidth: 100, formatter: (r) => '¥' + money(r.dailyPrice) },
  { label: '车辆状态', prop: 'status', minWidth: 90, formatter: (r) => ({ 1: '可租', 2: '租出', 3: '维修' }[r.status] || '—') },
  { label: '审核', slot: 'audit', minWidth: 90 }
]

async function load(params) {
  const res = await api.platform.insurance(params)
  stat.value = res
  return res
}

onMounted(() => {
  table.value && table.value.reload(1)
})
</script>
