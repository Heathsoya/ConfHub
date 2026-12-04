import http from './http'

export const register = (data) => http.post('/auth/register', data)

export const login = (data) => http.post('/auth/login', data)

export const logout = () => http.post('/auth/logout', null, { silent: true })

export const fetchMe = () => http.get('/auth/me', { silent: true })
