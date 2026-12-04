import http from './http'

// 论文类型字典（研究论文 / 综述 / 应用研究）
export const listPaperTypes = () => http.get('/paper-types')

// 我的论文列表：q 为搜索词，status 为 DRAFT/SUBMITTED 等状态码
export const listPapers = (params = {}) => http.get('/papers', { params })

export const getPaper = (id) => http.get(`/papers/${id}`)

export const createPaper = (data) => http.post('/papers', data)

export const updatePaper = (id, data) => http.put(`/papers/${id}`, data)

export const deletePaper = (id) => http.delete(`/papers/${id}`)

export const submitPaper = (id) => http.post(`/papers/${id}/submit`)

/**
 * 上传论文文件。
 * FormData 由浏览器自动生成 multipart boundary，不能手动设置 Content-Type。
 * 上传可能较慢，单独放宽超时时间。
 */
export const uploadPaperFile = (paperId, file, fileType, onProgress) => {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('fileType', fileType)
  return http.post(`/papers/${paperId}/files`, formData, {
    timeout: 60000,
    onUploadProgress: onProgress
  })
}

export const deletePaperFile = (paperId, fileId) =>
  http.delete(`/papers/${paperId}/files/${fileId}`)

// 文件直链：用于 iframe/img 预览和浏览器下载；同源请求会自动携带 Session Cookie
export const paperFileUrl = (paperId, fileId, download = false) =>
  `/api/papers/${paperId}/files/${fileId}${download ? '?download=true' : ''}`

// 作者定稿：仅 ACCEPTED 状态可上传
export const uploadFinalFile = (paperId, file, onProgress) => {
  const formData = new FormData()
  formData.append('file', file)
  return http.post(`/papers/${paperId}/final-file`, formData, {
    timeout: 60000,
    onUploadProgress: onProgress
  })
}

export const finalFileUrl = (paperId) => `/api/papers/${paperId}/final-file`
