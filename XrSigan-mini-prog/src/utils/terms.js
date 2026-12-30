import { ROUTES, go } from './nav'

const PRESETS = {
  'terms-of-use': { icon: 'file', tone: 'blue' },
  'privacy-policy': { icon: 'shield', tone: 'green' },
  'service-agreement': { icon: 'briefcase', tone: 'orange' },
}
const FALLBACK_TONES = ['purple', 'cyan', 'blue', 'green']

export function termsIcon(item, index = 0) {
  return PRESETS[item.slug] || { icon: 'file', tone: FALLBACK_TONES[index % FALLBACK_TONES.length] }
}

export function openTerms(item) {
  go(`${ROUTES.termsDetail}?id=${encodeURIComponent(item.id)}`)
}

/** 登录页展示的协议：优先使用条款和隐私政策，否则取前两条 */
export function loginAgreements(list) {
  const all = list || []
  const picked = ['terms-of-use', 'privacy-policy'].map((s) => all.find((t) => t.slug === s)).filter(Boolean)
  return picked.length ? picked : all.slice(0, 2)
}
