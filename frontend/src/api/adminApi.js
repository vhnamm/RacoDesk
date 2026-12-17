import axiosClient from './axiosClient'

const adminApi = {
  courses: (params) => axiosClient.get('/admin/courses', { params }),
  createCourse: (body) => axiosClient.post('/admin/courses', body),
  updateCourse: (id, body) => axiosClient.put(`/admin/courses/${id}`, body),
  deleteCourse: (id) => axiosClient.delete(`/admin/courses/${id}`),

  teachers: (params) => axiosClient.get('/admin/teachers', { params }), // Page { id, fullName, email, phone, active, classCount }; params keyword, active, page, size
  teacherOptions: () => axiosClient.get('/admin/teachers/options'), // [{ id, fullName, email, phone }] giảng viên đang làm việc (dropdown)
  createTeacher: (body) => axiosClient.post('/admin/teachers', body), // { fullName, email, phone, active }
  updateTeacher: (id, body) => axiosClient.put(`/admin/teachers/${id}`, body),
  deleteTeacher: (id) => axiosClient.delete(`/admin/teachers/${id}`),
  rooms: () => axiosClient.get('/admin/rooms'), // [{ id, name, capacity, online }]

  classes: (params) => axiosClient.get('/admin/classes', { params }),
  createClass: (body) => axiosClient.post('/admin/classes', body),
  updateClass: (id, body) => axiosClient.put(`/admin/classes/${id}`, body),
  deleteClass: (id) => axiosClient.delete(`/admin/classes/${id}`),
  setClassOpen: (id, isOpen) => axiosClient.patch(`/admin/classes/${id}/open`, { isOpen }),
  conflictCheck: (body) => axiosClient.post('/admin/classes/conflict-check', body),
  classStudents: (id) => axiosClient.get(`/admin/classes/${id}/students`),

  registrations: (params) => axiosClient.get('/admin/registrations', { params }), // { status, keyword, classId, page, size, sort }
  registrationCounts: () => axiosClient.get('/admin/registrations/counts'),
  confirm: (id) => axiosClient.post(`/admin/registrations/${id}/confirm`),
  reject: (id, reason) => axiosClient.post(`/admin/registrations/${id}/reject`, { reason }),
  transfer: (id, targetClassId) => axiosClient.post(`/admin/registrations/${id}/transfer`, { targetClassId }),

  students: (params) => axiosClient.get('/admin/students', { params }),
  studentDetail: (id) => axiosClient.get(`/admin/students/${id}`),

  statisticsOverview: (params) => axiosClient.get('/admin/statistics/overview', { params }),
  statisticsClasses: (params) => axiosClient.get('/admin/statistics/classes', { params }),
}
export default adminApi
