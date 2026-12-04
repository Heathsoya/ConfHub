// 时间格式化：兼容后端返回的时间戳数字或 ISO 字符串
export function formatDateTime(value) {
  if (value === null || value === undefined || value === '') {
    return '—'
  }
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return String(value)
  }
  const pad = (number) => String(number).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ` +
    `${pad(date.getHours())}:${pad(date.getMinutes())}`
}

// 只显示日期（yyyy-mm-dd）；公共内容里的“重要日期/有效期”不需要时分
export function formatDate(value) {
  if (value === null || value === undefined || value === '') {
    return '—'
  }
  if (typeof value === 'string') {
    const matched = value.match(/^(\d{4})-(\d{2})-(\d{2})/)
    if (matched) {
      return `${matched[1]}-${matched[2]}-${matched[3]}`
    }
  }
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return String(value)
  }
  const pad = (number) => String(number).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

// 文件大小格式化，用于论文附件列表
export function formatFileSize(bytes) {
  if (bytes === null || bytes === undefined) {
    return '—'
  }
  if (bytes < 1024) {
    return `${bytes} B`
  }
  if (bytes < 1024 * 1024) {
    return `${(bytes / 1024).toFixed(1)} KB`
  }
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}

// 列表里的摘要截断，避免表格行过高
export function truncate(text, maxLength = 80) {
  if (!text) {
    return ''
  }
  return text.length > maxLength ? `${text.slice(0, maxLength)}…` : text
}
