<template>
  <div>
    <div class="page-head">
      <div>
        <h2>角色权限</h2>
        <p>角色编码与业务代码绑定不可修改；菜单按角色分配，前端侧栏随登录角色动态生成。</p>
      </div>
    </div>

    <div class="card">
      <el-table v-loading="loading" :data="roles" stripe>
        <el-table-column label="角色" min-width="150">
          <template #default="{ row }">
            <b>{{ row.name }}</b>
            <div class="small muted">{{ row.code }}</div>
          </template>
        </el-table-column>
        <el-table-column label="账号数" prop="userCount" min-width="90" />
        <el-table-column label="权限点" min-width="320">
          <template #default="{ row }">
            <el-tag v-for="p in splitPermissions(row.permissions)" :key="p" size="small" effect="plain" style="margin: 2px 4px 2px 0">
              {{ p }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="职责说明" prop="remark" min-width="220" show-overflow-tooltip />
        <el-table-column label="操作" min-width="170" align="right" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="assign(row)">分配菜单</el-button>
            <el-button link @click="edit(row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="menuVisible" :title="'分配菜单 · ' + (current.name || '')" width="620px">
      <div class="tip-bar blue">勾选后该角色登录即可看到对应菜单；「菜单管理」不在可分配范围内，避免越权。</div>
      <el-tree
        ref="tree"
        :data="menuTree"
        node-key="id"
        show-checkbox
        default-expand-all
        :props="{ label: 'name', children: 'children' }"
        style="max-height: 420px; overflow: auto"
      >
        <template #default="{ data }">
          <span>{{ data.name }}</span>
          <span v-if="data.path" class="small muted" style="margin-left: 8px">{{ data.path }}</span>
        </template>
      </el-tree>
      <template #footer>
        <el-button @click="menuVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveMenus">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="editVisible" title="编辑角色" width="560px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="角色名称">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="权限点">
          <el-input v-model="form.permissions" type="textarea" :rows="3" placeholder='JSON 数组，如 ["rv:read","order:read"]' />
        </el-form-item>
        <el-form-item label="职责说明">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" @click="saveRole">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { api } from '../../api'

const roles = ref([])
const menuTree = ref([])
const loading = ref(false)
const saving = ref(false)
const menuVisible = ref(false)
const editVisible = ref(false)
const current = ref({})
const form = ref({})
const tree = ref(null)

const splitPermissions = (raw) => {
  if (!raw) return []
  return String(raw)
    .replace(/[\[\]"]/g, '')
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean)
}

/** 需求 12：分配菜单里隐藏「菜单管理」节点（含其子节点） */
function prune(nodes) {
  return (nodes || [])
    .filter((n) => n.name !== '菜单管理')
    .map((n) => ({ ...n, children: prune(n.children) }))
}

async function load() {
  loading.value = true
  try {
    roles.value = await api.platform.roles()
  } finally {
    loading.value = false
  }
}

async function assign(row) {
  current.value = row
  const data = await api.platform.menus()
  menuTree.value = prune(data.tree)
  menuVisible.value = true
  // 只回显叶子节点，父节点由 tree 自动推导半选状态
  const leafIds = new Set()
  const walk = (nodes) => nodes.forEach((n) => (n.children && n.children.length ? walk(n.children) : leafIds.add(n.id)))
  walk(menuTree.value)
  const checked = (row.menuIds || []).filter((id) => leafIds.has(id))
  setTimeout(() => tree.value && tree.value.setCheckedKeys(checked), 30)
}

async function saveMenus() {
  saving.value = true
  try {
    const ids = [...tree.value.getCheckedKeys(), ...tree.value.getHalfCheckedKeys()]
    await api.platform.saveRoleMenus(current.value.id, { menuIds: ids })
    ElMessage.success('菜单权限已更新，重新登录后生效')
    menuVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

function edit(row) {
  form.value = { ...row }
  editVisible.value = true
}

async function saveRole() {
  await api.platform.saveRole(form.value)
  ElMessage.success('已保存')
  editVisible.value = false
  load()
}

onMounted(load)
</script>
