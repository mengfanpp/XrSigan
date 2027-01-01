/** 解析官网路径，不依赖 uni，便于单测 */

export function decodeSlug(value) {
  if (!value) return ''
  try {
    return decodeURIComponent(value)
  } catch (e) {
    return value
  }
}

export function portalPath(url) {
  if (!url) return ''
  let path = String(url).trim()
  if (/^https?:\/\//i.test(path)) return ''
  const q = path.indexOf('?')
  if (q >= 0) path = path.slice(0, q)
  const hash = path.indexOf('#')
  if (hash >= 0) path = path.slice(0, hash)
  if (!path) return ''
  if (!path.startsWith('/')) path = '/' + path
  path = path.replace(/^\/portal(?=\/|$)/, '') || '/'
  return path
}

export function resolveCmsLink(url) {
  const raw = String(url || '').trim()
  if (!raw) return { type: 'none' }
  if (/^https?:\/\//i.test(raw)) return { type: 'external', url: raw }
  const path = portalPath(raw)
  if (!path) return { type: 'unsupported' }
  if (path === '/') return { type: 'home' }
  if (path === '/articles') return { type: 'articles' }
  const article = /^\/articles\/([^/]+)$/.exec(path)
  if (article) return { type: 'article', slug: decodeSlug(article[1]) }
  if (path === '/faq') return { type: 'faq' }
  if (path === '/about' || path === '/contact') return { type: 'page', slug: path.slice(1) }
  const page = /^\/page\/([^/]+)$/.exec(path)
  if (page) return { type: 'page', slug: decodeSlug(page[1]) }
  if (path === '/links' || path === '/sitemap') return { type: 'portal', path }
  return { type: 'unsupported' }
}
