import axiosClient from './axiosClient'

const authApi = {
  login: (payload) => axiosClient.post('/auth/login', payload), // { identifier, password } -> { accessToken }
  register: (payload) => axiosClient.post('/auth/register', payload), // { fullName, email, phone, password }
  logout: () => axiosClient.post('/auth/logout'),
  me: () => axiosClient.get('/auth/me'),
  profile: () => axiosClient.get('/student/profile'),
  updateProfile: (payload) => axiosClient.put('/student/profile', payload), // { fullName, email, phone, dateOfBirth }
  changePassword: (payload) => axiosClient.put('/student/password', payload), // { oldPassword, newPassword }
}
export default authApi
