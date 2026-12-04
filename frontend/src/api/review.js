import http from './http'

// 评审工作台：当前评审专家的任务列表
export const getReviewWorkbench = () => http.get('/reviewer/workbench')

// 任务详情：论文信息 + 已有评审（已提交时）
export const getReviewAssignment = (assignmentId) =>
  http.get(`/reviewer/assignments/${assignmentId}`)

// 提交结构化评审
export const submitReview = (assignmentId, data) =>
  http.post(`/reviewer/assignments/${assignmentId}/review`, data)
