let cached = null

/** 自定义导航栏需要的尺寸（px）。微信端避开右上角胶囊按钮 */
export function navMetrics() {
  if (cached) return cached
  let statusBar = 0
  let barHeight = 44
  let capsule = 0
  // #ifdef MP-WEIXIN
  const info = uni.getWindowInfo ? uni.getWindowInfo() : uni.getSystemInfoSync()
  const rect = uni.getMenuButtonBoundingClientRect()
  statusBar = info.statusBarHeight || 20
  if (rect && rect.height) {
    barHeight = (rect.top - statusBar) * 2 + rect.height
    capsule = info.windowWidth - rect.left
  }
  // #endif
  cached = { statusBar, barHeight, capsule, total: statusBar + barHeight }
  return cached
}
