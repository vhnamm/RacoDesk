import axiosClient from './axiosClient'

const studentApi = {
  eligibility: (classId) => axiosClient.get(`/student/classes/${classId}/eligibility`),
  register: (classId) => axiosClient.post('/student/registrations', { classId }),
  cancel: (id) => axiosClient.post(`/student/registrations/${id}/cancel`),
  registrations: (params) => axiosClient.get('/student/registrations', { params }), // { tab: CURRENT | HISTORY, page, size }
  recent: (limit = 4) => axiosClient.get('/student/registrations/recent', { params: { limit } }),
  homeSummary: () => axiosClient.get('/student/home/summary'),
  homeClasses: (tab) => axiosClient.get('/student/home/classes', { params: { tab } }), // ONGOING | COMPLETED
  homeSchedule: (month) => axiosClient.get('/student/home/schedule', { params: { month } }), // yyyy-MM
}
export default studentApi
