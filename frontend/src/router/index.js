import { createRouter, createWebHistory } from 'vue-router'
import { state, homeOf } from '../store/user'

/**
 * 路由表：layout 决定用后台框架还是租客门户；roles 控制访问角色。
 * 页面与设计稿一一对应（design/pages/*.html），保证实现与设计 1:1。
 */
const routes = [
  { path: '/', redirect: () => (state.user ? homeOf(state.user.roleCode) : '/login') },
  { path: '/login', name: 'login', component: () => import('../views/Login.vue'), meta: { public: true } },

  // ---------- 平台运营 ----------
  { path: '/platform/dashboard', component: () => import('../views/platform/Dashboard.vue'), meta: { layout: 'admin', roles: ['PLATFORM'], title: '运营总览' } },
  { path: '/platform/rv-audit', component: () => import('../views/platform/RvAudit.vue'), meta: { layout: 'admin', roles: ['PLATFORM'], title: '车辆审核' } },
  { path: '/platform/insurance', component: () => import('../views/platform/Insurance.vue'), meta: { layout: 'admin', roles: ['PLATFORM'], title: '保险管理' } },
  { path: '/platform/orders', component: () => import('../views/platform/Orders.vue'), meta: { layout: 'admin', roles: ['PLATFORM'], title: '订单监管' } },
  { path: '/platform/deposits', component: () => import('../views/platform/Deposits.vue'), meta: { layout: 'admin', roles: ['PLATFORM'], title: '押金释放' } },
  { path: '/platform/violations', component: () => import('../views/platform/Violations.vue'), meta: { layout: 'admin', roles: ['PLATFORM'], title: '违章处理' } },
  { path: '/platform/notices', component: () => import('../views/platform/Notices.vue'), meta: { layout: 'admin', roles: ['PLATFORM'], title: '公告管理' } },
  { path: '/platform/users', component: () => import('../views/platform/Users.vue'), meta: { layout: 'admin', roles: ['PLATFORM'], title: '用户管理' } },
  { path: '/platform/roles', component: () => import('../views/platform/Roles.vue'), meta: { layout: 'admin', roles: ['PLATFORM'], title: '角色权限' } },
  { path: '/platform/menus', component: () => import('../views/platform/Menus.vue'), meta: { layout: 'admin', roles: ['PLATFORM'], title: '菜单管理' } },
  { path: '/platform/logs', component: () => import('../views/platform/Logs.vue'), meta: { layout: 'admin', roles: ['PLATFORM'], title: '操作日志' } },

  // ---------- 门店 ----------
  { path: '/store/dashboard', component: () => import('../views/store/Dashboard.vue'), meta: { layout: 'admin', roles: ['STORE'], title: '门店看板' } },
  { path: '/store/rvs', component: () => import('../views/store/Rvs.vue'), meta: { layout: 'admin', roles: ['STORE'], title: '车辆管理' } },
  { path: '/store/licenses', component: () => import('../views/store/Licenses.vue'), meta: { layout: 'admin', roles: ['STORE'], title: '驾照核验' } },
  { path: '/store/orders', component: () => import('../views/store/Orders.vue'), meta: { layout: 'admin', roles: ['STORE'], title: '订单与取还车' } },
  { path: '/store/inspections', component: () => import('../views/store/Inspections.vue'), meta: { layout: 'admin', roles: ['STORE'], title: '验车记录' } },
  { path: '/store/deposits', component: () => import('../views/store/Deposits.vue'), meta: { layout: 'admin', roles: ['STORE'], title: '押金处理' } },

  // ---------- 营地 ----------
  { path: '/camp/dashboard', component: () => import('../views/camp/Dashboard.vue'), meta: { layout: 'admin', roles: ['CAMP'], title: '营地看板' } },
  { path: '/camp/piles', component: () => import('../views/camp/Piles.vue'), meta: { layout: 'admin', roles: ['CAMP'], title: '桩位管理' } },
  { path: '/camp/usages', component: () => import('../views/camp/Usages.vue'), meta: { layout: 'admin', roles: ['CAMP'], title: '计费记录' } },
  { path: '/camp/info', component: () => import('../views/camp/Info.vue'), meta: { layout: 'admin', roles: ['CAMP'], title: '营地资料' } },

  // ---------- 租客门户 ----------
  { path: '/renter/home', component: () => import('../views/renter/Home.vue'), meta: { layout: 'portal', roles: ['RENTER'], title: '首页' } },
  { path: '/renter/rvs', component: () => import('../views/renter/Rvs.vue'), meta: { layout: 'portal', roles: ['RENTER'], title: '找房车' } },
  { path: '/renter/rv/:id', component: () => import('../views/renter/RvDetail.vue'), meta: { layout: 'portal', roles: ['RENTER'], title: '车辆详情' } },
  { path: '/renter/orders', component: () => import('../views/renter/Orders.vue'), meta: { layout: 'portal', roles: ['RENTER'], title: '我的订单' } },
  { path: '/renter/orders/:orderNo', component: () => import('../views/renter/OrderDetail.vue'), meta: { layout: 'portal', roles: ['RENTER'], title: '订单详情' } },
  { path: '/renter/piles', component: () => import('../views/renter/Piles.vue'), meta: { layout: 'portal', roles: ['RENTER'], title: '营地桩位' } },
  { path: '/renter/notices', component: () => import('../views/renter/Notices.vue'), meta: { layout: 'portal', roles: ['RENTER'], title: '公告' } },

  // ---------- 通用 ----------
  { path: '/profile', component: () => import('../views/Profile.vue'), meta: { layout: 'auto', title: '个人中心' } },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  const token = localStorage.getItem('yuntu_token')
  const user = state.user || JSON.parse(localStorage.getItem('yuntu_user') || 'null')
  if (to.meta.public) {
    return true
  }
  if (!token || !user) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  const roles = to.meta.roles
  if (roles && !roles.includes(user.roleCode)) {
    return homeOf(user.roleCode)
  }
  return true
})

export default router
