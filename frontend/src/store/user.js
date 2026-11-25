import { reactive } from 'vue'

/**
 * 极简登录态仓库：令牌与用户资料存 localStorage，刷新不丢；角色决定首页与菜单。
 */
const TOKEN_KEY = 'yuntu_token'
const USER_KEY = 'yuntu_user'

function readUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  } catch (e) {
    return null
  }
}

export const state = reactive({
  token: localStorage.getItem(TOKEN_KEY) || '',
  user: readUser()
})

export function setSession(token, user) {
  state.token = token
  state.user = user
  localStorage.setItem(TOKEN_KEY, token)
  localStorage.setItem(USER_KEY, JSON.stringify(user))
}

export function patchUser(patch) {
  state.user = { ...(state.user || {}), ...patch }
  localStorage.setItem(USER_KEY, JSON.stringify(state.user))
}

export function clearSession() {
  state.token = ''
  state.user = null
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

/** 各角色登录后的默认落地页 */
export function homeOf(roleCode) {
  switch (roleCode) {
    case 'PLATFORM':
      return '/platform/dashboard'
    case 'STORE':
      return '/store/dashboard'
    case 'CAMP':
      return '/camp/dashboard'
    default:
      return '/renter/home'
  }
}

export const ROLE_LABEL = {
  PLATFORM: '平台运营',
  STORE: '门店',
  CAMP: '营地',
  RENTER: '租客'
}
