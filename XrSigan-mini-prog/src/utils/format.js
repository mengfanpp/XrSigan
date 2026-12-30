/** 后端返回 ISO 格式的本地时间，直接截取，避开各端 Date 解析差异 */
export function formatDate(value) {
  if (!value) return ''
  if (Array.isArray(value)) {
    const [y, m, d] = value
    return `${y}-${String(m).padStart(2, '0')}-${String(d).padStart(2, '0')}`
  }
  return String(value).slice(0, 10)
}

export function greeting(hour = new Date().getHours()) {
  if (hour < 5) return '夜深了'
  if (hour < 9) return '早上好'
  if (hour < 12) return '上午好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
}

export function todayText(date = new Date()) {
  const week = '日一二三四五六'[date.getDay()]
  return `${date.getMonth() + 1}月${date.getDate()}日 星期${week}`
}

export function orgText(user) {
  if (!user) return ''
  if (user.organizationDisplayName) return user.organizationDisplayName
  return [user.orgName2, user.orgName1, user.orgName].filter(Boolean).join(' / ')
}

export function isEmail(value) {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value || '')
}

export function versionText(version) {
  if (!version) return ''
  return /^\d/.test(version) ? `v${version}` : version
}
