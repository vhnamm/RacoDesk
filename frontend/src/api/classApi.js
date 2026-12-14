import axiosClient from './axiosClient'
import { USE_MOCK } from './config'

const classApi = {
  getAll: async (store) => (USE_MOCK ? store.classes : axiosClient.get('/classes')),
  create: async (store, payload) => (USE_MOCK ? store.addClass(payload) : axiosClient.post('/classes', payload)),
  update: async (store, id, payload) => (USE_MOCK ? store.updateClass(id, payload) : axiosClient.put(`/classes/${id}`, payload)),
  remove: async (store, id) => (USE_MOCK ? store.deleteClass(id) : axiosClient.delete(`/classes/${id}`)),
}
export default classApi
