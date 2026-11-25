<template>
  <div>
    <div class="page-head">
      <div>
        <h2>桩位管理</h2>
        <p>桩位状态实时反映现场：空闲可插枪启动，使用中不可被其他订单占用，故障需先恢复才能启用。</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="create">新增桩位</el-button>
    </div>

    <div class="card" style="margin-bottom: 14px">
      <div class="card-head">
        <div class="card-title">桩位地图</div>
        <div class="legend">
          <span><i style="background: #3E8A6B"></i>空闲</span>
          <span><i style="background: #B8801F"></i>使用中</span>
          <span><i style="background: #C0563F"></i>故障</span>
        </div>
      </div>
      <div class="pile-map">
        <div
          v-for="p in tiles"
          :key="p.id"
          class="pile-tile"
          :class="p.status === 0 ? 'idle' : p.status === 1 ? 'busy' : 'fault'"
          @click="select(p)"
        >
          <div class="pile-no">{{ p.pileNo }}</div>
          <div class="pile-type">{{ PILE_TYPE[p.type] }} · {{ p.pricePerKwh ? '¥' + p.pricePerKwh + '/kWh' : '¥' + p.pricePerTon + '/吨' }}</div>
          <div class="pile-state" :style="{ color: p.status === 0 ? '#3E8A6B' : p.status === 1 ? '#B8801F' : '#C0563F' }">
            {{ PILE_STATUS[p.status] }}
          </div>
        </div>
      </div>
    </div>

    <TablePage ref="table" :columns="columns" :fetch="api.camp.piles" :filters="filters" :ops-width="220">
      <template #no="{ row }">
        <b>{{ row.pileNo }}</b>
        <div class="small muted">{{ PILE_TYPE[row.type] }}</div>
      </template>
      <template #price="{ row }">
        <span class="small">电 ¥{{ money(row.pricePerKwh) }}/kWh</span>
        <div class="small muted">水 ¥{{ money(row.pricePerTon) }}/吨</div>
      </template>
      <template #status="{ row }">
        <el-tag :type="PILE_TAG[row.status]" size="small" effect="light">{{ PILE_STATUS[row.status] }}</el-tag>
        <div v-if="row.status === 1" class="small muted">{{ row.usingUser }} · {{ fmtTime(row.startTime) }}</div>
      </template>
      <template #ops="{ row }">
        <el-button v-if="row.status === 0" link type="primary" @click="start(row)">启动充电</el-button>
        <el-button v-if="row.status === 1" link type="warning" @click="stop(row)">结束充电</el-button>
        <el-button v-if="row.status !== 1" link @click="mark(row)">{{ row.status === 2 ? '恢复空闲' : '标记故障' }}</el-button>
        <el-button link @click="edit(row)">编辑</el-button>
      </template>
    </TablePage>

    <el-dialog v-model="visible" :title="form.id ? '编辑桩位' : '新增桩位'" width="560px">
      <el-form :model="form" label-width="96px">
        <el-form-item label="桩号" required>
          <el-input v-model="form.pileNo" placeholder="如 A-13" />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="form.type" style="width: 220px">
            <el-option label="电桩" :value="1" />
            <el-option label="水桩" :value="2" />
            <el-option label="水电一体" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="电价（元/kWh）">
          <el-input v-model="form.pricePerKwh" placeholder="1.80" style="width: 220px" />
        </el-form-item>
        <el-form-item label="水价（元/吨）">
          <el-input v-model="form.pricePerTon" placeholder="5.00" style="width: 220px" />
        </el-form-item>
        <el-form-item label="接口规格">
          <el-input v-model="form.connector" placeholder="如 220V 16A / 32A" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="startVisible" title="启动充电" width="460px">
      <div class="tip-bar blue">桩位 {{ form.pileNo }} · {{ PILE_TYPE[form.type] }}，插枪即开始计时计费。</div>
      <el-form :model="run" label-width="90px">
        <el-form-item label="关联订单">
          <el-input v-model="run.orderNo" placeholder="选填，填租车订单号" />
        </el-form-item>
        <el-form-item label="使用人">
          <span class="small muted">按当前登录账号记录</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="startVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doStart">开始计费</el-button>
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
import { fmtTime, money, PILE_STATUS, PILE_TAG, PILE_TYPE } from '../../utils/format'

const table = ref(null)
const tiles = ref([])
const visible = ref(false)
const startVisible = ref(false)
const saving = ref(false)
const form = ref({})
const run = ref({ orderNo: '' })

const filters = [
  {
    key: 'status',
    type: 'select',
    label: '桩位状态',
    options: [
      { value: 0, label: '空闲' },
      { value: 1, label: '使用中' },
      { value: 2, label: '故障' }
    ]
  },
  { key: 'keyword', type: 'input', label: '桩号' }
]

const columns = [
  { label: '桩号', slot: 'no', minWidth: 100 },
  { label: '价格', slot: 'price', minWidth: 150 },
  { label: '接口', prop: 'connector', minWidth: 150 },
  { label: '累计电量', prop: 'totalKwh', minWidth: 110, formatter: (r) => r.totalKwh + ' kWh' },
  { label: '状态', slot: 'status', minWidth: 170 }
]

async function loadTiles() {
  const res = await api.pile.status({})
  tiles.value = (res.records || []).filter((p) => p.campId === tilesCampId)
}
const tilesCampId = ref(null)

async function init() {
  const info = await api.camp.info()
  tilesCampId.value = info.id
  await loadTiles()
}

function create() {
  form.value = { pileNo: '', type: 3, pricePerKwh: '1.80', pricePerTon: '5.00', connector: '220V 16A / 32A', remark: '' }
  visible.value = true
}

function edit(row) {
  form.value = { ...row }
  visible.value = true
}

async function submit() {
  if (!form.value.pileNo) {
    ElMessage.warning('桩号必填')
    return
  }
  saving.value = true
  try {
    await api.camp.savePile(form.value)
    ElMessage.success('已保存')
    visible.value = false
    table.value.reload(1)
    loadTiles()
  } finally {
    saving.value = false
  }
}

function select(p) {
  form.value = { ...p }
  if (p.status === 0) {
    startVisible.value = true
    run.value = { orderNo: '' }
  }
}

function start(row) {
  form.value = { ...row }
  run.value = { orderNo: '' }
  startVisible.value = true
}

async function doStart() {
  saving.value = true
  try {
    await api.pile.start({ pileNo: form.value.pileNo, orderNo: run.value.orderNo || undefined })
    ElMessage.success('已开始计费')
    startVisible.value = false
    table.value.reload(table.value.query.page)
    loadTiles()
  } finally {
    saving.value = false
  }
}

async function stop(row) {
  const res = await api.pile.stop({ usageId: row.usageId })
  ElMessage.success(`已结算 ${res.kwh} kWh，¥${money(res.amount)}`)
  table.value.reload(table.value.query.page)
  loadTiles()
}

async function mark(row) {
  const target = row.status === 2 ? 0 : 2
  await ElMessageBox.confirm(
    target === 2 ? '标记故障后该桩位不可启动充电，确认？' : '确认该桩位已修复并恢复空闲？',
    '桩位状态',
    { type: 'warning' }
  )
  await api.camp.pileStatus(row.id, { status: target })
  ElMessage.success('状态已更新')
  table.value.reload(table.value.query.page)
  loadTiles()
}

onMounted(init)
</script>
