<template>
  <div v-if="d.id">
    <div class="page-head">
      <div>
        <h2>订单详情</h2>
        <p class="mono">{{ d.orderNo }}</p>
      </div>
      <el-button plain @click="$router.back()">返回</el-button>
    </div>

    <div class="detail-wrap">
      <div>
        <div class="card">
          <div style="display: flex; gap: 16px">
            <img :src="d.coverImage || d.rv?.coverImage" style="width: 180px; height: 128px; object-fit: cover; border-radius: 10px" />
            <div style="flex: 1">
              <div style="display: flex; justify-content: space-between">
                <b style="font-size: 17px">{{ d.rvModel }}</b>
                <el-tag :type="ORDER_TAG[d.status]" effect="light">{{ ORDER_STATUS[d.status] }}</el-tag>
              </div>
              <div class="small muted" style="margin: 6px 0">{{ d.plateNo }} · {{ d.rv?.category }} · {{ d.rv?.seats }} 座 / {{ d.rv?.beds }} 床</div>
              <div class="small">取车 {{ d.startDate }} · 还车 {{ d.endDate }}（{{ d.days }} 天）</div>
              <div class="small muted">门店 {{ d.storeName }} · 下单 {{ fmtTime(d.createTime) }}</div>
            </div>
          </div>
        </div>

        <div class="card">
          <div class="card-head"><div class="card-title">费用明细</div></div>
          <el-table :data="fees" size="small" :show-header="false">
            <el-table-column prop="k" label="项目" min-width="200" />
            <el-table-column prop="v" label="金额" min-width="140" align="right">
              <template #default="{ row }">
                <span :class="row.strong ? 'price' : ''">{{ row.v }}</span>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <div class="card">
          <div class="card-head">
            <div class="card-title">取还车验车</div>
            <span class="card-sub">损伤定责依据</span>
          </div>
          <div v-if="!d.inspections?.length" class="empty-tip">门店尚未提交验车记录</div>
          <div v-for="i in d.inspections" :key="i.id" style="margin-bottom: 14px">
            <div style="display: flex; justify-content: space-between">
              <b>{{ i.type === 1 ? '取车验车' : '还车验车' }}</b>
              <span class="small muted">{{ fmtTime(i.inspectTime) }}</span>
            </div>
            <div class="small" style="margin: 6px 0">里程 {{ i.mileage }} km · 油量 {{ i.fuel }}% · 损伤：{{ i.damages || '无' }}</div>
            <div class="shot-wall">
              <img v-for="(img, idx) in i.images" :key="idx" :src="img" />
            </div>
          </div>
        </div>

        <div class="card">
          <div class="card-head">
            <div class="card-title">营地水电消费</div>
            <span class="card-sub">按电量计费，已计入订单</span>
          </div>
          <el-table :data="d.usages || []" size="small" empty-text="本次行程未使用营地桩位">
            <el-table-column prop="pileNo" label="桩号" min-width="80" />
            <el-table-column label="开始" min-width="140" :formatter="(r) => fmtTime(r.startTime)" />
            <el-table-column label="结束" min-width="140" :formatter="(r) => (r.endTime ? fmtTime(r.endTime) : '进行中')" />
            <el-table-column prop="kwh" label="电量" min-width="90" :formatter="(r) => (r.kwh === null ? '—' : r.kwh + ' kWh')" />
            <el-table-column label="费用" min-width="90" :formatter="(r) => (r.amount === null ? '—' : '¥' + money(r.amount))" />
          </el-table>
        </div>
      </div>

      <aside>
        <div class="side-box">
          <div class="small muted">{{ d.status >= 3 ? '应退押金' : '押金合计' }}</div>
          <div class="price-big">¥{{ money(d.status >= 3 ? d.expectedRefund : d.deposit) }}</div>
          <div class="small muted" style="margin-bottom: 14px">
            {{ d.depositReleaseDate ? '违章押金释放日 ' + d.depositReleaseDate : '还车后 30 天释放违章押金' }}
          </div>

          <el-button v-if="d.status === 0" type="primary" style="width: 100%" @click="pay">去支付</el-button>
          <el-button v-if="d.status === 0 || d.status === 1" style="width: 100%; margin: 8px 0 0" @click="cancel">取消订单</el-button>
          <el-button v-if="d.status === 2" type="primary" plain style="width: 100%" @click="$router.push('/renter/piles')">去营地补能</el-button>

          <div style="margin-top: 18px" class="small">
            <div style="font-weight: 600; margin-bottom: 8px">订单进度</div>
            <div v-for="(s, i) in steps" :key="i" class="tl-item">
              <div class="tl-dot" :class="{ gold: s.done }"></div>
              <div>
                <div class="tl-title">{{ s.title }}</div>
                <div class="tl-desc">{{ s.desc }}</div>
              </div>
            </div>
          </div>
        </div>

        <div v-if="d.violations?.length" class="side-box" style="position: static; margin-top: 14px">
          <div class="card-title" style="margin-bottom: 8px">违章记录</div>
          <div v-for="v in d.violations" :key="v.id" class="small" style="padding: 6px 0; border-bottom: 1px dashed var(--border)">
            <div>{{ v.reason }} · ¥{{ money(v.fine) }}</div>
            <div class="muted">{{ fmtTime(v.happenTime) }} {{ v.place }}</div>
          </div>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../../api'
import { fmtTime, money, ORDER_STATUS, ORDER_TAG } from '../../utils/format'

const route = useRoute()
const d = ref({})

async function load() {
  d.value = await api.order.detail(route.params.orderNo)
}

const fees = computed(() => {
  const o = d.value
  return [
    { k: '租金（' + (o.days || 0) + ' 天）', v: '¥' + money(o.amount) },
    { k: '押金', v: '¥' + money(o.deposit) },
    { k: '其中违章押金', v: '¥' + money(o.depositViolation) },
    { k: '营地水电费', v: '¥' + money(o.pileFee) },
    { k: '损伤扣款', v: '¥' + money(o.damageFee) },
    { k: '油量差额', v: '¥' + money(o.fuelFee) },
    { k: '超时费', v: '¥' + money(o.overtimeFee) },
    { k: '应退押金', v: '¥' + money(o.expectedRefund), strong: true }
  ]
})

const steps = computed(() => {
  const s = d.value.status
  return [
    { title: '提交订单', desc: fmtTime(d.value.createTime), done: true },
    { title: '支付租金与押金', desc: s >= 1 ? '已完成' : '待支付', done: s >= 1 },
    { title: '门店取车验车', desc: d.value.pickupTime ? fmtTime(d.value.pickupTime) : '待取车', done: !!d.value.pickupTime },
    { title: '还车验车', desc: d.value.returnTime ? fmtTime(d.value.returnTime) : '行程中', done: !!d.value.returnTime },
    { title: '押金结算', desc: s === 4 ? '已退还 ¥' + money(d.value.settlementAmount) : '还车后 30 天释放违章押金', done: s === 4 }
  ]
})

async function pay() {
  await api.order.pay(d.value.orderNo)
  ElMessage.success('支付成功')
  load()
}

async function cancel() {
  const { value } = await ElMessageBox.prompt('请填写取消原因', '取消订单', { inputValue: '行程变更' }).catch(() => ({ value: null }))
  if (value === null) return
  await api.order.cancel(d.value.orderNo, { reason: value })
  ElMessage.success('订单已取消')
  load()
}

onMounted(load)
</script>
