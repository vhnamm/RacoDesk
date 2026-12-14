import axiosClient from './axiosClient'
import { USE_MOCK } from './config'

const registrationApi = {
  create: async (store, studentId, classId) => (USE_MOCK ? store.createRegistration(studentId, classId) : axiosClient.post('/registrations', { studentId, classId })),
  cancel: async (store, id) => (USE_MOCK ? store.cancelRegistration(id) : axiosClient.patch(`/registrations/${id}/cancel`)),
  confirm: async (store, id) => (USE_MOCK ? store.confirmRegistration(id) : axiosClient.patch(`/registrations/${id}/confirm`)),
  reject: async (store, id, reason) => (USE_MOCK ? store.rejectRegistration(id, reason) : axiosClient.patch(`/registrations/${id}/reject`, { reason })),
}
export default registrationApi
