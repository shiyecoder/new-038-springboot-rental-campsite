/**
 * 全系统统一的时间与金额格式化（需求 9：写一个全局时间格式化函数，全系统统一调用）。
 * 后端时间统一 yyyy-MM-dd HH:mm:ss，日期字段为 yyyy-MM-dd，这里做兼容解析后统一输出。
 */

const pad = (n) => (n < 10 ? '0' + n : '' + n)

function toDate(v) {
  if (v === null || v === undefined || v === '') return null
  if (v instanceof Date) return v
  if (typeof v === 'number') return new Date(v)
  const s = String(v).trim()
  // Safari 不认 "2026-11-01 09:20:00"，统一替换成 ISO 风格的 T
  const d = new Date(s.replace(' ', 'T'))
  return isNaN(d.getTime()) ? null : d
}

/** 2026-11-01 09:20 */
export function fmtTime(v) {
  const d = toDate(v)
  if (!d) return '—'
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

/** 2026-11-01 */
export function fmtDate(v) {
  const d = toDate(v)
  if (!d) return '—'
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

/** 11-01 */
export function fmtDay(v) {
  const d = toDate(v)
  if (!d) return '—'
  return `${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

/** 2 小时前 / 3 天前，列表里用于「最近动态」 */
export function fromNow(v) {
  const d = toDate(v)
  if (!d) return '—'
  const diff = (Date.now() - d.getTime()) / 1000
  if (diff < 60) return '刚刚'
  if (diff < 3600) return Math.floor(diff / 60) + ' 分钟前'
  if (diff < 86400) return Math.floor(diff / 3600) + ' 小时前'
  if (diff < 86400 * 30) return Math.floor(diff / 86400) + ' 天前'
  return fmtDate(v)
}

/** 金额：1234.5 → 1,234.50 */
export function money(v) {
  const n = Number(v)
  if (v === null || v === undefined || v === '' || isNaN(n)) return '0.00'
  return n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

/** 元 + 金额 */
export function yuan(v) {
  return '¥ ' + money(v)
}

export const ORDER_STATUS = ['待支付', '待取车', '租用中', '已还车', '已结算', '已取消']
export const ORDER_TAG = ['warning', 'primary', 'danger', 'info', 'success', 'info']
export const RV_STATUS = ['', '可租', '租出', '维修']
export const RV_TAG = ['', 'success', 'danger', 'warning']
export const AUDIT_STATUS = ['待审核', '已通过', '已驳回']
export const AUDIT_TAG = ['warning', 'success', 'danger']
export const PILE_STATUS = ['空闲', '使用中', '故障']
export const PILE_TAG = ['success', 'warning', 'danger']
export const PILE_TYPE = ['', '电桩', '水桩', '水电一体']
export const VIOLATION_STATUS = ['待处理', '已扣款', '申诉中']
export const VIOLATION_TAG = ['warning', 'success', 'info']
export const NOTICE_STATUS = ['草稿', '已发布', '已下线']
export const NOTICE_TAG = ['info', 'success', 'danger']

/** 天数差（用于押金释放倒计时） */
export function daysBetween(from, to) {
  const a = toDate(from)
  const b = toDate(to)
  if (!a || !b) return 0
  return Math.round((b.getTime() - a.getTime()) / 86400000)
}
