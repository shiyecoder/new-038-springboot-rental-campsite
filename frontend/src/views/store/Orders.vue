<template>
  <div>
    <div class="page-head">
      <div>
        <h2>订单与取还车</h2>
        <p>取车必须先提交取车验车（车身四角 + 仪表盘），驾照未通过核验不可取车；还车验车定损从押金扣除。</p>
      </div>
    </div>

    <TablePage ref="table" :columns="columns" :fetch="api.store.orders" :filters="filters" :ops-width="200">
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
      <template #status="{ row }">
        <el-tag :type="ORDER_TAG[row.status]" size="small" effect="light">{{ ORDER_STATUS[row.status] }}</el-tag>
      </template>
      <template #ops="{ row }">
        <el-button link type="primary" @click="openDetail(row)">详情</el-button>
        <el-button v-if="row.status === 1" link type="success" @click="openPickup(row)">取车</el-button>
        <el-button v-if="row.status === 2" link type="warning" @click="openReturn(row)">还车</el-button>
      </template>
    </TablePage>

    <!-- 订单详情 -->
    <el-drawer v-model="drawer" :title="detail.orderNo || '订单详情'" size="560px">
      <div v-if="detail.id">
        <div class="card" style="box-shadow: none; border: 1px solid var(--border)">
          <div class="info-list">
            <div><div class="k">租客</div><div class="v">{{ detail.customerName }}</div></div>
            <div><div class="k">联系电话</div><div class="v">{{ detail.customerPhone }}</div></div>
            <div><div class="k">车辆</div><div class="v">{{ detail.rvModel }} · {{ detail.plateNo }}</div></div>
            <div><div class="k">租期</div><div class="v">{{ detail.startDate }} → {{ detail.endDate }}</div></div>
            <div><div class="k">租金</div><div class="v price">¥{{ money(detail.amount) }}</div></div>
            <div><div class="k">押金</div><div class="v">¥{{ money(detail.deposit) }}</div></div>
            <div><div class="k">取车时间</div><div class="v">{{ fmtTime(detail.pickupTime) }}</div></div>
            <div><div class="k">还车时间</div><div class="v">{{ fmtTime(detail.returnTime) }}</div></div>
            <div><div class="k">营地水电</div><div class="v">¥{{ money(detail.pileFee) }}</div></div>
            <div><div class="k">应退押金</div><div class="v price">¥{{ money(detail.expectedRefund) }}</div></div>
          </div>
        </div>
        <h4 style="margin: 16px 0 8px">验车记录</h4>
        <div v-if="!detail.inspections?.length" class="empty-tip">暂无验车记录</div>
        <div v-for="i in detail.inspections" :key="i.id" class="card" style="box-shadow: none; border: 1px solid var(--border); margin-bottom: 10px">
          <div style="display: flex; justify-content: space-between">
            <b>{{ i.type === 1 ? '取车验车' : '还车验车' }}</b>
            <span class="small muted">{{ fmtTime(i.inspectTime) }}</span>
          </div>
          <div class="small" style="margin: 6px 0">里程 {{ i.mileage }} km · 油量 {{ i.fuel }}% · 损伤：{{ i.damages || '无' }}</div>
          <div class="shot-wall">
            <img v-for="(img, idx) in i.images" :key="idx" :src="img" />
          </div>
        </div>
        <h4 style="margin: 16px 0 8px">营地计费</h4>
        <el-table :data="detail.usages || []" size="small" empty-text="无营地消费">
          <el-table-column prop="pileNo" label="桩号" min-width="70" />
          <el-table-column label="开始" min-width="130" :formatter="(r) => fmtTime(r.startTime)" />
          <el-table-column prop="kwh" label="电量" min-width="70" />
          <el-table-column label="费用" min-width="80" :formatter="(r) => '¥' + money(r.amount)" />
        </el-table>
      </div>
    </el-drawer>

    <!-- 取车 -->
    <el-dialog v-model="pickupVisible" title="办理取车" width="640px" top="5vh">
      <div class="tip-bar blue">订单 {{ form.orderNo }} · {{ form.rvModel }} {{ form.plateNo }}</div>
      <el-form :model="form" label-width="96px">
        <el-form-item label="取车照片" required>
          <div style="display: flex; gap: 8px; flex-wrap: wrap; align-items: center">
            <img v-for="(img, i) in images" :key="i" :src="img" style="width: 84px; height: 63px; object-fit: cover; border-radius: 6px" />
            <el-upload :show-file-list="false" :http-request="uploadImage" accept="image/*">
              <el-button :icon="Plus" plain>上传（车身四角 + 仪表盘）</el-button>
            </el-upload>
          </div>
        </el-form-item>
        <el-form-item label="当前里程" required>
          <el-input v-model="form.mileage" placeholder="km" style="width: 200px" />
        </el-form-item>
        <el-form-item label="当前油量">
          <el-input v-model="form.fuel" placeholder="百分比 0-100" style="width: 200px" />
        </el-form-item>
        <el-form-item label="车况备注">
          <el-input v-model="form.damages" type="textarea" :rows="2" placeholder="如：左前轮毂轻微擦痕（既有损伤）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pickupVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doPickup">提交验车并取车</el-button>
      </template>
    </el-dialog>

    <!-- 还车 -->
    <el-dialog v-model="returnVisible" title="办理还车" width="680px" top="4vh">
      <div class="tip-bar">还车照片需与取车同角度，便于对比判定新增损伤；定损金额将从押金扣除。</div>
      <el-form :model="form" label-width="96px">
        <el-form-item label="还车照片" required>
          <div style="display: flex; gap: 8px; flex-wrap: wrap; align-items: center">
            <img v-for="(img, i) in images" :key="i" :src="img" style="width: 84px; height: 63px; object-fit: cover; border-radius: 6px" />
            <el-upload :show-file-list="false" :http-request="uploadImage" accept="image/*">
              <el-button :icon="Plus" plain>上传对比照片</el-button>
            </el-upload>
          </div>
        </el-form-item>
        <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 0 16px">
          <el-form-item label="还车里程" required>
            <el-input v-model="form.mileage" placeholder="km" />
          </el-form-item>
          <el-form-item label="还车油量">
            <el-input v-model="form.fuel" placeholder="%" />
          </el-form-item>
          <el-form-item label="新增损伤">
            <el-input v-model="form.damages" placeholder="无则留空" />
          </el-form-item>
          <el-form-item label="定损金额">
            <el-input v-model="form.damageFee" placeholder="元" />
          </el-form-item>
          <el-form-item label="油量差额">
            <el-input v-model="form.fuelFee" placeholder="元" />
          </el-form-item>
          <el-form-item label="超时费">
            <el-input v-model="form.overtimeFee" placeholder="元" />
          </el-form-item>
        </div>
      </el-form>
      <div class="tip-bar blue">
        违章押金将在还车后 30 天释放；期间有违章则从押金扣除并出具明细。
      </div>
      <template #footer>
        <el-button @click="returnVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doReturn">提交验车并还车</el-button>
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
import { fmtTime, money, ORDER_STATUS, ORDER_TAG } from '../../utils/format'

const table = ref(null)
const drawer = ref(false)
const detail = ref({})
const pickupVisible = ref(false)
const returnVisible = ref(false)
const saving = ref(false)
const images = ref([])
const form = ref({})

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
  { label: '车辆', slot: 'rv', minWidth: 150 },
  { label: '租期', slot: 'period', minWidth: 170 },
  { label: '租金 / 押金', slot: 'amount', minWidth: 130 },
  { label: '状态', slot: 'status', minWidth: 90 }
]

async function openDetail(row) {
  detail.value = await api.store.order(row.orderNo)
  drawer.value = true
}

function openPickup(row) {
  form.value = { orderNo: row.orderNo, orderId: row.id, rvModel: row.rvModel, plateNo: row.plateNo, mileage: '', fuel: row.fuel || 90, damages: '', type: 1 }
  images.value = []
  pickupVisible.value = true
}

function openReturn(row) {
  form.value = {
    orderNo: row.orderNo,
    rvModel: row.rvModel,
    plateNo: row.plateNo,
    mileage: '',
    fuel: '',
    damages: '',
    damageFee: '0',
    fuelFee: '0',
    overtimeFee: '0',
    type: 2,
    orderId: row.id
  }
  images.value = []
  returnVisible.value = true
}

async function uploadImage({ file }) {
  const res = await api.upload(file, 'inspection')
  images.value.push(res.url)
}

async function doPickup() {
  if (!images.value.length) {
    ElMessage.warning('请至少上传一张取车照片')
    return
  }
  if (!form.value.mileage) {
    ElMessage.warning('请填写当前里程')
    return
  }
  saving.value = true
  try {
    await api.order.inspection({
      orderId: form.value.orderId || (await api.store.order(form.value.orderNo)).id,
      type: 1,
      images: images.value,
      mileage: form.value.mileage,
      fuel: form.value.fuel || 0,
      damages: form.value.damages
    })
    await api.order.pickup({ orderNo: form.value.orderNo })
    ElMessage.success('取车完成，车辆状态已转为租用中')
    pickupVisible.value = false
    table.value.reload(table.value.query.page)
  } finally {
    saving.value = false
  }
}

async function doReturn() {
  if (!images.value.length) {
    ElMessage.warning('请至少上传一张还车对比照片')
    return
  }
  if (!form.value.mileage) {
    ElMessage.warning('请填写还车里程')
    return
  }
  saving.value = true
  try {
    const order = await api.store.order(form.value.orderNo)
    await api.order.inspection({
      orderId: order.id,
      type: 2,
      images: images.value,
      mileage: form.value.mileage,
      fuel: form.value.fuel || 0,
      damages: form.value.damages,
      damageFee: form.value.damageFee || 0
    })
    const res = await api.order.returnBack({
      orderNo: form.value.orderNo,
      fuelFee: form.value.fuelFee || 0,
      overtimeFee: form.value.overtimeFee || 0
    })
    ElMessage.success(`还车完成，预计退还押金 ¥${money(res.expectedRefund)}`)
    returnVisible.value = false
    table.value.reload(table.value.query.page)
  } finally {
    saving.value = false
  }
}
</script>
