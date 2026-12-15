import axios from 'axios'

const client = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api/v1',
  withCredentials: true,
  headers: { 'Content-Type': 'application/json' },
})

let accessToken = null
let refreshPromise = null

export const tokenStore = {
  get: () => accessToken,
  set: (token) => { accessToken = token },
  clear: () => { accessToken = null },
}

client.interceptors.request.use((config) => {
  if (accessToken) config.headers.Authorization = `Bearer ${accessToken}`
  return config
})

client.interceptors.response.use(
  (response) => response,
  async (error) => {
    const request = error.config
    if (!request || error.response?.status !== 401 || request._retry || request.url?.includes('/auth/refresh-token')) {
      return Promise.reject(error)
    }
    request._retry = true
    try {
      refreshPromise ??= client.post('/auth/refresh-token').then((response) => {
        tokenStore.set(response.data.data.accessToken)
        return response.data.data
      }).finally(() => { refreshPromise = null })
      await refreshPromise
      request.headers = request.headers || {}
      request.headers.Authorization = `Bearer ${tokenStore.get()}`
      return client(request)
    } catch (refreshError) {
      tokenStore.clear()
      window.dispatchEvent(new Event('physioconnect:session-expired'))
      return Promise.reject(refreshError)
    }
  },
)

export const unwrap = (request) => request.then((response) => response.data.data)
export const errorMessage = (error) => error.response?.data?.error?.message || error.message || 'Something went wrong. Please try again.'
export default client
