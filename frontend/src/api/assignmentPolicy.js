import http from './http'

export const getAssignmentPolicy = () => http.get('/admin/assignment-policy')

export const updateAssignmentPolicy = (data) => http.put('/admin/assignment-policy', data)

// 立即执行一次自动分配（不受定时开关和间隔限制）
export const runAutoAssignment = () => http.post('/admin/assignment-policy/run')
