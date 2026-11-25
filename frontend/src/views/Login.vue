<template>
  <div class="login-wrap">
    <section class="login-art">
      <img :src="bg" alt="营地夜色" />
      <div class="login-slogan">
        <div class="login-badge">房车租赁 · 营地水电桩 · 一体化运营</div>
        <h1>车有档期，桩有空位<br />旅途才算真正开始</h1>
        <p>
          从门店建档、驾照核验到取还车验车定责，从营地桩位实时状态到按电量计费，
          一条链路管到底。违章押金 30 天自动释放，账目可追溯。
        </p>
      </div>
    </section>

    <section class="login-panel">
      <h2>登录云途房车</h2>
      <div class="sub">平台 / 门店 / 营地 / 租客，四类账号同一入口</div>

      <div class="login-tabs">
        <div :class="{ on: tab === 'login' }" @click="tab = 'login'">账号登录</div>
        <div :class="{ on: tab === 'register' }" @click="tab = 'register'">租客注册</div>
      </div>

      <el-form v-if="tab === 'login'" :model="form" label-position="top" @submit.prevent>
        <el-form-item label="账号">
          <el-input v-model="form.username" size="large" placeholder="请输入账号" :prefix-icon="User" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input
            v-model="form.password"
            size="large"
            type="password"
            show-password
            placeholder="请输入密码"
            :prefix-icon="Lock"
            @keyup.enter="submit"
          />
        </el-form-item>
        <el-button type="primary" size="large" style="width: 100%; margin-top: 6px" :loading="loading" @click="submit">
          登录
        </el-button>
      </el-form>

      <el-form v-else :model="reg" label-position="top" @submit.prevent>
        <el-form-item label="账号">
          <el-input v-model="reg.username" size="large" placeholder="3 位以上，登录用" />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="reg.realName" size="large" placeholder="真实姓名" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="reg.phone" size="large" placeholder="用于取车联系" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="reg.password" size="large" type="password" show-password placeholder="至少 6 位" />
        </el-form-item>
        <el-button type="primary" size="large" style="width: 100%; margin-top: 6px" :loading="loading" @click="register">
          注册并登录
        </el-button>
      </el-form>

      <div class="demo-accounts">
        <button v-for="d in demos" :key="d.username" @click="fill(d)">
          <b>{{ d.label }}</b><br />{{ d.username }} / {{ d.password }}
        </button>
      </div>

      <div class="login-foot">© 2026 云途房车 · 房车租赁与营地水电桩管理系统 v1.0</div>
    </section>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import bg from '../assets/login-bg.jpg'
import { api } from '../api'
import { homeOf, setSession } from '../store/user'

const router = useRouter()
const tab = ref('login')
const loading = ref(false)
const form = ref({ username: '', password: '' })
const reg = ref({ username: '', realName: '', phone: '', password: '' })

const demos = [
  { label: '平台运营', username: 'admin', password: 'admin123' },
  { label: '门店店长', username: 'store01', password: '123456' },
  { label: '营地管理', username: 'camp01', password: '123456' },
  { label: '租客', username: 'renter01', password: '123456' }
]

function fill(d) {
  tab.value = 'login'
  form.value = { username: d.username, password: d.password }
}

async function submit() {
  if (!form.value.username || !form.value.password) {
    ElMessage.warning('请输入账号与密码')
    return
  }
  loading.value = true
  try {
    const data = await api.auth.login(form.value)
    setSession(data.token, data.userInfo)
    ElMessage.success('欢迎回来，' + (data.userInfo.realName || data.userInfo.username))
    router.push(homeOf(data.userInfo.roleCode))
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    loading.value = false
  }
}

async function register() {
  if (!reg.value.username || !reg.value.password) {
    ElMessage.warning('请填写账号与密码')
    return
  }
  loading.value = true
  try {
    const data = await api.auth.register(reg.value)
    setSession(data.token, data.userInfo)
    ElMessage.success('注册成功')
    router.push('/renter/home')
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    loading.value = false
  }
}
</script>
