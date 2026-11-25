<template>
  <div>
    <div class="page-head">
      <div>
        <h2>个人中心</h2>
        <p>修改资料、更换头像与登录密码；头像保存后右上角实时同步。</p>
      </div>
    </div>

    <div class="detail-wrap">
      <div class="card">
        <div class="card-head"><div class="card-title">基本资料</div></div>
        <el-form :model="form" label-width="90px" style="max-width: 520px">
          <el-form-item label="账号">
            <el-input :model-value="profile.username" disabled />
          </el-form-item>
          <el-form-item label="角色">
            <el-input :model-value="roleName" disabled />
          </el-form-item>
          <el-form-item label="姓名">
            <el-input v-model="form.realName" placeholder="真实姓名" />
          </el-form-item>
          <el-form-item label="手机号">
            <el-input v-model="form.phone" placeholder="用于取车与通知" />
          </el-form-item>
          <el-form-item label="头像">
            <div style="display: flex; align-items: center; gap: 16px">
              <img :src="form.avatar || fallback" style="width: 64px; height: 64px; border-radius: 50%; object-fit: cover" />
              <el-upload :show-file-list="false" :http-request="uploadAvatar" accept="image/*">
                <el-button :loading="uploading" :icon="Upload">上传新头像</el-button>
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
          <div class="card-head"><div class="card-title">账号信息</div></div>
          <div class="info-list" style="grid-template-columns: 1fr">
            <div><div class="k">最后登录</div><div class="v">{{ fmtTime(profile.lastLoginAt) }}</div></div>
            <div><div class="k">创建时间</div><div class="v">{{ fmtTime(profile.createTime) }}</div></div>
            <div v-if="profile.campName"><div class="k">所属营地</div><div class="v">{{ profile.campName }}</div></div>
            <div><div class="k">权限点</div><div class="v small">{{ (profile.permissions || []).join(' · ') || '—' }}</div></div>
          </div>
        </div>

        <div class="card">
          <div class="card-head"><div class="card-title">修改密码</div></div>
          <el-form :model="pwd" label-width="80px">
            <el-form-item label="原密码">
              <el-input v-model="pwd.oldPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="新密码">
              <el-input v-model="pwd.newPassword" type="password" show-password placeholder="至少 6 位" />
            </el-form-item>
            <el-form-item label="确认">
              <el-input v-model="pwd.confirm" type="password" show-password />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" plain :loading="changing" @click="changePwd">更新密码</el-button>
            </el-form-item>
          </el-form>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Upload } from '@element-plus/icons-vue'
import { api } from '../api'
import { patchUser, ROLE_LABEL, state } from '../store/user'
import { fmtTime } from '../utils/format'

const profile = ref({})
const form = ref({ realName: '', phone: '', avatar: '' })
const pwd = ref({ oldPassword: '', newPassword: '', confirm: '' })
const saving = ref(false)
const uploading = ref(false)
const changing = ref(false)
const fallback = '/uploads/seed/avatar/01.jpg'

const roleName = computed(() => ROLE_LABEL[profile.value.roleCode] || profile.value.roleCode || '')

async function load() {
  profile.value = await api.auth.profile()
  form.value = {
    realName: profile.value.realName,
    phone: profile.value.phone,
    avatar: profile.value.avatar
  }
}

async function uploadAvatar({ file }) {
  uploading.value = true
  try {
    const res = await api.upload(file, 'avatar')
    form.value.avatar = res.url
    ElMessage.success('头像已上传，保存后生效')
  } finally {
    uploading.value = false
  }
}

async function save() {
  saving.value = true
  try {
    await api.auth.updateProfile({ ...form.value })
    patchUser({ ...form.value })
    ElMessage.success('资料已更新')
    load()
  } finally {
    saving.value = false
  }
}

async function changePwd() {
  if (!pwd.value.newPassword || pwd.value.newPassword.length < 6) {
    ElMessage.warning('新密码至少 6 位')
    return
  }
  if (pwd.value.newPassword !== pwd.value.confirm) {
    ElMessage.warning('两次输入不一致')
    return
  }
  changing.value = true
  try {
    await api.auth.password({ oldPassword: pwd.value.oldPassword, newPassword: pwd.value.newPassword })
    ElMessage.success('密码已更新')
    pwd.value = { oldPassword: '', newPassword: '', confirm: '' }
  } finally {
    changing.value = false
  }
}

onMounted(load)
</script>
