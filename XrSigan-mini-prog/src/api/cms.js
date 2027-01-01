import { get } from '@/utils/request'

const PUBLIC = { auth: false }

export function fetchCmsSite() {
  return get('/api/v1/cms/site', PUBLIC)
}

export function fetchCmsBanners() {
  return get('/api/v1/cms/banners', PUBLIC)
}

export function fetchLatestArticles(limit = 5) {
  return get(`/api/v1/cms/articles/latest?limit=${limit}`, PUBLIC)
}

export function fetchArticles({ category = '', page = 0, size = 10 } = {}) {
  const query = [`page=${page}`, `size=${size}`]
  if (category) query.push(`category=${encodeURIComponent(category)}`)
  return get(`/api/v1/cms/articles?${query.join('&')}`, PUBLIC)
}

export function fetchArticle(slug) {
  return get(`/api/v1/cms/articles/${encodeURIComponent(slug)}`, PUBLIC)
}

export function fetchCmsPage(slug) {
  return get(`/api/v1/cms/pages/${encodeURIComponent(slug)}`, PUBLIC)
}

export function fetchFaqs() {
  return get('/api/v1/cms/faqs', PUBLIC)
}
