import http from './http'

// 报名列表：q 姓名/邮箱/单位模糊搜索，type 报名类型，page 从 1 开始
export const listRegistrations = (params = {}) =>
  http.get('/admin/registrations', { params })

// CSV 导出直链：同源请求自动带 Session Cookie；参数与列表筛选一致
export const registrationExportUrl = ({ q, type } = {}) => {
  const search = new URLSearchParams()
  if (q) search.append('q', q)
  if (type) search.append('type', type)
  const query = search.toString()
  return `/api/admin/registrations/export${query ? `?${query}` : ''}`
}
