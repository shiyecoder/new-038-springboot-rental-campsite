<template>
  <div>
    <div class="page-head">
      <div>
        <h2>车辆审核</h2>
        <p>门店新录入车辆需平台审核通过后才对租客可见；驳回必须写明原因。</p>
      </div>
      <el-tag effect="plain" round>待审核 {{ pending }} 台</el-tag>
    </div>

    <TablePage ref="table" :columns="columns" :fetch="api.platform.auditList" :filters="filters" :ops-width="180">
      <template #cover="{ row }">
        <img class="table-thumb" :src="row.coverImage" :alt="row.model" />
      </template>
      <template #rv="{ row }">
        <div style="font-weight: 600">{{ row.model }}</div>
        <div class="small muted">{{ row.plateNo }} · {{ row.category || '未分类' }}</div>
      </template>
      <template #spec="{ row }">
        <span class="small">{{ row.seats }} 座 / {{ row.beds }} 床</span>
      </template>
      <template #price="{ row }">
        <div class="price">¥{{ money(row.dailyPrice) }}/天</div>
        <div class="small muted">押金 ¥{{ money(row.deposit) }}</div>
      </template>
      <template #audit="{ row }">
        <el-tag :type="AUDIT_TAG[row.auditStatus]" size="small" effect="light">{{ AUDIT_STATUS[row.auditStatus] }}</el-tag>
      </template>
      <template #ops="{ row }">
        <el-button v-if="row.auditStatus !== 1" link type="primary" @click="open(row, 1)">通过</el-button>
        <el-button v-if="row.auditStatus !== 2" link type="danger" @click="open(row, 2)">驳回</el-button>
        <el-button link @click="detail(row)">详情</el-button>
      </template>
    </TablePage>

    <el-dialog v-model="visible" :title="form.auditStatus === 1 ? '审核通过' : '驳回车辆'" width="480px">
      <div class="tip-bar" v-if="form.auditStatus === 1">通过后该车辆立即出现在租客「找房车」列表，可按档期下单。</div>
      <el-form :model="form" label-width="80px">
        <el-form-item label="车辆">
          <span>{{ form.model }} · {{ form.plateNo }}</span>
        </el-form-item>
        <el-form-item label="审核意见" :required="form.auditStatus === 2">
          <el-input v-model="form.remark" type="textarea" :rows="3" placeholder="驳回请说明原因，例如：行驶证照片模糊、保险已过期" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">确认</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="drawer" :title="current.model || '车辆详情'" size="440px">
      <div v-if="current.id">
        <img :src="current.coverImage" style="width: 100%; border-radius: 10px; aspect-ratio: 4/3; object-fit: cover" />
        <div class="info-list" style="margin-top: 16px">
          <div><div class="k">车牌</div><div class="v">{{ current.plateNo }}</div></div>
          <div><div class="k">车型</div><div class="v">{{ current.model }}</div></div>
          <div><div class="k">分类</div><div class="v">{{ current.category }}</div></div>
          <div><div class="k">核载 / 床位</div><div class="v">{{ current.seats }} 座 / {{ current.beds }} 床</div></div>
          <div><div class="k">日租金</div><div class="v price">¥{{ money(current.dailyPrice) }}</div></div>
          <div><div class="k">押金</div><div class="v">¥{{ money(current.deposit) }}</div></div>
          <div><div class="k">所属门店</div><div class="v">{{ current.storeName }}</div></div>
          <div><div class="k">常驻营地</div><div class="v">{{ current.campName || '—' }}</div></div>
          <div><div class="k">保险到期</div><div class="v">{{ current.insuranceExpire }}</div></div>
          <div><div class="k">当前里程</div><div class="v">{{ current.mileage }} km</div></div>
        </div>
        <div style="margin-top: 16px" class="small muted">备注：{{ current.remark || '无' }}</div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import TablePage from '../../components/TablePage.vue'
import { api } from '../../api'
import { AUDIT_STATUS, AUDIT_TAG, fmtTime, money } from '../../utils/format'

const table = ref(null)
const visible = ref(false)
const drawer = ref(false)
const saving = ref(false)
const pending = ref(0)
const current = ref({})
const form = ref({ id: null, model: '', plateNo: '', auditStatus: 1, remark: '' })

const filters = [
  {
    key: 'auditStatus',
    type: 'select',
    label: '审核状态',
    options: [
      { value: 0, label: '待审核' },
      { value: 1, label: '已通过' },
      { value: 2, label: '已驳回' }
    ]
  }
]

const columns = [
  { label: '封面', slot: 'cover', minWidth: 76, tooltip: false },
  { label: '车辆', slot: 'rv', minWidth: 160 },
  { label: '核载 / 床位', slot: 'spec', minWidth: 110 },
  { label: '租金', slot: 'price', minWidth: 120 },
  { label: '门店', prop: 'storeName', minWidth: 100 },
  { label: '保险到期', prop: 'insuranceExpire', minWidth: 110 },
  { label: '审核状态', slot: 'audit', minWidth: 100 },
  { label: '提交时间', prop: 'createTime', minWidth: 140, formatter: (r) => fmtTime(r.createTime) }
]

function open(row, status) {
  current.value = row
  form.value = { id: row.id, model: row.model, plateNo: row.plateNo, auditStatus: status, remark: '' }
  visible.value = true
}

function detail(row) {
  current.value = row
  drawer.value = true
}

async function submit() {
  if (form.value.auditStatus === 2 && !form.value.remark) {
    ElMessage.warning('驳回必须填写原因')
    return
  }
  saving.value = true
  try {
    await api.platform.audit(form.value.id, { auditStatus: form.value.auditStatus, remark: form.value.remark })
    ElMessage.success('审核结果已保存')
    visible.value = false
    table.value.reload(1)
    refreshPending()
  } finally {
    saving.value = false
  }
}

async function refreshPending() {
  const res = await api.platform.auditList({ auditStatus: 0, page: 1, size: 1 })
  pending.value = res.total || 0
}

onMounted(refreshPending)
</script>
