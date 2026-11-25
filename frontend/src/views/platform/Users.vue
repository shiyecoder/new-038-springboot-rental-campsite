<template>
  <div>
    <div class="page-head">
      <div>
        <h2>用户管理</h2>
        <p>平台、门店、营地账号由平台开通；租客账号可自行注册。新增账号初始密码 123456。</p>
      </div>
    </div>

    <TablePage ref="table" :columns="columns" :fetch="api.platform.users" :filters="filters" :ops-width="190">
      <template #user="{ row }">
        <img class="table-thumb" :src="row.avatar" style="width: 34px; height: 34px; border-radius: 50%; display: inline-block; vertical-align: middle" />
        <span style="margin-left: 10px; display: inline-block; vertical-align: middle">
          <b>{{ row.realName || row.username }}</b>
          <div class="small muted">@{{ row.username }}</div>
        </span>
      </template>
      <template #role="{ row }">
        <el-tag size="small" effect="light" :type="row.roleCode === 'PLATFORM' ? 'primary' : row.roleCode === 'STORE' ? 'success' : row.roleCode === 'CAMP' ? 'warning' : 'info'">
          {{ row.roleName }}
        </el-tag>
      </template>
      <template #scope="{ row }">
        <span class="small">{{ row.campName || row.storeName || (row.storeId ? '门店 #' + row.storeId : '—') }}</span>
      </template>
      <template #status="{ row }">
        <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small" effect="plain">{{ row.status === 1 ? '正常' : '已禁用' }}</el-tag>
      </template>
      <template #ops="{ row }">
        <el-button link type="primary" @click="edit(row)">编辑</el-button>
        <el-button link @click="toggle(row)">{{ row.status === 1 ? '禁用' : '启用' }}</el-button>
        <el-button link type="warning" @click="reset(row)">重置密码</el-button>
      </template>
      <template #actions>
        <el-button type="primary" :icon="Plus" @click="create">新增账号</el-button>
      </template>
    </TablePage>

    <el-dialog v-model="visible" :title="form.id ? '编辑账号' : '新增账号'" width="560px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="账号" required>
          <el-input v-model="form.username" :disabled="!!form.id" placeholder="登录账号，唯一" />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="form.realName" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" />
        </el-form-item>
        <el-form-item label="角色" required>
          <el-select v-model="form.roleCode" style="width: 240px" @change="onRole">
            <el-option label="平台运营" value="PLATFORM" />
            <el-option label="门店" value="STORE" />
            <el-option label="营地" value="CAMP" />
            <el-option label="租客" value="RENTER" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.roleCode === 'STORE'" label="所属门店">
          <el-select v-model="form.storeId" style="width: 240px" placeholder="选择门店账号">
            <el-option v-for="s in stores" :key="s.id" :label="s.realName" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.roleCode === 'CAMP'" label="所属营地">
          <el-select v-model="form.campId" style="width: 240px" placeholder="选择营地">
            <el-option v-for="c in camps" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="岗位">
          <el-input v-model="form.position" placeholder="如：门店店长 / 营地技术员" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="正常" inactive-text="禁用" />
        </el-form-item>
      </el-form>
      <div class="tip-bar" v-if="!form.id">初始密码为 123456，请提醒对方登录后修改。</div>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import TablePage from '../../components/TablePage.vue'
import { api } from '../../api'
import { fmtTime } from '../../utils/format'

const table = ref(null)
const visible = ref(false)
const saving = ref(false)
const form = ref({})
const stores = ref([])
const camps = ref([])

const filters = [
  {
    key: 'roleCode',
    type: 'select',
    label: '角色',
    options: [
      { value: 'PLATFORM', label: '平台运营' },
      { value: 'STORE', label: '门店' },
      { value: 'CAMP', label: '营地' },
      { value: 'RENTER', label: '租客' }
    ]
  },
  {
    key: 'status',
    type: 'select',
    label: '状态',
    options: [
      { value: 1, label: '正常' },
      { value: 0, label: '已禁用' }
    ]
  },
  { key: 'keyword', type: 'input', label: '账号 / 姓名 / 手机' }
]

const columns = [
  { label: '账号', slot: 'user', minWidth: 170 },
  { label: '角色', slot: 'role', minWidth: 100 },
  { label: '手机号', prop: 'phone', minWidth: 130 },
  { label: '归属', slot: 'scope', minWidth: 100 },
  { label: '岗位', prop: 'position', minWidth: 110 },
  { label: '状态', slot: 'status', minWidth: 90 },
  { label: '最后登录', prop: 'lastLoginAt', minWidth: 150, formatter: (r) => fmtTime(r.lastLoginAt) }
]

function create() {
  form.value = { username: '', realName: '', phone: '', roleCode: 'STORE', storeId: null, campId: null, position: '', status: 1 }
  visible.value = true
}

function edit(row) {
  form.value = { ...row }
  visible.value = true
}

function onRole(role) {
  if (role !== 'STORE') form.value.storeId = null
  if (role !== 'CAMP') form.value.campId = null
}

async function submit() {
  if (!form.value.username || !form.value.roleCode) {
    ElMessage.warning('账号与角色必填')
    return
  }
  saving.value = true
  try {
    await api.platform.saveUser(form.value)
    ElMessage.success('已保存')
    visible.value = false
    table.value.reload(1)
  } finally {
    saving.value = false
  }
}

async function toggle(row) {
  await api.platform.userStatus(row.id, { status: row.status === 1 ? 0 : 1 })
  ElMessage.success('状态已更新')
  table.value.reload(table.value.query.page)
}

async function reset(row) {
  await ElMessageBox.confirm(`将 ${row.username} 的密码重置为 123456？`, '重置密码', { type: 'warning' })
  await api.platform.resetPwd(row.id)
  ElMessage.success('密码已重置为 123456')
}

onMounted(async () => {
  const [s, c] = await Promise.all([
    api.platform.users({ roleCode: 'STORE', page: 1, size: 100 }),
    api.pile.camps()
  ])
  stores.value = s.records || []
  camps.value = c || []
})
</script>
