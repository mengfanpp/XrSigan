// 富文本白名单清洗。小程序的 rich-text 不继承外部样式，这里顺带补上内联样式。

const DROP_WITH_CONTENT = ['script', 'style', 'iframe', 'object', 'embed', 'noscript', 'template', 'textarea', 'title', 'svg', 'math']

const STYLES = {
  p: 'margin:0 0 14px;',
  h1: 'font-size:20px;font-weight:600;margin:24px 0 12px;color:#0f172a;',
  h2: 'font-size:18px;font-weight:600;margin:22px 0 10px;color:#0f172a;',
  h3: 'font-size:16px;font-weight:600;margin:18px 0 8px;color:#0f172a;',
  h4: 'font-size:15px;font-weight:600;margin:16px 0 8px;color:#0f172a;',
  h5: 'font-size:15px;font-weight:600;margin:16px 0 8px;',
  h6: 'font-size:14px;font-weight:600;margin:16px 0 8px;',
  ul: 'margin:0 0 14px;padding-left:22px;',
  ol: 'margin:0 0 14px;padding-left:22px;',
  li: 'margin:0 0 6px;',
  a: 'color:#2563eb;text-decoration:underline;',
  strong: 'font-weight:600;color:#0f172a;',
  b: 'font-weight:600;color:#0f172a;',
  blockquote: 'margin:0 0 14px;padding:8px 14px;border-left:3px solid #93b4f5;background:#f5f8ff;color:#475569;',
  pre: 'margin:0 0 14px;padding:12px;background:#f1f5f9;white-space:pre-wrap;word-break:break-all;',
  hr: 'margin:20px 0;border:none;border-top:1px solid #e5e9f0;',
  img: 'max-width:100%;height:auto;',
  table: 'width:100%;border-collapse:collapse;margin:0 0 14px;font-size:13px;',
  th: 'border:1px solid #e5e9f0;padding:6px 8px;background:#f5f7fb;',
  td: 'border:1px solid #e5e9f0;padding:6px 8px;',
}
const PLAIN = ['div', 'span', 'br', 'em', 'i', 'u', 's', 'del', 'ins', 'sub', 'sup', 'code', 'small', 'mark',
  'thead', 'tbody', 'tfoot', 'tr', 'caption', 'figure', 'figcaption', 'section', 'article', 'dl', 'dt', 'dd', 'abbr']
const ALLOWED = new Set([...Object.keys(STYLES), ...PLAIN])
const VOID = new Set(['br', 'hr', 'img'])

const SAFE_STYLE_PROPS = new Set(['color', 'background-color', 'text-align', 'font-weight', 'font-style',
  'text-decoration', 'text-indent', 'padding-left'])

function escapeAttr(v) {
  return v.replace(/&(?![a-zA-Z#0-9]+;)/g, '&amp;').replace(/"/g, '&quot;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
}

function parseAttrs(raw) {
  const attrs = {}
  const re = /([a-zA-Z_:][-a-zA-Z0-9_:.]*)\s*(?:=\s*(?:"([^"]*)"|'([^']*)'|([^\s"'=<>`]+)))?/g
  let m
  while ((m = re.exec(raw))) {
    const name = m[1].toLowerCase()
    if (!(name in attrs)) attrs[name] = m[2] ?? m[3] ?? m[4] ?? ''
  }
  return attrs
}

function safeStyle(style) {
  return (style || '')
    .split(';')
    .map((decl) => {
      const i = decl.indexOf(':')
      if (i < 0) return ''
      const prop = decl.slice(0, i).trim().toLowerCase()
      const value = decl.slice(i + 1).trim()
      if (!SAFE_STYLE_PROPS.has(prop)) return ''
      if (!/^[#a-zA-Z0-9.,%()\s-]+$/.test(value) || /url|expression/i.test(value)) return ''
      return `${prop}:${value};`
    })
    .join('')
}

function safeUrl(url, baseUrl, isImage) {
  const value = (url || '').trim()
  if (/^https?:\/\//i.test(value)) return value
  if (isImage && /^data:image\/(png|jpe?g|gif|webp);base64,[a-z0-9+/=\s]+$/i.test(value)) return value
  if (!isImage && /^(mailto|tel):/i.test(value)) return value
  if (/^\/(?![/\\])/.test(value)) return baseUrl + value
  return ''
}

export function sanitizeHtml(html, baseUrl = '') {
  let src = String(html || '').replace(/<!--[\s\S]*?(-->|$)/g, '')
  for (const tag of DROP_WITH_CONTENT) {
    src = src.replace(new RegExp(`<${tag}\\b[\\s\\S]*?(<\\/${tag}\\s*>|$)`, 'gi'), '')
  }

  const out = []
  const stack = []
  const re = /<(\/?)([a-zA-Z][a-zA-Z0-9]*)((?:"[^"]*"|'[^']*'|[^'">])*)>/g
  const text = (s) => s.replace(/</g, '&lt;').replace(/>/g, '&gt;')
  let last = 0
  let m
  while ((m = re.exec(src))) {
    out.push(text(src.slice(last, m.index)))
    last = re.lastIndex
    const tag = m[2].toLowerCase()
    if (!ALLOWED.has(tag)) continue

    if (m[1]) {
      const i = stack.lastIndexOf(tag)
      if (i < 0) continue
      while (stack.length > i) out.push(`</${stack.pop()}>`)
      continue
    }

    const attrs = parseAttrs(m[3])
    let extra = ''
    if (tag === 'img') {
      const url = safeUrl(attrs.src, baseUrl, true)
      if (!url) continue
      extra += ` src="${escapeAttr(url)}" alt="${escapeAttr(attrs.alt || '')}"`
    } else if (tag === 'a') {
      const url = safeUrl(attrs.href, baseUrl, false)
      if (url) extra += ` href="${escapeAttr(url)}"`
    } else if (tag === 'td' || tag === 'th') {
      for (const k of ['colspan', 'rowspan']) {
        if (/^\d{1,3}$/.test(attrs[k] || '')) extra += ` ${k}="${attrs[k]}"`
      }
    }
    const style = (STYLES[tag] || '') + safeStyle(attrs.style)
    if (style) extra += ` style="${style}"`
    out.push(`<${tag}${extra}>`)
    if (!VOID.has(tag)) stack.push(tag)
  }
  out.push(text(src.slice(last)))
  while (stack.length) out.push(`</${stack.pop()}>`)
  return out.join('')
}

/** 页面顶部已显示标题，去掉正文开头重复的同名标题 */
export function stripLeadingTitle(html, title) {
  const m = /^\s*<h([1-3])[^>]*>([\s\S]*?)<\/h\1>/i.exec(html || '')
  if (m && m[2].replace(/<[^>]*>/g, '').trim() === (title || '').trim()) return html.slice(m[0].length)
  return html || ''
}
