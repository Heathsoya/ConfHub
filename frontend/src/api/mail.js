import http from './http'

export const getInbox = (email, page = 1, size = 20) =>
  http.get('/mail/inbox', { params: { email, page, size } })

export const getMyMail = (page = 1, size = 20) =>
  http.get('/mail/my', { params: { page, size } })
