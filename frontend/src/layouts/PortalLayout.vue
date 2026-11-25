<template>
  <div class="portal">
    <header class="portal-nav">
      <div class="brand-mark">
        <div class="brand-logo">云</div>
        <div>
          <div class="brand-name">云途房车</div>
          <div class="brand-sub" style="color: rgba(255, 255, 255, 0.55)">带上家，去营地</div>
        </div>
      </div>

      <nav class="portal-links">
        <router-link to="/renter/home">首页</router-link>
        <router-link to="/renter/rvs">找房车</router-link>
        <router-link to="/renter/orders">我的订单</router-link>
        <router-link to="/renter/piles">营地桩位</router-link>
        <router-link to="/renter/notices">公告</router-link>
      </nav>

      <el-dropdown trigger="click" @command="onCommand">
        <div class="portal-user">
          <img :src="avatar" alt="头像" />
          <span>{{ state.user?.realName || state.user?.username }}</span>
          <el-icon><ArrowDown /></el-icon>
        </div>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="profile">个人中心</el-dropdown-item>
            <el-dropdown-item command="license">我的驾照</el-dropdown-item>
            <el-dropdown-item command="password">修改密码</el-dropdown-item>
            <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </header>

    <main class="portal-body">
      <slot></slot>
    </main>

    <el-dialog v-model="pwdVisible" title="修改密码" width="420px">
      <el-form :model="pwd" label-width="86px">
        <el-form-item label="原密码">
          <el-input v-model="pwd.oldPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="pwd.newPassword" type="password" show-password placeholder="至少 6 位" />
        </el-form-item>
        <el-form-item label="确认密码">
          <el-input v-model="pwd.confirm" type="password" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdVisible = false">取消</el-button>
        <el-button type="primary" @click="changePassword">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowDown } from '@element-plus/icons-vue'
import { api } from '../api'
import { clearSession, state } from '../store/user'

const router = useRouter()
const pwdVisible = ref(false)
const pwd = ref({ oldPassword: '', newPassword: '', confirm: '' })
const avatar = computed(() => state.user?.avatar || '/uploads/seed/avatar/02.jpg')

async function changePassword() {
  if (!pwd.value.newPassword || pwd.value.newPassword.length < 6) {
    ElMessage.warning('新密码至少 6 位')
    return
  }
  if (pwd.value.newPassword !== pwd.value.confirm) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  await api.auth.password({ oldPassword: pwd.value.oldPassword, newPassword: pwd.value.newPassword })
  ElMessage.success('密码已更新，请重新登录')
  pwdVisible.value = false
  clearSession()
  router.push('/login')
}

async function onCommand(cmd) {
  if (cmd === 'profile') router.push('/profile')
  else if (cmd === 'license') router.push('/renter/home?license=1')
  else if (cmd === 'password') {
    pwd.value = { oldPassword: '', newPassword: '', confirm: '' }
    pwdVisible.value = true
  } else if (cmd === 'logout') {
    await ElMessageBox.confirm('确定退出登录？', '提示', { type: 'warning' }).catch(() => null)
    await api.auth.logout().catch(() => null)
    clearSession()
    router.push('/login')
  }
}

onMounted(async () => {
  try {
    const p = await api.auth.profile()
    state.user = { ...(state.user || {}), ...p }
    localStorage.setItem('yuntu_user', JSON.stringify(state.user))
  } catch (e) {
    /* 拦截器统一处理 */
  }
})
</script>
