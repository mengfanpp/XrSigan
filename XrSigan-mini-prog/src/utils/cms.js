import { API_BASE_URL } from './config'
import { resolveCmsLink } from './cms-link'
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
  const target = resolveCmsLink(url)
  if (target.type === 'home') {
    go(ROUTES.home)
    return
  }
  if (target.type === 'articles') {
    go(ROUTES.articles)
    return
  }
  if (target.type === 'article') {
    go(`${ROUTES.articleDetail}?slug=${encodeURIComponent(target.slug)}`)
    return
  }
  if (target.type === 'faq') {
    go(ROUTES.faq)
    return
  }
  if (target.type === 'page') {
    openCmsPage(target.slug)
    return
  }
  if (target.type === 'portal') {
    openPortal(target.path)
    return
  }
  if (target.type === 'external') {
    openExternal(target.url)
    return
  }
  if (target.type === 'unsupported') toast('暂不支持打开该链接')
}

function openExternal(url) {
  let opened = false
  // #ifdef H5
  window.open(url, '_blank', 'noopener,noreferrer')
  opened = true
  // #endif
  if (!opened) toast('请在浏览器中打开该链接')
}

function openPortal(path) {
  let opened = false
  // #ifdef H5
  window.open((API_BASE_URL || '') + path, '_blank', 'noopener,noreferrer')
  opened = true
  // #endif
  if (!opened) toast('请在官网查看该页面')
}
