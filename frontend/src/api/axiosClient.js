import axios from 'axios'

const BASE_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080/api'
const TOKEN_KEY = 'token'

export const tokenStore = {
  get: () => localStorage.getItem(TOKEN_KEY),
  set: (t) => localStorage.setItem(TOKEN_KEY, t),
  clear: () => localStorage.removeItem(TOKEN_KEY),
}

// withCredentials: refresh token nằm trong cookie HttpOnly do BE đặt
const axiosClient = axios.create({ baseURL: BASE_URL, withCredentials: true })

axiosClient.interceptors.request.use((config) => {
  const token = tokenStore.get()
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

let refreshing = null
const refreshToken = () => {
  refreshing ||= axios
    .post(`${BASE_URL}/auth/refresh-token`, null, { withCredentials: true })
    .then((res) => {
      tokenStore.set(res.data.data.accessToken)
    })
    .finally(() => {
      refreshing = null
    })
  return refreshing
}

axiosClient.interceptors.response.use(
  // BE luôn bọc { success, data }: bóc sẵn để nơi gọi nhận thẳng data
  (res) => res.data?.data ?? res.data,
  async (err) => {
    const config = err.config
    const status = err.response?.status
    // Access token hết hạn (15 phút): xin token mới bằng cookie rồi gọi lại đúng một lần
    if (status === 401 && tokenStore.get() && !config._retry && !config.url.startsWith('/auth/')) {
      config._retry = true
      try {
        await refreshToken()
        return axiosClient(config)
      } catch {
        tokenStore.clear()
        window.dispatchEvent(new Event('auth:expired'))
      }
    }
    const body = err.response?.data
    const fieldMessages = body?.fieldErrors?.map((f) => f.message).filter(Boolean)
    const message = fieldMessages?.length ? fieldMessages.join('. ') : body?.message || err.message || 'Đã có lỗi xảy ra'
    return Promise.reject({ status, code: body?.code, message, fieldErrors: body?.fieldErrors })
  },
)

/** Gom mọi trang của một API phân trang (size tối đa 100). */
export async function getAllPages(url, params = {}) {
  const items = []
  for (let page = 0; ; page += 1) {
    const res = await axiosClient.get(url, { params: { ...params, page, size: 100 } })
    items.push(...res.content)
    if (page + 1 >= res.page.totalPages) return items
  }
}

export default axiosClient
