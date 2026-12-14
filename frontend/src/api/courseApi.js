import axiosClient from './axiosClient'
import { USE_MOCK } from './config'

const courseApi = {
  getAll: async (store) => (USE_MOCK ? store.courses : axiosClient.get('/courses')),
  create: async (store, payload) => (USE_MOCK ? store.addCourse(payload) : axiosClient.post('/courses', payload)),
  update: async (store, id, payload) => (USE_MOCK ? store.updateCourse(id, payload) : axiosClient.put(`/courses/${id}`, payload)),
  remove: async (store, id) => (USE_MOCK ? store.deleteCourse(id) : axiosClient.delete(`/courses/${id}`)),
}
export default courseApi
