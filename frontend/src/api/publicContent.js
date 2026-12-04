import http from './http'

// 公共内容接口：后端已放行 /api/public/**，无需登录。
// 返回的 downloadUrl / pdfUrl / pptUrl / photoUrl / logoUrl 都是同源直链，
// 可直接用于 <a href>、window.open 或 <img src>，不需要再封装下载函数。

export const getHome = () => http.get('/public/home')

export const getCfp = () => http.get('/public/cfp')

// type 可选：CHAIR / COMMITTEE / KEYNOTE；不传返回全部并按类型排序
export const getExperts = (type) =>
  http.get('/public/experts', { params: type ? { type } : {} })

export const getReports = () => http.get('/public/reports')

export const getSchedule = () => http.get('/public/schedule')

export const getNotices = () => http.get('/public/notices')

export const getMaterials = () => http.get('/public/materials')

// 参会报名：姓名/邮箱必填，重复邮箱后端返回 409
export const registerAttendee = (data) => http.post('/public/registrations', data)
