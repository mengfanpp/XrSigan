import { useAppStore } from '@/store/app'
import { toast } from '@/utils/feedback'
import { ErrorCode } from '@/utils/http-client'
import { ROUTES } from '@/utils/nav'

/** CMS 内容页在 onLoad 中调用。模块关闭时回到首页，避免直接打开后看到登录错误 */
export async function requireCms() {
  const app = useAppStore()
  try {
    await app.loadBranding()
  } catch (e) {
    if (e && e.code === ErrorCode.LICENSE) {
      toast(e.message)
      uni.switchTab({ url: ROUTES.home })
      return false
    }
    // 品牌信息失败时沿用缓存，避免把已开启的 CMS 误判为关闭
  }
  if (app.cmsEnabled) return true
  toast('内容暂未开放')
  uni.switchTab({ url: ROUTES.home })
  return false
}
