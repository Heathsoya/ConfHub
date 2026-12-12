import http from './http'

export const listAdminPapers = (params = {}) => http.get('/admin/papers', { params })

export const getAdminPaper = (id) => http.get(`/admin/papers/${id}`)

export const decideAdminPaper = (id, data) =>
  http.post(`/admin/papers/${id}/decision`, data)

// 评审意见返回后要求作者修改；作者重新提交后才能创建下一轮
export const requestPaperRevision = (id, comment = '') =>
  http.post(`/admin/papers/${id}/request-revision`, { comment })

// 管理员文件直链：预览/下载论文正文或补充文件
export const adminPaperFileUrl = (paperId, fileId, download = false) =>
  `/api/admin/papers/${paperId}/files/${fileId}${download ? '?download=true' : ''}`

export const adminFinalFileUrl = (paperId) =>
  `/api/admin/papers/${paperId}/final-file`

// 评审方案
export const createReviewRound = (paperId, data = {}) =>
  http.post(`/admin/papers/${paperId}/review-rounds`, data)

export const getReviewRound = (paperId, roundId) =>
  http.get(`/admin/papers/${paperId}/review-rounds/${roundId}`)

export const autoAssignReviewers = (paperId, roundId) =>
  http.post(`/admin/papers/${paperId}/review-rounds/${roundId}/auto-assign`)

export const addReviewAssignment = (paperId, roundId, reviewerId) =>
  http.post(`/admin/papers/${paperId}/review-rounds/${roundId}/assignments`, {
    reviewerId
  })

export const removeReviewAssignment = (paperId, roundId, assignmentId) =>
  http.delete(
    `/admin/papers/${paperId}/review-rounds/${roundId}/assignments/${assignmentId}`
  )

export const publishReviewRound = (paperId, roundId) =>
  http.post(`/admin/papers/${paperId}/review-rounds/${roundId}/publish`)

// 统计 / 提醒
export const getAdminStats = () => http.get('/admin/stats')

export const listAdminAlerts = (params = {}) => http.get('/admin/alerts', { params })

export const markAdminAlertRead = (id) => http.post(`/admin/alerts/${id}/read`)
