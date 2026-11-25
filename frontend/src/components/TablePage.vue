<template>
  <div class="card">
    <div class="toolbar">
      <template v-for="f in filters" :key="f.key">
        <el-select
          v-if="f.type === 'select'"
          v-model="query[f.key]"
          :placeholder="f.placeholder || f.label"
          clearable
          @change="reload(1)"
        >
          <el-option v-for="o in normalize(f.options)" :key="o.value" :label="o.label" :value="o.value" />
        </el-select>
        <el-input
          v-else-if="f.type === 'input'"
          v-model="query[f.key]"
          :placeholder="f.placeholder || f.label"
          clearable
          @keyup.enter="reload(1)"
          @clear="reload(1)"
        />
        <el-date-picker
          v-else-if="f.type === 'date'"
          v-model="query[f.key]"
          type="date"
          value-format="YYYY-MM-DD"
          :placeholder="f.placeholder || f.label"
          style="width: 168px"
          @change="reload(1)"
        />
      </template>
      <el-button type="primary" :icon="Search" @click="reload(1)">查询</el-button>
      <el-button :icon="Refresh" @click="reset">重置</el-button>
      <div class="spacer"></div>
      <slot name="actions"></slot>
    </div>

    <el-table v-loading="loading" :data="rows" stripe style="width: 100%" empty-text="暂无数据">
      <el-table-column
        v-for="c in columns"
        :key="c.prop || c.label"
        :prop="c.prop"
        :label="c.label"
        :align="c.align || 'left'"
        :min-width="c.minWidth"
        :show-overflow-tooltip="c.tooltip !== false"
      >
        <template #default="{ row, $index }">
          <slot v-if="c.slot" :name="c.slot" :row="row" :index="$index" />
          <span v-else-if="c.formatter">{{ c.formatter(row) }}</span>
          <span v-else>{{ row[c.prop] ?? '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column v-if="$slots.ops" label="操作" :min-width="opsWidth" fixed="right" align="right">
        <template #default="{ row }">
          <slot name="ops" :row="row"></slot>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        background
        @current-change="load"
        @size-change="reload(1)"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Search, Refresh } from '@element-plus/icons-vue'

/**
 * 通用列表页：搜索条件 + 后端分页表格（需求 3：所有列表页必须后端分页，前端保留页码与每页条数）。
 * 表头不设固定 width，只用 min-width 按内容自适应（需求 4）。
 */
const props = defineProps({
  columns: { type: Array, required: true },
  fetch: { type: Function, required: true },
  filters: { type: Array, default: () => [] },
  size: { type: Number, default: 10 },
  opsWidth: { type: Number, default: 170 },
  params: { type: Object, default: () => ({}) }
})

// 供页面外部显示「共 N 条」等统计
const emit = defineEmits(['total'])

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ page: 1, size: props.size })

const normalize = (options) =>
  (options || []).map((o) => (typeof o === 'object' ? o : { value: o, label: o }))

async function load() {
  loading.value = true
  try {
    const data = await props.fetch({ ...query, ...props.params })
    rows.value = data.records || []
    total.value = data.total || 0
    emit('total', total.value)
  } finally {
    loading.value = false
  }
}

function reload(page) {
  query.page = page || 1
  load()
}

function reset() {
  props.filters.forEach((f) => (query[f.key] = f.type === 'date' ? null : ''))
  reload(1)
}

onMounted(load)

defineExpose({ reload, query })
</script>
