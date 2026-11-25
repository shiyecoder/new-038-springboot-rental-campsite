<template>
  <div>
    <div class="page-head">
      <div>
        <h2>公告管理</h2>
        <p>公告按角色定向推送；租客与门店只看到与自己相关的已发布公告。</p>
      </div>
    </div>

    <TablePage ref="table" :columns="columns" :fetch="api.platform.notices" :filters="filters" :ops-width="150">
      <template #title="{ row }">
        <div style="font-weight: 600">{{ row.title }}</div>
        <div class="small muted" style="max-width: 520px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap">
          {{ row.content }}
        </div>
      </template>
      <template #target="{ row }">
        <span class="tag-soft">{{ row.targetRole ? ROLE_LABEL[row.targetRole] || row.targetRole : '全体' }}</span>
      </template>
      <template #status="{ row }">
        <el-tag :type="NOTICE_TAG[row.publishStatus]" size="small" effect="light">{{ NOTICE_STATUS[row.publishStatus] }}</el-tag>
      </template>
      <template #ops="{ row }">
        <el-button link type="primary" @click="edit(row)">编辑</el-button>
        <el-button v-if="row.publishStatus !== 2" link type="danger" @click="offline(row)">下线</el-button>
      </template>
      <template #actions>
        <el-button type="primary" :icon="Plus" @click="create">新建公告</el-button>
      </template>
    </TablePage>

    <el-dialog v-model="visible" :title="form.id ? '编辑公告' : '新建公告'" width="620px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="标题" required>
          <el-input v-model="form.title" maxlength="80" show-word-limit />
        </el-form-item>
        <el-form-item label="正文" required>
          <el-input v-model="form.content" type="textarea" :rows="6" placeholder="公告正文，可用段落换行" />
        </el-form-item>
        <el-form-item label="推送对象">
          <el-select v-model="form.targetRole" placeholder="全体（不限制角色）" clearable style="width: 240px">
            <el-option label="全体（不限制角色）" :value="''" />
            <el-option label="租客" value="RENTER" />
            <el-option label="门店" value="STORE" />
            <el-option label="营地" value="CAMP" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.publishStatus">
            <el-radio :value="0">草稿</el-radio>
            <el-radio :value="1">立即发布</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import TablePage from '../../components/TablePage.vue'
import { api } from '../../api'
import { fmtTime, NOTICE_STATUS, NOTICE_TAG } from '../../utils/format'
import { ROLE_LABEL } from '../../store/user'

const table = ref(null)
const visible = ref(false)
const saving = ref(false)
const form = ref({})

const filters = [
  {
    key: 'publishStatus',
    type: 'select',
    label: '状态',
    options: [
      { value: 0, label: '草稿' },
      { value: 1, label: '已发布' },
      { value: 2, label: '已下线' }
    ]
  },
  { key: 'keyword', type: 'input', label: '标题关键词' }
]

const columns = [
  { label: '公告', slot: 'title', minWidth: 320 },
  { label: '推送对象', slot: 'target', minWidth: 100 },
  { label: '状态', slot: 'status', minWidth: 90 },
  { label: '发布时间', prop: 'publishAt', minWidth: 150, formatter: (r) => fmtTime(r.publishAt) },
  { label: '创建人', prop: 'createByName', minWidth: 90 }
]

function create() {
  form.value = { title: '', content: '', targetRole: '', publishStatus: 1 }
  visible.value = true
}

function edit(row) {
  form.value = { ...row, targetRole: row.targetRole || '' }
  visible.value = true
}

async function submit() {
  if (!form.value.title || !form.value.content) {
    ElMessage.warning('标题与正文必填')
    return
  }
  saving.value = true
  try {
    await api.platform.saveNotice(form.value)
    ElMessage.success('已保存')
    visible.value = false
    table.value.reload(1)
  } finally {
    saving.value = false
  }
}

async function offline(row) {
  await api.platform.deleteNotice(row.id)
  ElMessage.success('公告已下线')
  table.value.reload(1)
}
</script>
