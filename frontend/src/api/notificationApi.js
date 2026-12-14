import axiosClient from './axiosClient'
import { USE_MOCK } from './config'

const notificationApi = {
  getAll: async (store) => (USE_MOCK ? store.notifications : axiosClient.get('/notifications')),
}
export default notificationApi
