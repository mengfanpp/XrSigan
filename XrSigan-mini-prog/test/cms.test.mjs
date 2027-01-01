import test from 'node:test'
import assert from 'node:assert/strict'
import { portalPath, resolveCmsLink } from '../src/utils/cms-link.js'

test('官网路径可映射到小程序页面', () => {
  assert.equal(portalPath('about'), '/about')
  assert.equal(portalPath('/portal/articles/welcome-2025'), '/articles/welcome-2025')
  assert.deepEqual(resolveCmsLink('/about'), { type: 'page', slug: 'about' })
  assert.deepEqual(resolveCmsLink('/articles'), { type: 'articles' })
  assert.deepEqual(resolveCmsLink('/links'), { type: 'portal', path: '/links' })
  assert.deepEqual(resolveCmsLink('/sitemap'), { type: 'portal', path: '/sitemap' })
})

test('异常 slug 不会抛错', () => {
  assert.deepEqual(resolveCmsLink('/articles/%E0%A4%A'), { type: 'article', slug: '%E0%A4%A' })
  assert.deepEqual(resolveCmsLink('javascript:alert(1)'), { type: 'unsupported' })
})
