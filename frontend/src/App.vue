<template>
  <component :is="layout">
    <router-view />
  </component>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import AdminLayout from './layouts/AdminLayout.vue'
import PortalLayout from './layouts/PortalLayout.vue'
import { state } from './store/user'

const route = useRoute()

/**
 * 布局选择：
 *   admin  → 后台管理（侧边栏 + 顶栏），平台 / 门店 / 营地三种角色共用，侧栏底色按角色区分
 *   portal → 租客门户（顶部渐变导航 + 内容流）
 *   auto   → 个人中心，按当前登录角色自动选
 */
const layout = computed(() => {
  const meta = route.meta.layout
  if (meta === 'admin') return AdminLayout
  if (meta === 'portal') return PortalLayout
  if (meta === 'auto') {
    return state.user && state.user.roleCode === 'RENTER' ? PortalLayout : AdminLayout
  }
  return 'div'
})
</script>
