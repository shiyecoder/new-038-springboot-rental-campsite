import axios from 'axios'
import { ElMessage } from 'element-plus'

/**
 * 统一请求封装：自动带令牌、统一解包 { code, message, data }、401 跳登录。
 * 后端业务失败返回 4xx + message（需求文档 5.1），这里直接弹出提示，页面只需处理成功分支。
 */
const http = axios.create({ baseURL: '/api', timeout: 20000 })

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('yuntu_token')
  if (token) {
    config.headers.Authorization = 'Bearer ' + token
  }
  return config
})

http.interceptors.response.use(
  (res) => res.data,
  (err) => {
    const res = err.response
    const msg = res?.data?.message || err.message || '网络异常，请稍后重试'
    if (res?.status === 401) {
      localStorage.removeItem('yuntu_token')
      localStorage.removeItem('yuntu_user')
      if (!location.hash.includes('/login') && !location.pathname.includes('/login')) {
        location.href = '/login'
      }
      ElMessage.error('登录已过期，请重新登录')
      return Promise.reject(new Error(msg))
    }
    ElMessage.error(msg)
    return Promise.reject(new Error(msg))
  }
)

const get = (url, params) => http.get(url, { params }).then((r) => r.data)
const post = (url, data) => http.post(url, data || {}).then((r) => r.data)
const put = (url, data) => http.put(url, data || {}).then((r) => r.data)
const del = (url) => http.delete(url).then((r) => r.data)

export const api = {
  auth: {
    login: (d) => post('/auth/login', d),
    register: (d) => post('/auth/register', d),
    logout: () => post('/auth/logout'),
    profile: () => get('/auth/profile'),
    updateProfile: (d) => put('/auth/profile', d),
    password: (d) => put('/auth/password', d),
    menus: () => get('/auth/menus')
  },
  rv: {
    list: (p) => get('/rv/list', p),
    detail: (id, p) => get('/rv/' + id, p),
    categories: () => get('/rv/categories')
  },
  store: {
    rvs: (p) => get('/store/rvs', p),
    saveRv: (d) => post('/store/rvs', d),
    rvStatus: (id, d) => put('/store/rvs/' + id + '/status', d),
    submitAudit: (id) => put('/store/rvs/' + id + '/submit-audit'),
    licenses: (p) => get('/store/licenses', p),
    auditLicense: (id, d) => put('/store/licenses/' + id + '/audit', d),
    orders: (p) => get('/store/orders', p),
    order: (no) => get('/store/orders/' + no),
    inspections: (p) => get('/store/inspections', p),
    deposits: (p) => get('/store/deposits', p),
    settle: (id) => post('/store/deposits/' + id + '/settle'),
    dashboard: () => get('/store/dashboard'),
    camps: () => get('/store/camps')
  },
  platform: {
    dashboard: () => get('/platform/dashboard'),
    auditList: (p) => get('/platform/rv-audit', p),
    audit: (id, d) => put('/platform/rv-audit/' + id, d),
    insurance: (p) => get('/platform/insurance', p),
    orders: (p) => get('/platform/orders', p),
    order: (no) => get('/platform/orders/' + no),
    deposits: (p) => get('/platform/deposits', p),
    release: (id) => post('/platform/deposits/' + id + '/release'),
    violations: (p) => get('/platform/violations', p),
    handleViolation: (id, d) => put('/platform/violations/' + id + '/handle', d),
    notices: (p) => get('/platform/notices', p),
    saveNotice: (d) => post('/platform/notices', d),
    deleteNotice: (id) => del('/platform/notices/' + id),
    users: (p) => get('/platform/users', p),
    saveUser: (d) => post('/platform/users', d),
    userStatus: (id, d) => put('/platform/users/' + id + '/status', d),
    resetPwd: (id) => put('/platform/users/' + id + '/reset-password'),
    roles: () => get('/platform/roles'),
    saveRole: (d) => put('/platform/roles', d),
    roleMenus: (id) => get('/platform/roles/' + id + '/menus'),
    saveRoleMenus: (id, d) => put('/platform/roles/' + id + '/menus', d),
    menus: () => get('/platform/menus'),
    saveMenu: (d) => put('/platform/menus', d),
    logs: (p) => get('/platform/logs', p),
    storeStat: () => get('/platform/store-stat')
  },
  camp: {
    dashboard: () => get('/camp/dashboard'),
    piles: (p) => get('/camp/piles', p),
    savePile: (d) => post('/camp/piles', d),
    pileStatus: (id, d) => put('/camp/piles/' + id + '/status', d),
    usages: (p) => get('/camp/usages', p),
    info: () => get('/camp/info'),
    updateInfo: (d) => put('/camp/info', d)
  },
  order: {
    create: (d) => post('/order', d),
    my: (p) => get('/order/my', p),
    detail: (no) => get('/order/' + no),
    pay: (no) => post('/order/' + no + '/pay'),
    cancel: (no, d) => post('/order/' + no + '/cancel', d),
    pickup: (d) => post('/pickup', d),
    returnBack: (d) => post('/return', d),
    inspection: (d) => post('/inspection', d)
  },
  pile: {
    status: (p) => get('/pile/status', p),
    start: (d) => post('/pile/start', d),
    stop: (d) => post('/pile/stop', d),
    myUsages: (p) => get('/pile/my-usages', p),
    camps: () => get('/camps')
  },
  license: {
    submit: (d) => post('/license', d),
    my: () => get('/license/my')
  },
  notice: {
    list: (p) => get('/notice/list', p),
    detail: (id) => get('/notice/' + id)
  },
  renter: {
    home: () => get('/renter/home')
  },
  dict: (type) => get('/dict/' + type),
  upload: (file, bizType) => {
    const fd = new FormData()
    fd.append('file', file)
    if (bizType) fd.append('bizType', bizType)
    return http.post('/file/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } }).then((r) => r.data)
  }
}
