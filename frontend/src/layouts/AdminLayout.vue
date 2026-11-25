<template>
  <div class="admin-shell">
    <aside class="admin-side" :class="themeClass">
      <div class="brand">
        <div class="brand-mark">
          <div class="brand-logo">云</div>
          <div>
            <div class="brand-name">云途房车</div>
            <div class="brand-sub">RV &amp; CAMP SYSTEM</div>
          </div>
        </div>
      </div>

      <div class="side-role">
        <span class="dot"></span>
        {{ roleLabel }}工作台 · {{ storeOrCamp }}
      </div>

      <nav class="side-menu">
        <template v-for="node in menus" :key="node.id">
          <template v-if="node.children && node.children.length">
            <div class="menu-group">{{ node.name }}</div>
            <div
              v-for="c in visibleChildren(node)"
              :key="c.id"
              class="menu-item"
              :class="{ active: isActive(c.path) }"
              @click="go(c.path)"
            >
              <el-icon><component :is="iconOf(c.icon)" /></el-icon>
              <span>{{ c.name }}</span>
            </div>
          </template>
          <div v-else class="menu-item" :class="{ active: isActive(node.path) }" @click="go(node.path)">
            <el-icon><component :is="iconOf(node.icon)" /></el-icon>
            <span>{{ node.name }}</span>
          </div>
        </template>
      </nav>
    </aside>

    <div class="admin-main">
      <header class="admin-top">
        <div class="top-left">
          <div>
            <div class="top-title">{{ pageTitle }}</div>
            <div class="top-crumb">{{ roleLabel }} / {{ pageTitle }}</div>
          </div>
        </div>
        <div class="top-right">
          <el-tag v-if="state.user && state.user.roleCode !== 'RENTER'" effect="plain" round size="small">
            {{ today }}
          </el-tag>
          <el-dropdown trigger="click" @command="onCommand">
            <div class="avatar-btn">
              <img :src="avatar" alt="头像" />
              <div>
                <div class="avatar-name">{{ state.user?.realName || state.user?.username }}</div>
                <div class="avatar-role">{{ roleLabel }}</div>
              </div>
              <el-icon><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item command="password">修改密码</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="admin-body">
        <slot></slot>
      </main>
    </div>

    <el-dialog v-model="pwdVisible" title="修改密码" width="420px">
      <el-form :model="pwd" label-width="86px">
        <el-form-item label="原密码">
          <el-input v-model="pwd.oldPassword" type="password" show-password placeholder="请输入原密码" />
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="pwd.newPassword" type="password" show-password placeholder="至少 6 位" />
        </el-form-item>
        <el-form-item label="确认密码">
          <el-input v-model="pwd.confirm" type="password" show-password placeholder="再次输入新密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="changePassword">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowDown, Bell, Camera, Document, Files, Lightning, Menu as MenuIcon, Odometer,
  OfficeBuilding, Postcard, Setting, Stamp, Tickets, User, UserFilled, Van, Wallet, Warning
} from '@element-plus/icons-vue'
import { api } from '../api'
import { clearSession, ROLE_LABEL, state } from '../store/user'

const route = useRoute()
const router = useRouter()

const ICONS = {
  dashboard: Odometer,
  rv: Van,
  audit: Stamp,
  insurance: Files,
  order: Tickets,
  deposit: Wallet,
  violation: Warning,
  notice: Bell,
  settings: Setting,
  user: User,
  role: UserFilled,
  menu: MenuIcon,
  log: Document,
  license: Postcard,
  inspect: Camera,
  pile: Lightning,
  wallet: Wallet,
  camp: OfficeBuilding
}

const menus = ref([])
const pwdVisible = ref(false)
const saving = ref(false)
const pwd = ref({ oldPassword: '', newPassword: '', confirm: '' })

const role = computed(() => state.user?.roleCode || 'PLATFORM')
const roleLabel = computed(() => ROLE_LABEL[role.value] || '平台')
const themeClass = computed(() => (role.value === 'STORE' ? 'store' : role.value === 'CAMP' ? 'camp' : ''))
const pageTitle = computed(() => route.meta.title || '工作台')
const avatar = computed(() => state.user?.avatar || '/uploads/seed/avatar/01.jpg')
const today = computed(() => {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
})
const storeOrCamp = computed(() => {
  if (role.value === 'CAMP') return state.user?.campName || '营地'
  if (role.value === 'STORE') return '本店经营'
  return '全平台'
})

const iconOf = (name) => ICONS[name] || Odometer
const isActive = (path) => path && (route.path === path || route.path.startsWith(path + '/'))

/**
 * 需求 12：菜单管理与「分配菜单」里不再暴露「菜单管理」入口。
 * 侧栏这里把 path=/platform/menus 的节点过滤掉，路由仍可通过「菜单管理」里的授权树访问。
 */
const HIDDEN_PATHS = []
function visibleChildren(node) {
  return (node.children || []).filter((c) => c.visible !== 0 && !HIDDEN_PATHS.includes(c.path))
}

function go(path) {
  if (path) router.push(path)
}

async function changePassword() {
  if (!pwd.value.newPassword || pwd.value.newPassword.length < 6) {
    ElMessage.warning('新密码至少 6 位')
    return
  }
  if (pwd.value.newPassword !== pwd.value.confirm) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  saving.value = true
  try {
    await api.auth.password({ oldPassword: pwd.value.oldPassword, newPassword: pwd.value.newPassword })
    ElMessage.success('密码已更新，请重新登录')
    pwdVisible.value = false
    clearSession()
    router.push('/login')
  } finally {
    saving.value = false
  }
}

async function onCommand(cmd) {
  if (cmd === 'profile') {
    router.push('/profile')
  } else if (cmd === 'password') {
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
    menus.value = await api.auth.menus()
  } catch (e) {
    menus.value = []
  }
  // 头像与资料以服务端为准，避免换设备后本地缓存过期
  try {
    const p = await api.auth.profile()
    state.user = { ...(state.user || {}), ...p }
    localStorage.setItem('yuntu_user', JSON.stringify(state.user))
  } catch (e) {
    /* 令牌失效由拦截器统一处理 */
  }
})
</script>
