<template>
  <div>
    <div class="page-head">
      <div>
        <h2>营地资料</h2>
        <p>营地信息会展示给租客（营地桩位页），开放时间与联系方式请保持准确。</p>
      </div>
    </div>

    <div class="detail-wrap">
      <div class="card">
        <div class="card-head"><div class="card-title">基础信息</div></div>
        <el-form :model="form" label-width="96px" style="max-width: 560px">
          <el-form-item label="营地名称" required>
            <el-input v-model="form.name" />
          </el-form-item>
          <el-form-item label="地址" required>
            <el-input v-model="form.address" />
          </el-form-item>
          <el-form-item label="联系人">
            <el-input v-model="form.contact" style="width: 220px" />
          </el-form-item>
          <el-form-item label="联系电话">
            <el-input v-model="form.phone" style="width: 240px" />
          </el-form-item>
          <el-form-item label="开放时间">
            <el-input v-model="form.openTime" placeholder="如 全年 08:00 - 22:00" />
          </el-form-item>
          <el-form-item label="营地介绍">
            <el-input v-model="form.intro" type="textarea" :rows="5" maxlength="500" show-word-limit />
          </el-form-item>
          <el-form-item label="封面图">
            <div style="display: flex; gap: 14px; align-items: center">
              <img :src="form.cover || '/uploads/seed/camp/01.jpg'" style="width: 132px; height: 92px; object-fit: cover; border-radius: 8px" />
              <el-upload :show-file-list="false" :http-request="uploadCover" accept="image/*">
                <el-button :icon="Upload" :loading="uploading">更换封面</el-button>
              </el-upload>
            </div>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="saving" @click="save">保存资料</el-button>
          </el-form-item>
        </el-form>
      </div>

      <div>
        <div class="card">
          <div class="card-head"><div class="card-title">营地概况</div></div>
          <img :src="form.cover || '/uploads/seed/camp/01.jpg'" style="width: 100%; aspect-ratio: 4/3; object-fit: cover; border-radius: 10px" />
          <div class="info-list" style="grid-template-columns: 1fr; margin-top: 14px">
            <div><div class="k">桩位总数</div><div class="v">{{ info.pileTotal || 0 }} 个</div></div>
            <div><div class="k">营业状态</div><div class="v">{{ info.status === 1 ? '营业中' : '停业' }}</div></div>
            <div><div class="k">入驻时间</div><div class="v">{{ fmtTime(info.createTime) }}</div></div>
          </div>
        </div>
        <div class="card">
          <div class="card-head"><div class="card-title">计费说明</div></div>
          <div class="small muted" style="line-height: 1.9">
            电桩按 3.2kW 功率估算电量，水桩按 0.6 吨/小时估算；单价以桩位设置为准。
            结束充电时自动结算并计入关联订单的营地水电费，租客在订单详情可见明细。
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Upload } from '@element-plus/icons-vue'
import { api } from '../../api'
import { fmtTime } from '../../utils/format'

const info = ref({})
const form = ref({})
const saving = ref(false)
const uploading = ref(false)

async function load() {
  info.value = await api.camp.info()
  form.value = { ...info.value }
}

async function uploadCover({ file }) {
  uploading.value = true
  try {
    const res = await api.upload(file, 'camp')
    form.value.cover = res.url
    ElMessage.success('封面已上传，保存后生效')
  } finally {
    uploading.value = false
  }
}

async function save() {
  if (!form.value.name || !form.value.address) {
    ElMessage.warning('营地名称与地址必填')
    return
  }
  saving.value = true
  try {
    await api.camp.updateInfo(form.value)
    ElMessage.success('资料已保存')
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>
