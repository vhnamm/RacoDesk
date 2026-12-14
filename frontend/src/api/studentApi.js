import axiosClient from './axiosClient'
import { USE_MOCK } from './config'

const studentApi = {
  getAll: async (store) => (USE_MOCK ? store.students : axiosClient.get('/students')),
  update: async (store, id, payload) => (USE_MOCK ? store.updateStudent(id, payload) : axiosClient.put(`/students/${id}`, payload)),
  changePassword: async (store, id, payload) => (USE_MOCK ? store.changePassword(id, payload) : axiosClient.put(`/students/${id}/password`, payload)),
}
export default studentApi
