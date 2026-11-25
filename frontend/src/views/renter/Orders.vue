<template>
  <div>
    <div class="page-head">
      <div>
        <h2>我的订单</h2>
        <p>待支付订单 30 分钟内未支付将释放档期；取车前 48 小时内取消需联系门店。</p>
      </div>
    </div>

    <div class="card" style="margin-bottom: 16px">
      <div class="toolbar" style="margin-bottom: 0">
        <el-radio-group v-model="status" @change="reload(1)">
          <el-radio-button value="">全部</el-radio-button>
          <el-radio-button v-for="(s, i) in ORDER_STATUS" :key="i" :value="String(i)">{{ s }}</el-radio-button>
        </el-radio-group>
        <div class="spacer"></div>
        <el-input v-model="keyword" placeholder="订单号" clearable style="width: 200px" @keyup.enter="reload(1)" />
      </div>
    </div>

    <div v-loading="loading">
      <div v-if="!rows.length && !loading" class="empty-tip">暂无订单，去「找房车」挑一台吧</div>
      <div v-for="o in rows" :key="o.id" class="card" style="margin-bottom: 12px">
        <div style="display: flex; gap: 16px">
          <img :src="o.coverImage" style="width: 148px; height: 106px; object-fit: cover; border-radius: 10px" />
          <div style="flex: 1; min-width: 0">
            <div style="display: flex; justify-content: space-between; align-items: center">
              <div>
                <b style="font-size: 15px">{{ o.rvModel }}</b>
                <span class="small muted" style="margin-left: 8px">{{ o.plateNo }}</span>
              </div>
              <el-tag :type="ORDER_TAG[o.status]" effect="light">{{ ORDER_STATUS[o.status] }}</el-tag>
            </div>
            <div class="small muted" style="margin: 6px 0">
              {{ o.startDate }} → {{ o.endDate }} · {{ o.days }} 天 · 门店 {{ o.storeName }}
            </div>
            <div class="small muted">订单号 {{ o.orderNo }} · 下单 {{ fmtTime(o.createTime) }}</div>
            <div style="display: flex; justify-content: space-between; align-items: flex-end; margin-top: 8px">
              <div>
                <span class="price" style="font-size: 18px">¥{{ money(o.amount) }}</span>
                <span class="small muted"> 租金 · 押金 ¥{{ money(o.deposit) }}</span>
                <span v-if="o.pileFee > 0" class="small muted"> · 营地费 ¥{{ money(o.pileFee) }}</span>
              </div>
              <div>
                <el-button v-if="o.status === 0" size="small" type="primary" @click="pay(o)">去支付</el-button>
                <el-button v-if="o.status === 0 || o.status === 1" size="small" @click="cancel(o)">取消订单</el-button>
                <el-button size="small" plain @click="$router.push('/renter/orders/' + o.orderNo)">订单详情</el-button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div class="pager">
      <el-pagination
        v-model:current-page="page"
        :page-size="size"
        :total="total"
        layout="total, prev, pager, next"
        background
        @current-change="load"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../../api'
import { fmtTime, money, ORDER_STATUS, ORDER_TAG } from '../../utils/format'

const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(5)
const status = ref('')
const keyword = ref('')
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const data = await api.order.my({ page: page.value, size: size.value, status: status.value || undefined, keyword: keyword.value || undefined })
    rows.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function reload(p) {
  page.value = p || 1
  load()
}

async function pay(o) {
  await ElMessageBox.confirm(`确认支付订单 ${o.orderNo}？租金 ¥${money(o.amount)} + 押金 ¥${money(o.deposit)}。`, '支付订单', {
    type: 'warning',
    confirmButtonText: '确认支付'
  })
  await api.order.pay(o.orderNo)
  ElMessage.success('支付成功，请按时到店取车')
  load()
}

async function cancel(o) {
  const { value } = await ElMessageBox.prompt('请填写取消原因', '取消订单', {
    inputPlaceholder: '如：行程变更',
    inputValue: '行程变更'
  }).catch(() => ({ value: null }))
  if (value === null) return
  await api.order.cancel(o.orderNo, { reason: value })
  ElMessage.success('订单已取消，档期已释放')
  load()
}

onMounted(load)
</script>
