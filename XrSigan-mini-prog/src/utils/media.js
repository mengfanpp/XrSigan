import { API_BASE_URL } from './config'

/** 相对路径的上传文件补上接口根地址，外链原样返回 */
export function mediaUrl(url) {
  if (!url) return ''
  const value = String(url).trim()
  if (/^https?:\/\//i.test(value) || value.startsWith('data:')) return value
  if (value.startsWith('/')) return API_BASE_URL + value
  return value
}
