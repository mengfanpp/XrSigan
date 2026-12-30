import { isHandledError } from './http-client'

export function toast(title, icon = 'none') {
  uni.showToast({ title, icon, duration: 2200 })
}

export function toastError(err, fallback = '操作失败，请稍后再试') {
  if (isHandledError(err)) return
  toast((err && err.message) || fallback)
}

export function confirm({ title = '提示', content, confirmText = '确定', cancelText = '取消', danger = false }) {
  return new Promise((resolve) => {
    uni.showModal({
      title,
      content,
      confirmText,
      cancelText,
      confirmColor: danger ? '#e5484d' : '#2563eb',
      success: (res) => resolve(!!res.confirm),
      fail: () => resolve(false),
    })
  })
}
