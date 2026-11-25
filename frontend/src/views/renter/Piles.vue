<template>
  <div>
    <div class="page-head">
      <div>
        <h2>营地桩位</h2>
        <p>桩位状态实时同步：空闲可直接插枪启动，使用中不可被其他订单占用，故障桩暂不可用。</p>
      </div>
      <el-select v-model="campId" style="width: 220px" @change="loadPiles">
        <el-option v-for="c in camps" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
    </div>

    <div class="card" style="margin-bottom: 16px">
      <div class="card-head">
        <div class="card-title">{{ currentCamp.name || '营地' }} · 桩位地图</div>
        <div class="legend">
          <span><i style="background: #3E8A6B"></i>空闲 {{ stat.idle || 0 }}</span>
          <span><i style="background: #B8801F"></i>使用中 {{ stat.busy || 0 }}</span>
          <span><i style="background: #C0563F"></i>故障 {{ stat.fault || 0 }}</span>
        </div>
      </div>
      <div class="small muted" style="margin-bottom: 10px">{{ currentCamp.address }} · {{ currentCamp.openTime }}</div>
      <div class="pile-map">
        <div
          v-for="p in piles"
          :key="p.id"
          class="pile-tile"
          :class="p.status === 0 ? 'idle' : p.status === 1 ? 'busy' : 'fault'"
          @click="clickPile(p)"
        >
          <div class="pile-no">{{ p.pileNo }}</div>
          <div class="pile-type">{{ PILE_TYPE[p.type] }}</div>
          <div class="pile-state" :style="{ color: p.status === 0 ? '#3E8A6B' : p.status === 1 ? '#B8801F' : '#C0563F' }">
            {{ PILE_STATUS[p.status] }}
          </div>
          <div v-if="p.status === 1" class="small muted">{{ p.usingUser }} · {{ p.runningHours }}h</div>
        </div>
      </div>
    </div>

    <div class="card">
      <div class="card-head">
        <div class="card-title">我的充电记录</div>
        <span class="card-sub">费用计入关联订单</span>
      </div>
      <el-table :data="usages" size="small" empty-text="还没有充电记录">
        <el-table-column prop="usageNo" label="单号" min-width="160">
          <template #default="{ row }"><span class="mono">{{ row.usageNo }}</span></template>
        </el-table-column>
        <el-table-column prop="pileNo" label="桩号" min-width="80" />
        <el-table-column prop="campName" label="营地" min-width="110" />
        <el-table-column label="开始" min-width="140" :formatter="(r) => fmtTime(r.startTime)" />
        <el-table-column label="结束" min-width="140" :formatter="(r) => (r.endTime ? fmtTime(r.endTime) : '进行中')" />
        <el-table-column prop="kwh" label="电量" min-width="90" :formatter="(r) => (r.kwh === null ? '—' : r.kwh + ' kWh')" />
        <el-table-column label="费用" min-width="90" :formatter="(r) => (r.amount === null ? '—' : '¥' + money(r.amount))" />
        <el-table-column label="操作" min-width="90" align="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 1" link type="warning" @click="stop(row)">结束充电</el-button>
            <span v-else class="small muted">已结算</span>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="page" :page-size="size" :total="total" layout="total, prev, pager, next" background @current-change="loadUsages" />
      </div>
    </div>

    <el-dialog v-model="visible" :title="'启动充电 · ' + form.pileNo" width="460px">
      <div class="tip-bar blue">{{ form.campName }} · {{ PILE_TYPE[form.type] }} · {{ form.pricePerKwh ? '¥' + form.pricePerKwh + '/kWh' : '¥' + form.pricePerTon + '/吨' }}</div>
      <el-form :model="run" label-width="96px">
        <el-form-item label="关联订单">
          <el-select v-model="run.orderNo" clearable placeholder="选填：选择租用中的订单" style="width: 100%">
            <el-option v-for="o in runningOrders" :key="o.orderNo" :label="o.orderNo + ' · ' + o.rvModel" :value="o.orderNo" />
          </el-select>
        </el-form-item>
        <el-form-item label="计费方式">
          <span class="small muted">插枪即开始计时，结束按电量 × 单价结算</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doStart">开始充电</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { api } from '../../api'
import { fmtTime, money, PILE_STATUS, PILE_TYPE } from '../../utils/format'

const camps = ref([])
const campId = ref(null)
const piles = ref([])
const stat = ref({})
const usages = ref([])
const page = ref(1)
const size = ref(5)
const total = ref(0)
const visible = ref(false)
const saving = ref(false)
const form = ref({})
const run = ref({ orderNo: '' })
const runningOrders = ref([])

const currentCamp = computed(() => camps.value.find((c) => c.id === campId.value) || {})

async function loadCamps() {
  camps.value = await api.pile.camps()
  if (camps.value.length) {
    campId.value = camps.value[0].id
    await loadPiles()
  }
}

async function loadPiles() {
  const res = await api.pile.status({ campId: campId.value })
  piles.value = res.records || []
  stat.value = res
}

async function loadUsages() {
  const res = await api.pile.myUsages({ page: page.value, size: size.value })
  usages.value = res.records || []
  total.value = res.total || 0
}

async function loadRunningOrders() {
  const res = await api.order.my({ status: 2, page: 1, size: 20 })
  runningOrders.value = res.records || []
}

function clickPile(p) {
  if (p.status === 2) {
    ElMessage.warning('该桩位故障维修中，请换一个空闲桩位')
    return
  }
  if (p.status === 1) {
    ElMessage.info('该桩位正在使用中' + (p.usingUser ? '：' + p.usingUser : ''))
    return
  }
  form.value = { ...p }
  run.value = { orderNo: runningOrders.value.length ? runningOrders.value[0].orderNo : '' }
  visible.value = true
}

async function doStart() {
  saving.value = true
  try {
    await api.pile.start({ pileNo: form.value.pileNo, orderNo: run.value.orderNo || undefined })
    ElMessage.success('已开始充电，结束时按电量结算')
    visible.value = false
    await loadPiles()
    await loadUsages()
  } finally {
    saving.value = false
  }
}

async function stop(row) {
  const res = await api.pile.stop({ usageId: row.id })
  ElMessage.success(`已结束充电：${res.kwh} kWh，¥${money(res.amount)}`)
  await loadPiles()
  await loadUsages()
}

onMounted(async () => {
  await loadCamps()
  await loadUsages()
  await loadRunningOrders()
})
</script>
