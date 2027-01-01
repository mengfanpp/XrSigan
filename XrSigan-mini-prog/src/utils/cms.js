import { ROUTES, go } from './nav'
import { toast } from './feedback'

export const ARTICLE_CATEGORIES = [
  { value: '', label: '全部' },
  { value: 'news', label: '新闻' },
  { value: 'notice', label: '公告' },
  { value: 'article', label: '文章' },
]

export function openArticle(item) {
  go(`${ROUTES.articleDetail}?slug=${encodeURIComponent(item.slug)}`)
}

export function openCmsPage(slug) {
  go(`${ROUTES.cmsPage}?slug=${encodeURIComponent(slug)}`)
}

/** 把官网路径映射到小程序页面。外链在小程序里无法直接打开 */
export function openCmsLink(url) {
  const path = portalPath(url)
  if (!path) {
    if (/^https?:\/\//i.test(url || '')) {
      let opened = false
      // #ifdef H5
      window.open(url, '_blank', 'noopener,noreferrer')
      opened = true
      // #endif
      if (!opened) toast('请在浏览器中打开该链接')
    }
    return
  }
  if (path === '/' || path === '') {
    go(ROUTES.home)
    return
  }
  if (path === '/articles') {
    go(ROUTES.articles)
    return
  }
  const article = /^\/articles\/([^/]+)$/.exec(path)
  if (article) {
    go(`${ROUTES.articleDetail}?slug=${encodeURIComponent(decodeURIComponent(article[1]))}`)
    return
  }
  if (path === '/faq') {
    go(ROUTES.faq)
    return
  }
  if (path === '/about' || path === '/contact') {
    openCmsPage(path.slice(1))
    return
  }
  const page = /^\/page\/([^/]+)$/.exec(path)
  if (page) {
    openCmsPage(decodeURIComponent(page[1]))
    return
  }
  toast('暂不支持打开该链接')
}

function portalPath(url) {
  if (!url) return ''
  let path = String(url).trim()
  if (/^https?:\/\//i.test(path)) return ''
  const q = path.indexOf('?')
  if (q >= 0) path = path.slice(0, q)
  path = path.replace(/^\/portal(?=\/|$)/, '') || '/'
  return path.startsWith('/') ? path : ''
}
