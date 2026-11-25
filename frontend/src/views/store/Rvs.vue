<template>
  <div>
    <div class="page-head">
      <div>
        <h2>车辆管理</h2>
        <p>本店车辆建档与维护；新增车辆需平台审核通过后才对租客可见，维修中车辆不可下单。</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="create">录入车辆</el-button>
    </div>

    <TablePage ref="table" :columns="columns" :fetch="api.store.rvs" :filters="filters" :ops-width="210">
      <template #cover="{ row }">
        <img class="table-thumb" :src="row.coverImage" :alt="row.model" />
      </template>
      <template #rv="{ row }">
        <div style="font-weight: 600">{{ row.model }}</div>
        <div class="small muted">{{ row.plateNo }} · {{ row.category }}</div>
      </template>
      <template #spec="{ row }">
        <span class="small">{{ row.seats }} 座 / {{ row.beds }} 床</span>
      </template>
      <template #price="{ row }">
        <div class="price">¥{{ money(row.dailyPrice) }}/天</div>
        <div class="small muted">押金 ¥{{ money(row.deposit) }}</div>
      </template>
      <template #status="{ row }">
        <el-tag :type="RV_TAG[row.status]" size="small" effect="light">{{ RV_STATUS[row.status] }}</el-tag>
      </template>
      <template #audit="{ row }">
        <el-tag :type="AUDIT_TAG[row.auditStatus]" size="small" effect="plain">{{ AUDIT_STATUS[row.auditStatus] }}</el-tag>
      </template>
      <template #ops="{ row }">
        <el-button link type="primary" @click="edit(row)">编辑</el-button>
        <el-button v-if="row.status !== 2" link @click="toggleStatus(row)">{{ row.status === 1 ? '转维修' : '恢复可租' }}</el-button>
        <el-button v-if="row.auditStatus === 2" link type="warning" @click="resubmit(row)">重新报审</el-button>
      </template>
    </TablePage>

    <el-dialog v-model="visible" :title="form.id ? '编辑车辆' : '录入车辆'" width="700px" top="6vh">
      <el-form :model="form" label-width="90px">
        <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 0 18px">
          <el-form-item label="车牌" required>
            <el-input v-model="form.plateNo" placeholder="如 浙A·8F27X" />
          </el-form-item>
          <el-form-item label="车型" required>
            <el-input v-model="form.model" placeholder="如 云途 C6 自行式" />
          </el-form-item>
          <el-form-item label="分类">
            <el-select v-model="form.category" style="width: 100%">
              <el-option v-for="c in ['自行式', '拖挂式', '越野房车', '轻卡']" :key="c" :label="c" :value="c" />
            </el-select>
          </el-form-item>
          <el-form-item label="常驻营地">
            <el-select v-model="form.campId" clearable style="width: 100%" placeholder="选择营地">
              <el-option v-for="c in camps" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="核载人数">
            <el-input-number v-model="form.seats" :min="2" :max="12" style="width: 100%" />
          </el-form-item>
          <el-form-item label="床位">
            <el-input-number v-model="form.beds" :min="1" :max="8" style="width: 100%" />
          </el-form-item>
          <el-form-item label="日租金">
            <el-input v-model="form.dailyPrice" placeholder="元/天" />
          </el-form-item>
          <el-form-item label="押金">
            <el-input v-model="form.deposit" placeholder="元" />
          </el-form-item>
          <el-form-item label="保险到期">
            <el-date-picker v-model="form.insuranceExpire" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
          </el-form-item>
          <el-form-item label="当前里程">
            <el-input v-model="form.mileage" placeholder="km" />
          </el-form-item>
          <el-form-item label="当前油量">
            <el-input v-model="form.fuel" placeholder="百分比 0-100" />
          </el-form-item>
          <el-form-item label="备注">
            <el-input v-model="form.remark" />
          </el-form-item>
        </div>

        <el-form-item label="封面图">
          <div style="display: flex; gap: 12px; align-items: center">
            <img v-if="form.coverImage" :src="form.coverImage" style="width: 112px; height: 84px; object-fit: cover; border-radius: 8px" />
            <el-upload :show-file-list="false" :http-request="uploadCover" accept="image/*">
              <el-button :icon="Upload">上传封面</el-button>
            </el-upload>
            <span class="small muted">建议 1024×768，本地存储，禁止外链</span>
          </div>
        </el-form-item>

        <el-form-item label="车辆图集">
          <div style="display: flex; gap: 8px; flex-wrap: wrap; align-items: center">
            <div v-for="(img, i) in gallery" :key="i" style="position: relative">
              <img :src="img" style="width: 84px; height: 63px; object-fit: cover; border-radius: 6px" />
              <span class="small" style="position: absolute; right: -4px; top: -8px; cursor: pointer; color: #c0563f" @click="gallery.splice(i, 1)">✕</span>
            </div>
            <el-upload :show-file-list="false" :http-request="uploadGallery" accept="image/*">
              <el-button :icon="Plus" plain>添加图片</el-button>
            </el-upload>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存并报审</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Upload } from '@element-plus/icons-vue'
import TablePage from '../../components/TablePage.vue'
import { api } from '../../api'
import { AUDIT_STATUS, AUDIT_TAG, money, RV_STATUS, RV_TAG } from '../../utils/format'

const table = ref(null)
const visible = ref(false)
const saving = ref(false)
const camps = ref([])
const gallery = ref([])
const form = ref({})

const filters = [
  {
    key: 'status',
    type: 'select',
    label: '车辆状态',
    options: [
      { value: 1, label: '可租' },
      { value: 2, label: '租出' },
      { value: 3, label: '维修' }
    ]
  },
  {
    key: 'category',
    type: 'select',
    label: '车型分类',
    options: ['自行式', '拖挂式', '越野房车', '轻卡'].map((c) => ({ value: c, label: c }))
  },
  { key: 'keyword', type: 'input', label: '车牌 / 车型' }
]

const columns = [
  { label: '封面', slot: 'cover', minWidth: 76, tooltip: false },
  { label: '车辆', slot: 'rv', minWidth: 170 },
  { label: '核载', slot: 'spec', minWidth: 100 },
  { label: '租金 / 押金', slot: 'price', minWidth: 130 },
  { label: '保险到期', prop: 'insuranceExpire', minWidth: 110 },
  { label: '状态', slot: 'status', minWidth: 80 },
  { label: '审核', slot: 'audit', minWidth: 90 }
]

function blank() {
  return {
    id: null,
    plateNo: '',
    model: '',
    category: '自行式',
    seats: 4,
    beds: 2,
    dailyPrice: '',
    deposit: '',
    insuranceExpire: '',
    mileage: 0,
    fuel: 100,
    campId: null,
    coverImage: '',
    remark: ''
  }
}

function create() {
  form.value = blank()
  gallery.value = []
  visible.value = true
}

function edit(row) {
  form.value = { ...row, campId: row.campId }
  gallery.value = parseImages(row.images)
  visible.value = true
}

function parseImages(raw) {
  if (!raw) return []
  try {
    const arr = typeof raw === 'string' ? JSON.parse(raw) : raw
    return Array.isArray(arr) ? arr : []
  } catch (e) {
    return String(raw).replace(/[\[\]"]/g, '').split(',').filter(Boolean)
  }
}

async function uploadCover({ file }) {
  const res = await api.upload(file, 'rv')
  form.value.coverImage = res.url
  ElMessage.success('封面已上传')
}

async function uploadGallery({ file }) {
  const res = await api.upload(file, 'rv')
  gallery.value.push(res.url)
}

async function submit() {
  if (!form.value.plateNo || !form.value.model) {
    ElMessage.warning('车牌与车型必填')
    return
  }
  saving.value = true
  try {
    const payload = { ...form.value, images: JSON.stringify(gallery.value) }
    await api.store.saveRv(payload)
    ElMessage.success(form.value.id ? '已保存' : '已提交，等待平台审核')
    visible.value = false
    table.value.reload(1)
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row) {
  const target = row.status === 1 ? 3 : 1
  await api.store.rvStatus(row.id, { status: target })
  ElMessage.success(target === 3 ? '已转维修，租客端不可见' : '已恢复可租')
  table.value.reload(table.value.query.page)
}

async function resubmit(row) {
  await ElMessageBox.confirm('重新提交后进入待审核状态，审核通过前租客不可见。', '重新报审', { type: 'warning' })
  await api.store.submitAudit(row.id)
  ElMessage.success('已提交审核')
  table.value.reload(1)
}

onMounted(async () => {
  camps.value = await api.store.camps()
})
</script>
