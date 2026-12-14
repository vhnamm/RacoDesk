import axiosClient from './axiosClient'
import { USE_MOCK } from './config'

const authApi = {
  login: async (store, payload) => (USE_MOCK ? store.login(payload) : axiosClient.post('/auth/login', payload)),
  register: async (store, payload) => (USE_MOCK ? store.registerStudent(payload) : axiosClient.post('/auth/register', payload)),
}
export default authApi
