import { ref } from 'vue'
import { fetchPasswordPolicy } from '@/api/auth'

export function usePasswordPolicy() {
  const policy = ref({ passwordHint: '', passwordMinLength: 6, rule: null })
  async function loadPolicy() {
    try {
      policy.value = await fetchPasswordPolicy()
    } catch (e) {
      // 取不到策略时按默认最小长度校验
    }
  }
  return { policy, loadPolicy }
}
