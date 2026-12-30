import { get } from '@/utils/request'

const PUBLIC = { auth: false }

export function fetchTermsList() {
  return get('/api/v1/terms-rules', PUBLIC)
}

export function fetchTerms(id) {
  return get(`/api/v1/terms-rules/${encodeURIComponent(id)}`, PUBLIC)
}

export function fetchTermsBySlug(slug) {
  return get(`/api/v1/terms-rules/slug/${encodeURIComponent(slug)}`, PUBLIC)
}
