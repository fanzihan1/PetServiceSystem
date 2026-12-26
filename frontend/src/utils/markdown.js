function escapeHtml(raw = '') {
  return raw
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')
}

function formatInline(text) {
  return text
    .replace(/`([^`\n]+)`/g, '<code>$1</code>')
    .replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>')
    .replace(/\*([^*\n]+)\*/g, '<em>$1</em>')
}

export function renderMarkdown(source = '') {
  if (!source) return ''
  const codeBlocks = []
  let escaped = escapeHtml(source).replace(/\r\n/g, '\n')

  escaped = escaped.replace(/```([a-zA-Z0-9_-]*)\n([\s\S]*?)```/g, (_match, _lang, code) => {
    const token = `@@CODE_BLOCK_${codeBlocks.length}@@`
    codeBlocks.push(`<pre><code>${code.trimEnd()}</code></pre>`)
    return token
  })

  const lines = escaped.split('\n')
  const html = []
  let listType = null

  const closeList = () => {
    if (listType) {
      html.push(`</${listType}>`)
      listType = null
    }
  }

  for (const line of lines) {
    const trimmed = line.trim()
    if (!trimmed) {
      closeList()
      continue
    }

    if (/^@@CODE_BLOCK_\d+@@$/.test(trimmed)) {
      closeList()
      html.push(trimmed)
      continue
    }

    const heading = trimmed.match(/^(#{1,4})\s+(.+)$/)
    if (heading) {
      closeList()
      const tag = heading[1].length <= 2 ? 'h3' : 'h4'
      html.push(`<${tag}>${formatInline(heading[2])}</${tag}>`)
      continue
    }

    const ulMatch = trimmed.match(/^[-*•]\s+(.+)$/)
    if (ulMatch) {
      if (listType !== 'ul') {
        closeList()
        listType = 'ul'
        html.push('<ul>')
      }
      html.push(`<li>${formatInline(ulMatch[1])}</li>`)
      continue
    }

    const olMatch = trimmed.match(/^\d+[.)、]\s+(.+)$/)
    if (olMatch) {
      if (listType !== 'ol') {
        closeList()
        listType = 'ol'
        html.push('<ol>')
      }
      html.push(`<li>${formatInline(olMatch[1])}</li>`)
      continue
    }

    closeList()
    html.push(`<p>${formatInline(trimmed)}</p>`)
  }
  closeList()

  let result = html.join('')
  codeBlocks.forEach((block, idx) => {
    result = result.replace(`@@CODE_BLOCK_${idx}@@`, block)
  })
  return result
}
