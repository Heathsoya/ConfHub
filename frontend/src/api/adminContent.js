import http from './http'

const BASE = '/admin/content'

// 把普通对象 + 文件组装成 multipart；后端字段名统一为 file。
// 空值不发送；布尔值显式转成 "true"/"false"，否则表单里会丢。
function toFormData(payload) {
  const formData = new FormData()
  Object.entries(payload).forEach(([key, value]) => {
    if (value === undefined || value === null || value === '') {
      return
    }
    formData.append(key, value instanceof File ? value : String(value))
  })
  return formData
}

// 会议信息（单行配置）
export const getConference = () => http.get(`${BASE}/conference`)
export const updateConference = (data) => http.put(`${BASE}/conference`, data)

// 重要日期
export const listDates = () => http.get(`${BASE}/dates`)
export const createDate = (data) => http.post(`${BASE}/dates`, data)
export const updateDate = (id, data) => http.put(`${BASE}/dates/${id}`, data)
export const deleteDate = (id) => http.delete(`${BASE}/dates/${id}`)

// 专题
export const listTopics = () => http.get(`${BASE}/topics`)
export const createTopic = (data) => http.post(`${BASE}/topics`, data)
export const updateTopic = (id, data) => http.put(`${BASE}/topics/${id}`, data)
export const deleteTopic = (id) => http.delete(`${BASE}/topics/${id}`)

// 日程
export const listSchedule = () => http.get(`${BASE}/schedule`)
export const createSchedule = (data) => http.post(`${BASE}/schedule`, data)
export const updateSchedule = (id, data) => http.put(`${BASE}/schedule/${id}`, data)
export const deleteSchedule = (id) => http.delete(`${BASE}/schedule/${id}`)

// 主办/协办单位（logo 字段名 file）
export const listOrganizers = () => http.get(`${BASE}/organizers`)
export const createOrganizer = (data, file) =>
  http.post(`${BASE}/organizers`, toFormData({ ...data, file }))
export const updateOrganizer = (id, data, file) =>
  http.put(`${BASE}/organizers/${id}`, toFormData({ ...data, file }))
export const deleteOrganizer = (id) => http.delete(`${BASE}/organizers/${id}`)

// 通知（PDF 字段名 file）
export const listNotices = () => http.get(`${BASE}/notices`)
export const createNotice = (data, file) =>
  http.post(`${BASE}/notices`, toFormData({ ...data, file }))
export const updateNotice = (id, data, file) =>
  http.put(`${BASE}/notices/${id}`, toFormData({ ...data, file }))
export const deleteNotice = (id) => http.delete(`${BASE}/notices/${id}`)

// 资料（文件字段名 file）
export const listMaterials = () => http.get(`${BASE}/materials`)
export const createMaterial = (data, file) =>
  http.post(`${BASE}/materials`, toFormData({ ...data, file }))
export const updateMaterial = (id, data, file) =>
  http.put(`${BASE}/materials/${id}`, toFormData({ ...data, file }))
export const deleteMaterial = (id) => http.delete(`${BASE}/materials/${id}`)

// 报告（PPT 字段名 file）
export const listReports = () => http.get(`${BASE}/reports`)
export const createReport = (data, file) =>
  http.post(`${BASE}/reports`, toFormData({ ...data, file }))
export const updateReport = (id, data, file) =>
  http.put(`${BASE}/reports/${id}`, toFormData({ ...data, file }))
export const deleteReport = (id) => http.delete(`${BASE}/reports/${id}`)

// 专家介绍（照片字段名 file）
export const listContentExperts = () => http.get(`${BASE}/experts`)
export const createContentExpert = (data, file) =>
  http.post(`${BASE}/experts`, toFormData({ ...data, file }))
export const updateContentExpert = (id, data, file) =>
  http.put(`${BASE}/experts/${id}`, toFormData({ ...data, file }))
export const deleteContentExpert = (id) => http.delete(`${BASE}/experts/${id}`)
