<template>
  <div>
    <div class="page-head">
      <div>
        <h2>菜单管理</h2>
        <p>两级菜单结构；排序值越小越靠前，隐藏后该菜单不在侧栏出现但仍可被授权。</p>
      </div>
    </div>

    <div class="card">
      <div class="toolbar">
        <el-radio-group v-model="roleFilter" @change="load">
          <el-radio-button value="">全部菜单</el-radio-button>
          <el-radio-button value="platform">平台</el-radio-button>
          <el-radio-button value="store">门店</el-radio-button>
          <el-radio-button value="camp">营地</el-radio-button>
          <el-radio-button value="renter">租客</el-radio-button>
        </el-radio-group>
        <div class="spacer"></div>
        <span class="small muted">共 {{ flatCount }} 项</span>
      </div>

      <el-table
        v-loading="loading"
        :data="rows"
        row-key="id"
        :tree-props="{ children: 'children' }"
        default-expand-all
        stripe
      >
        <el-table-column label="菜单名称" min-width="220">
          <template #default="{ row }">
            <span :style="{ fontWeight: row.parentId === 0 ? 600 : 400 }">{{ row.name }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="path" label="路由" min-width="200">
          <template #default="{ row }">
            <span class="mono">{{ row.path || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="icon" label="图标" min-width="110" />
        <el-table-column prop="sort" label="排序" min-width="80" />
        <el-table-column label="显示" min-width="90">
          <template #default="{ row }">
            <el-tag :type="row.visible === 1 ? 'success' : 'info'" size="small" effect="plain">
              {{ row.visible === 1 ? '显示' : '隐藏' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="100" align="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="edit(row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="visible" title="编辑菜单" width="520px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="菜单名称">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="路由">
          <el-input v-model="form.path" placeholder="可留空，表示仅作为分组" />
        </el-form-item>
        <el-form-item label="图标标识">
          <el-input v-model="form.icon" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" :max="99" />
        </el-form-item>
        <el-form-item label="是否显示">
          <el-switch v-model="form.visible" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { api } from '../../api'

const rows = ref([])
const loading = ref(false)
const visible = ref(false)
const roleFilter = ref('')
const form = ref({})

const flatCount = computed(() => {
  let n = 0
  const walk = (list) => list.forEach((i) => { n++; if (i.children) walk(i.children) })
  walk(rows.value)
  return n
})

/**
 * 需求 12：菜单管理里隐藏「菜单管理」自身选项，避免误改把入口改没；
 * 同时按角色分组筛选，便于核对每个角色的侧栏。
 */
function prune(nodes) {
  return (nodes || [])
    .filter((n) => n.name !== '菜单管理')
    .map((n) => ({ ...n, children: prune(n.children) }))
}

function filterByRole(tree) {
  // 根节点按 id 排序（平台 1x → 门店 3x → 营地 4x → 租客 5x），子节点按 sort
  const sorted = [...tree]
    .sort((a, b) => a.id - b.id)
    .map((n) => ({ ...n, children: [...(n.children || [])].sort((a, b) => a.sort - b.sort) }))
  if (!roleFilter.value) return sorted
  const range = {
    platform: [10, 29],
    store: [30, 39],
    camp: [40, 49],
    renter: [50, 59]
  }[roleFilter.value]
  if (!range) return sorted
  return sorted.filter((n) => n.id >= range[0] && n.id <= range[1])
}

async function load() {
  loading.value = true
  try {
    const data = await api.platform.menus()
    rows.value = filterByRole(prune(data.tree))
  } finally {
    loading.value = false
  }
}

function edit(row) {
  form.value = { id: row.id, name: row.name, path: row.path, icon: row.icon, sort: row.sort, visible: row.visible }
  visible.value = true
}

async function submit() {
  await api.platform.saveMenu(form.value)
  ElMessage.success('已保存，刷新后生效')
  visible.value = false
  load()
}

onMounted(load)
</script>
