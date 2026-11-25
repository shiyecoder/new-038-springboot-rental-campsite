<template>
  <div>
    <section class="hero">
      <img :src="heroImg" alt="营地日落" />
      <div class="hero-content">
        <div class="login-badge">房车 + 营地 · 一站式出行</div>
        <h1>选一台房车，<br />把家开到湖边</h1>
        <p>车辆档期实时可查，取还车验车留证，营地水电桩扫码即用。驾照审核通过后即可下单。</p>
        <el-button class="hero-cta" size="large" @click="$router.push('/renter/rvs')">开始选车</el-button>
        <el-button class="hero-ghost" size="large" style="margin-left: 10px" @click="$router.push('/renter/piles')">
          查看营地桩位
        </el-button>
      </div>
    </section>

    <div class="stat-row" style="margin-top: 18px">
      <div class="stat-card">
        <div class="label">进行中的行程</div>
        <div class="value">{{ d.running || 0 }}<span class="unit">单</span></div>
        <div class="hint">可在订单详情查看营地消费</div>
      </div>
      <div class="stat-card gold">
        <div class="label">待取车</div>
        <div class="value">{{ d.waitingPickup || 0 }}<span class="unit">单</span></div>
        <div class="hint">到店验车后开始行程</div>
      </div>
      <div class="stat-card">
        <div class="label">待支付</div>
        <div class="value">{{ d.waitingPay || 0 }}<span class="unit">单</span></div>
        <div class="hint">30 分钟内支付保留档期</div>
      </div>
      <div class="stat-card">
        <div class="label">空闲桩位</div>
        <div class="value">{{ d.idlePiles || 0 }}<span class="unit">个</span></div>
        <div class="hint">{{ d.camps || 0 }} 个营地在营</div>
      </div>
      <div class="stat-card">
        <div class="label">驾照状态</div>
        <div class="value" style="font-size: 18px">{{ licenseText }}</div>
        <div class="hint">
          <el-link type="primary" :underline="false" @click="licenseVisible = true">
            {{ licenseOk ? '查看驾照信息' : '去提交 / 更新驾照' }}
          </el-link>
        </div>
      </div>
    </div>

    <div class="section-title">
      <h3>为你推荐</h3>
      <el-link type="primary" :underline="false" @click="$router.push('/renter/rvs')">查看全部 →</el-link>
    </div>
    <div class="rv-grid">
      <div v-for="r in d.rvs || []" :key="r.id" class="rv-card" @click="$router.push('/renter/rv/' + r.id)">
        <div class="rv-cover"><img :src="r.coverImage" :alt="r.model" /></div>
        <div class="rv-body">
          <div class="rv-name">{{ r.model }}</div>
          <div class="rv-meta">
            <span>{{ r.category }}</span>
            <span>{{ r.seats }} 座</span>
            <span>{{ r.beds }} 床</span>
          </div>
          <div class="rv-foot">
            <div><span class="price" style="font-size: 18px">¥{{ money(r.dailyPrice) }}</span><span class="small muted"> /天</span></div>
            <span class="small muted">押金 ¥{{ money(r.deposit) }}</span>
          </div>
        </div>
      </div>
    </div>

    <div class="section-title">
      <h3>营地公告</h3>
      <el-link type="primary" :underline="false" @click="$router.push('/renter/notices')">全部公告 →</el-link>
    </div>
    <div class="card">
      <div v-if="!(d.notices || []).length" class="empty-tip">暂无公告</div>
      <div v-for="n in d.notices || []" :key="n.id" style="display: flex; justify-content: space-between; padding: 9px 0; border-bottom: 1px dashed var(--border)">
        <span>{{ n.title }}</span>
        <span class="small muted">{{ fmtDay(n.publishAt) }}</span>
      </div>
    </div>

    <!-- 驾照提交 -->
    <el-dialog v-model="licenseVisible" title="我的驾照" width="560px">
      <div class="tip-bar">驾照经门店核验通过后才能取车；有效期已过的驾照不予受理。</div>
      <el-form :model="lic" label-width="96px">
        <el-form-item label="驾照号" required>
          <el-input v-model="lic.licenseNo" placeholder="如 330106199406122318" />
        </el-form-item>
        <el-form-item label="准驾车型" required>
          <el-select v-model="lic.licenseClass" style="width: 200px">
            <el-option v-for="c in ['C1', 'C2', 'B1', 'B2', 'A2']" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="有效期至" required>
          <el-date-picker v-model="lic.expireDate" type="date" value-format="YYYY-MM-DD" style="width: 200px" />
        </el-form-item>
        <el-form-item label="驾照照片" required>
          <div style="display: flex; gap: 12px; align-items: center">
            <img v-if="lic.image" :src="lic.image" style="width: 120px; height: 80px; object-fit: cover; border-radius: 8px" />
            <el-upload :show-file-list="false" :http-request="uploadLicense" accept="image/*">
              <el-button :icon="Upload">上传照片</el-button>
            </el-upload>
          </div>
        </el-form-item>
      </el-form>
      <div v-if="myLicense.auditStatus !== undefined" class="card" style="box-shadow: none; border: 1px solid var(--border)">
        <div class="small">
          当前状态：
          <el-tag :type="AUDIT_TAG[myLicense.auditStatus]" size="small" effect="light">{{ AUDIT_STATUS[myLicense.auditStatus] }}</el-tag>
          <span v-if="myLicense.auditRemark" class="muted" style="margin-left: 8px">{{ myLicense.auditRemark }}</span>
        </div>
      </div>
      <template #footer>
        <el-button @click="licenseVisible = false">关闭</el-button>
        <el-button type="primary" :loading="saving" @click="submitLicense">提交核验</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Upload } from '@element-plus/icons-vue'
import { api } from '../../api'
import bg from '../../assets/login-bg.jpg'
import { AUDIT_STATUS, AUDIT_TAG, fmtDay, money } from '../../utils/format'

const route = useRoute()
const d = ref({})
const myLicense = ref({})
const licenseVisible = ref(false)
const saving = ref(false)
const lic = ref({ licenseNo: '', licenseClass: 'C1', expireDate: '', image: '' })
const heroImg = bg

const licenseText = computed(() => {
  const s = d.value.licenseStatus
  if (s === null || s === undefined) return '未提交'
  return AUDIT_STATUS[s]
})
const licenseOk = computed(() => d.value.licenseStatus === 1)

async function load() {
  d.value = await api.renter.home()
  myLicense.value = (await api.license.my()) || {}
  if (myLicense.value.id) {
    lic.value = {
      licenseNo: myLicense.value.licenseNo,
      licenseClass: myLicense.value.licenseClass,
      expireDate: myLicense.value.expireDate,
      image: myLicense.value.image
    }
  }
}

async function uploadLicense({ file }) {
  const res = await api.upload(file, 'license')
  lic.value.image = res.url
}

async function submitLicense() {
  if (!lic.value.licenseNo || !lic.value.expireDate || !lic.value.image) {
    ElMessage.warning('请完整填写驾照信息并上传照片')
    return
  }
  saving.value = true
  try {
    await api.license.submit(lic.value)
    ElMessage.success('已提交，等待门店核验')
    licenseVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  await load()
  if (route.query.license === '1') licenseVisible.value = true
})
</script>
