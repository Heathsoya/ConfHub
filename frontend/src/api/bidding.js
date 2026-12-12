import http from './http'

// 可竞标论文：后端已排除本人参与、已决定和不可竞标状态
export const listBiddingPapers = () => http.get('/reviewer/bidding/papers')

// preference: EAGER / WILLING / NEUTRAL / RELUCTANT
export const putBid = (paperId, data) =>
  http.put(`/reviewer/bidding/papers/${paperId}`, data)

export const deleteBid = (paperId) =>
  http.delete(`/reviewer/bidding/papers/${paperId}`)

export const declareConflict = (paperId, reason) =>
  http.post(`/reviewer/bidding/conflicts/${paperId}`, { reason })

export const withdrawConflict = (paperId) =>
  http.delete(`/reviewer/bidding/conflicts/${paperId}`)
