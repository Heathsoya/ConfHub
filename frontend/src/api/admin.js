import http from './http'

export const listMailOutbox = (params) => http.get('/admin/mail-outbox', { params })

export const importReviewers = (items) => http.post('/admin/reviewers/import', items)

export const createExpert = (data) => http.post('/admin/experts', data)

export const listExperts = () => http.get('/admin/experts')
