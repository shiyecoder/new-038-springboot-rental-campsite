<template>
  <div v-if="rv.id">
    <div class="detail-wrap">
      <div>
        <div class="card" style="padding: 0; overflow: hidden">
          <img :src="activeImage" :alt="rv.model" style="width: 100%; aspect-ratio: 16/9; object-fit: cover; display: block" />
          <div style="display: flex; gap: 8px; padding: 10px 12px">
            <img
              v-for="(img, i) in images"
              :key="i"
              :src="img"
              style="width: 92px; height: 68px; object-fit: cover; border-radius: 6px; cursor: pointer; border: 2px solid transparent"
              :style="{ borderColor: img === activeImage ? '#2B4C7E' : 'transparent' }"
              @click="activeImage = img"
            />
          </div>
        </div>

        <div class="card">
          <div style="display: flex; justify-content: space-between; align-items: flex-start">
            <div>
              <h2 style="font-size: 22px">{{ rv.model }}</h2>
              <div class="small muted" style="margin-top: 4px">{{ rv.plateNo }} · {{ rv.category }} · 常驻 {{ rv.campName || '待定' }}</div>
            </div>
            <el-tag :type="rv.available ? 'success' : 'danger'" effect="light">{{ rv.available ? '所选日期可租' : '档期已占用' }}</el-tag>
          </div>

          <div class="info-list" style="margin-top: 16px">
            <div><div class="k">核载人数</div><div class="v">{{ rv.seats }} 人</div></div>
            <div><div class="k">床位</div><div class="v">{{ rv.beds }} 个</div></div>
            <div><div class="k">日租金</div><div class="v price">¥{{ money(rv.dailyPrice) }}</div></div>
            <div><div class="k">押金</div><div class="v">¥{{ money(rv.deposit) }}</div></div>
            <div><div class="k">当前里程</div><div class="v">{{ rv.mileage }} km</div></div>
            <div><div class="k">油量</div><div class="v">{{ rv.fuel }}%</div></div>
            <div><div class="k">保险到期</div><div class="v">{{ rv.insuranceExpire }}</div></div>
            <div><div class="k">所属门店</div><div class="v">{{ rv.storeName }}</div></div>
          </div>

          <div style="margin-top: 18px">
            <h4 style="margin-bottom: 8px">租车须知</h4>
            <div class="small muted" style="line-height: 1.95">
              1. 驾照需经门店核验通过后才能取车；<br />
              2. 取车时双方共同验车拍照（车身四角 + 仪表盘），记录里程与油量；<br />
              3. 还车验车发现新增损伤将从押金中扣除，需附对比照片；<br />
              4. 违章押金在还车后 30 天释放，期间有违章则扣除；<br />
              5. 行程中可使用营地水电桩，费用按电量计入订单。
            </div>
          </div>
        </div>
      </div>

      <aside class="side-box">
        <div style="font-size: 12px; color: var(--muted)">日租金</div>
        <div class="price-big">¥{{ money(rv.dailyPrice) }}<span> /天</span></div>
        <div class="small muted" style="margin: 4px 0 14px">押金 ¥{{ money(rv.deposit) }}（含违章押金）</div>

        <el-date-picker
          v-model="range"
          type="daterange"
          value-format="YYYY-MM-DD"
          start-placeholder="取车"
          end-placeholder="还车"
          style="width: 100%"
          @change="refresh"
        />

        <div class="info-list" style="grid-template-columns: 1fr; margin-top: 14px">
          <div><div class="k">租期</div><div class="v">{{ days }} 天</div></div>
          <div><div class="k">租金合计</div><div class="v price">¥{{ money(totalAmount) }}</div></div>
          <div><div class="k">押金</div><div class="v">¥{{ money(rv.deposit) }}</div></div>
        </div>

        <el-button
          type="primary"
          size="large"
          style="width: 100%; margin-top: 16px"
          :disabled="!rv.available || !range"
          :loading="submitting"
          @click="submit"
        >
          {{ rv.available ? '立即下单' : '所选日期不可租' }}
        </el-button>
        <div class="small muted" style="margin-top: 10px; line-height: 1.8">
          下单后 30 分钟内支付以保留档期；取车前 48 小时内取消需联系门店。
        </div>
        <div v-if="licenseTip" class="tip-bar" style="margin-top: 12px">{{ licenseTip }}</div>
      </aside>
    </div>

    <el-dialog v-model="successVisible" title="下单成功" width="420px">
      <div style="text-align: center; padding: 8px 0 4px">
        <el-icon :size="38" color="#3E8A6B"><CircleCheck /></el-icon>
        <h3 style="margin: 10px 0 6px">订单已创建</h3>
        <div class="small muted">订单号 {{ created.orderNo }} · 租金 ¥{{ money(created.amount) }}</div>
      </div>
      <template #footer>
        <el-button @click="$router.push('/renter/rvs')">继续选车</el-button>
        <el-button type="primary" @click="$router.push('/renter/orders')">去支付</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { CircleCheck } from '@element-plus/icons-vue'
import { api } from '../../api'
import { money } from '../../utils/format'

const route = useRoute()
const rv = ref({})
const images = ref([])
const activeImage = ref('')
const range = ref(null)
const submitting = ref(false)
const successVisible = ref(false)
const created = ref({})
const licenseTip = ref('')

const days = computed(() => {
  if (!range.value) return 0
  const a = new Date(range.value[0])
  const b = new Date(range.value[1])
  return Math.max(1, Math.round((b - a) / 86400000))
})
const totalAmount = computed(() => days.value * Number(rv.value.dailyPrice || 0))

async function load() {
  const params = {}
  if (range.value) {
    params.startDate = range.value[0]
    params.endDate = range.value[1]
  }
  rv.value = await api.rv.detail(route.params.id, params)
  images.value = rv.value.images && rv.value.images.length ? rv.value.images : [rv.value.coverImage]
  activeImage.value = images.value[0]
}

async function refresh() {
  await load()
}

async function submit() {
  if (!range.value) {
    ElMessage.warning('请选择取还车日期')
    return
  }
  submitting.value = true
  try {
    const lic = await api.license.my()
    if (!lic || lic.auditStatus !== 1) {
      licenseTip.value = lic ? '驾照' + (lic.auditStatus === 0 ? '待门店核验' : '未通过，请更新后重新提交') + '，暂不可取车' : '请先在首页提交驾照，门店核验通过后即可取车'
      ElMessage.warning(licenseTip.value)
      return
    }
    const res = await api.order.create({
      rvId: rv.value.id,
      startDate: range.value[0],
      endDate: range.value[1]
    })
    created.value = res
    successVisible.value = true
    await load()
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  if (route.query.startDate && route.query.endDate) {
    range.value = [route.query.startDate, route.query.endDate]
  }
  load()
})
</script>
