<template>
  <div>
    <div class="page-head">
      <div>
        <h2>驾照核验</h2>
        <p>驾照未通过核验的租客不能取车；驳回需写明原因，租客重新上传后再次进入待审。</p>
      </div>
      <el-tag effect="plain" round type="warning">待审核 {{ pending }} 条</el-tag>
    </div>

    <TablePage ref="table" :columns="columns" :fetch="api.store.licenses" :filters="filters" :ops-width="160">
      <template #user="{ row }">
        <img :src="row.avatar" style="width: 32px; height: 32px; border-radius: 50%; object-fit: cover; vertical-align: middle" />
        <span style="margin-left: 10px; vertical-align: middle">
          <b>{{ row.userName }}</b>
          <div class="small muted">{{ row.phone }}</div>
        </span>
      </template>
      <template #no="{ row }">
        <span class="mono">{{ row.licenseNo }}</span>
        <div class="small muted">{{ row.licenseClass }} 照</div>
      </template>
      <template #img="{ row }">
        <img class="table-thumb" :src="row.image" alt="驾照" style="cursor: zoom-in" @click="preview(row.image)" />
      </template>
      <template #expire="{ row }">
        <div class="small">{{ row.expireDate }}</div>
        <div class="small muted">{{ expired(row.expireDate) ? '已过期' : '有效' }}</div>
      </template>
      <template #status="{ row }">
        <el-tag :type="AUDIT_TAG[row.auditStatus]" size="small" effect="light">{{ AUDIT_STATUS[row.auditStatus] }}</el-tag>
        <div v-if="row.auditRemark" class="small muted" style="max-width: 180px">{{ row.auditRemark }}</div>
      </template>
      <template #ops="{ row }">
        <el-button v-if="row.auditStatus !== 1" link type="success" @click="audit(row, 1)">通过</el-button>
        <el-button v-if="row.auditStatus !== 2" link type="danger" @click="audit(row, 2)">驳回</el-button>
        <el-button link @click="preview(row.image)">查看</el-button>
      </template>
    </TablePage>

    <el-dialog v-model="visible" :title="form.auditStatus === 1 ? '核验通过' : '驳回驾照'" width="520px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="租客">
          <span>{{ form.userName }} · {{ form.licenseNo }}</span>
        </el-form-item>
        <el-form-item label="有效期">
          <span>{{ form.expireDate }}</span>
        </el-form-item>
        <el-form-item label="审核意见" :required="form.auditStatus === 2">
          <el-input v-model="form.remark" type="textarea" :rows="3" :placeholder="form.auditStatus === 2 ? '如：照片模糊看不清准驾车型' : '可留空'" />
        </el-form-item>
      </el-form>
      <div v-if="form.auditStatus === 1" class="tip-bar">通过后该租客可正常下单并在门店取车。</div>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">确认</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="imgVisible" title="驾照照片" width="640px">
      <img :src="imgUrl" style="width: 100%; border-radius: 8px" />
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import TablePage from '../../components/TablePage.vue'
import { api } from '../../api'
import { AUDIT_STATUS, AUDIT_TAG, fmtTime } from '../../utils/format'

const table = ref(null)
const visible = ref(false)
const imgVisible = ref(false)
const imgUrl = ref('')
const saving = ref(false)
const pending = ref(0)
const form = ref({})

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
  },
  { key: 'keyword', type: 'input', label: '驾照号' }
]

const columns = [
  { label: '租客', slot: 'user', minWidth: 160 },
  { label: '驾照号 / 准驾', slot: 'no', minWidth: 170 },
  { label: '照片', slot: 'img', minWidth: 80, tooltip: false },
  { label: '有效期', slot: 'expire', minWidth: 110 },
  { label: '审核状态', slot: 'status', minWidth: 150 },
  { label: '提交时间', prop: 'createTime', minWidth: 140, formatter: (r) => fmtTime(r.createTime) }
]

const expired = (d) => d && new Date(d) < new Date()

function audit(row, status) {
  form.value = { ...row, auditStatus: status, remark: '' }
  visible.value = true
}

function preview(url) {
  imgUrl.value = url
  imgVisible.value = true
}

async function submit() {
  if (form.value.auditStatus === 2 && !form.value.remark) {
    ElMessage.warning('驳回必须填写审核意见')
    return
  }
  saving.value = true
  try {
    await api.store.auditLicense(form.value.id, { auditStatus: form.value.auditStatus, remark: form.value.remark })
    ElMessage.success('审核结果已保存')
    visible.value = false
    table.value.reload(1)
    refresh()
  } finally {
    saving.value = false
  }
}

async function refresh() {
  const res = await api.store.licenses({ auditStatus: 0, page: 1, size: 1 })
  pending.value = res.total || 0
}

onMounted(refresh)
</script>
