import axios from 'axios'
import { ElMessage } from 'element-plus'

// 创建axios实例
const service = axios.create({
  baseURL: '/api', // 请求的前缀
  timeout: 30000, // AI 分析接口偶尔较慢，适当放宽
})

// 请求拦截器
service.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers['token'] = token
    }
    return config
  },
  (error) => Promise.reject(error)
)

const TOKEN_ERROR_CODES = ['-1', '401', 'A0301', 'A0230']

// 响应拦截器
service.interceptors.response.use(
  (response) => {
    const { data, config } = response

    if (data && String(data.code) === '200') {
      return data.data
    }

    const code = data ? String(data.code) : ''
    const msg = data?.msg || data?.message || '请求失败'

    if (TOKEN_ERROR_CODES.includes(code)) {
      localStorage.removeItem('token')
      localStorage.removeItem('userInfo')
      if (!config.url?.includes('/login') && !location.pathname.startsWith('/auth')) {
        ElMessage.error(msg || '登录已过期，请重新登录')
        window.location.href = '/auth/login'
        return Promise.reject(new Error(msg))
      }
    }

    ElMessage.error(msg)
    return Promise.reject(new Error(msg))
  },
  (error) => {
    const status = error.response?.status
    const data = error.response?.data
    const msg = data?.msg || data?.message || error.message || '网络请求失败'

    if (status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('userInfo')
      if (!location.pathname.startsWith('/auth')) {
        window.location.href = '/auth/login'
      }
    }

    ElMessage.error(msg)
    return Promise.reject(error)
  }
)

export default service
