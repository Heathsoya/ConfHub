import http from './http'

export const applyReviewer = () => http.post('/reviewer/apply')
export const getReviewerProfile = () => http.get('/reviewer/profile')
export const updateReviewerProfile = (data) => http.put('/reviewer/profile', data)
