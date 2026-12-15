import axiosClient from './axiosClient'

// Công khai (khách vẫn gọi được). Danh sách trả Page: { content, page: { size, number, totalElements, totalPages } }
const catalogApi = {
  languages: () => axiosClient.get('/languages'), // [{ id, code, name, levels: [{ id, name, sortOrder }] }]
  notifications: (params) => axiosClient.get('/notifications', { params }),
  courses: (params) => axiosClient.get('/courses', { params }),
  course: (id) => axiosClient.get(`/courses/${id}`),
  classesOfCourse: (courseId) => axiosClient.get(`/courses/${courseId}/classes`), // lớp đang nhận đăng ký (+ myRegistrationStatus nếu đã đăng nhập)
}
export default catalogApi
