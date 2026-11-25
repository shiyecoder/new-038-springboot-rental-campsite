<template>
  <div>
    <div class="page-head">
      <div>
        <h2>订单监管</h2>
        <p>全平台租车订单，按状态与订单号检索；可展开查看验车、桩位计费与违章明细。</p>
      </div>
      <el-tag effect="plain" round>共 {{ total }} 单</el-tag>
    </div>

    <TablePage ref="table" :columns="columns" :fetch="api.platform.orders" :filters="filters" :ops-width="100" @total="onTotal">
      <template #order="{ row }">
        <div class="mono">{{ row.orderNo }}</div>
        <div class="small muted">{{ row.customerName }} · {{ row.customerPhone }}</div>
      </template>
      <template #rv="{ row }">
        <div>{{ row.rvModel }}</div>
        <div class="small muted">{{ row.plateNo }}</div>
      </template>
      <template #period="{ row }">
        <div class="small">{{ row.startDate }} → {{ row.endDate }}</div>
        <div class="small muted">{{ row.days }} 天</div>
      </template>
      <template #amount="{ row }">
        <div class="price">¥{{ money(row.amount) }}</div>
        <div class="small muted">押金 ¥{{ money(row.deposit) }}</div>
      </template>
      <template #pile="{ row }">
        <span class="small">¥{{ money(row.pileFee) }}</span>
      </template>
      <template #status="{ row }">
        <el-tag :type="ORDER_TAG[row.status]" size="small" effect="light">{{ ORDER_STATUS[row.status] }}</el-tag>
      </template>
      <template #ops="{ row }">
        <el-button link type="primary" @click="open(row)">详情</el-button>
      </template>
    </TablePage>

    <el-drawer v-model="drawer" :title="detail.orderNo || '订单详情'" size="560px">
      <div v-if="detail.id">
        <div class="card" style="box-shadow: none; border: 1px solid var(--border)">
          <div class="info-list">
            <div><div class="k">租客</div><div class="v">{{ detail.customerName }} · {{ detail.customerPhone }}</div></div>
            <div><div class="k">门店</div><div class="v">{{ detail.storeName }}</div></div>
            <div><div class="k">车辆</div><div class="v">{{ detail.rvModel }} · {{ detail.plateNo }}</div></div>
            <div><div class="k">租期</div><div class="v">{{ detail.startDate }} → {{ detail.endDate }}（{{ detail.days }} 天）</div></div>
            <div><div class="k">租金</div><div class="v price">¥{{ money(detail.amount) }}</div></div>
            <div><div class="k">押金</div><div class="v">¥{{ money(detail.deposit) }}</div></div>
            <div><div class="k">营地水电</div><div class="v">¥{{ money(detail.pileFee) }}</div></div>
            <div><div class="k">损伤 / 油量 / 超时</div><div class="v">¥{{ money(detail.damageFee) }} / ¥{{ money(detail.fuelFee) }} / ¥{{ money(detail.overtimeFee) }}</div></div>
            <div><div class="k">违章押金释放日</div><div class="v">{{ detail.depositReleaseDate || '—' }}</div></div>
            <div><div class="k">应退押金</div><div class="v price">¥{{ money(detail.expectedRefund) }}</div></div>
          </div>
        </div>

        <h4 style="margin: 18px 0 10px">验车记录</h4>
        <div v-if="!detail.inspections?.length" class="empty-tip">暂无验车记录</div>
        <div v-for="i in detail.inspections" :key="i.id" class="card" style="box-shadow: none; border: 1px solid var(--border); margin-bottom: 10px">
          <div style="display: flex; justify-content: space-between">
            <b>{{ i.type === 1 ? '取车验车' : '还车验车' }}</b>
            <span class="small muted">{{ fmtTime(i.inspectTime) }}</span>
          </div>
          <div class="small" style="margin: 6px 0">里程 {{ i.mileage }} km · 油量 {{ i.fuel }}% · 损伤：{{ i.damages || '无' }}</div>
          <div class="shot-wall">
            <img v-for="(img, idx) in i.images" :key="idx" :src="img" alt="验车照片" />
          </div>
        </div>

        <h4 style="margin: 18px 0 10px">营地桩位计费</h4>
        <el-table :data="detail.usages || []" size="small">
          <el-table-column prop="pileNo" label="桩号" min-width="80" />
          <el-table-column prop="startTime" label="开始" min-width="140" :formatter="(r) => fmtTime(r.startTime)" />
          <el-table-column prop="kwh" label="电量" min-width="80" />
          <el-table-column prop="amount" label="费用" min-width="80" :formatter="(r) => '¥' + money(r.amount)" />
        </el-table>

        <h4 style="margin: 18px 0 10px">违章</h4>
        <el-table :data="detail.violations || []" size="small" empty-text="无违章">
          <el-table-column prop="happenTime" label="时间" min-width="140" :formatter="(r) => fmtTime(r.happenTime)" />
          <el-table-column prop="place" label="地点" min-width="120" />
          <el-table-column prop="reason" label="事由" min-width="120" />
          <el-table-column prop="fine" label="罚款" min-width="80" :formatter="(r) => '¥' + money(r.fine)" />
        </el-table>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import TablePage from '../../components/TablePage.vue'
import { api } from '../../api'
import { fmtTime, money, ORDER_STATUS, ORDER_TAG } from '../../utils/format'

const table = ref(null)
const drawer = ref(false)
const detail = ref({})
const total = ref(0)

const filters = [
  {
    key: 'status',
    type: 'select',
    label: '订单状态',
    options: [0, 1, 2, 3, 4, 5].map((i) => ({ value: i, label: ORDER_STATUS[i] }))
  },
  { key: 'keyword', type: 'input', label: '订单号' }
]

const columns = [
  { label: '订单', slot: 'order', minWidth: 180 },
  { label: '车辆', slot: 'rv', minWidth: 140 },
  { label: '租期', slot: 'period', minWidth: 170 },
  { label: '租金 / 押金', slot: 'amount', minWidth: 130 },
  { label: '营地费', slot: 'pile', minWidth: 80 },
  { label: '状态', slot: 'status', minWidth: 90 },
  { label: '下单时间', prop: 'createTime', minWidth: 150, formatter: (r) => fmtTime(r.createTime) }
]

function onTotal(t) {
  total.value = t
}

async function open(row) {
  detail.value = await api.platform.order(row.orderNo)
  drawer.value = true
}
</script>
