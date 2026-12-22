import { API_BASE_URL } from '@/config'
import { clearSession, getToken } from '@/utils/auth'

/**
 * 统一请求封装：
 * - 自动带 JWT
 * - 统一处理后端 { code, message, data } 结构
 * - 401 时清理登录态并回到登录页
 */
export function request(options) {
  const token = getToken()
  const showError = options.showError !== false

  return new Promise((resolve, reject) => {
    uni.request({
      url: API_BASE_URL + options.url,
      method: options.method || 'GET',
      data: options.data || {},
      header: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...(options.header || {})
      },
      timeout: 10000,
      success: (res) => {
        let body = res.data
        if (typeof body === 'string') {
          try {
            body = JSON.parse(body)
          } catch (e) {
            body = {}
          }
        }

        if (res.statusCode === 401 && token && !options.skipAuthRedirect) {
          clearSession()
          uni.showToast({ title: '登录已过期，请重新登录', icon: 'none' })
          setTimeout(() => {
            uni.reLaunch({ url: '/pages/login/login' })
          }, 200)
          reject(new Error('登录已过期'))
          return
        }

        if (res.statusCode >= 200 && res.statusCode < 300 && body && body.code === 0) {
          resolve(body.data)
          return
        }

        const message = (body && body.message) || '请求失败，请稍后重试'
        if (showError) {
          uni.showToast({ title: message, icon: 'none' })
        }
        reject(new Error(message))
      },
      fail: (error) => {
        const message = error && error.errMsg && error.errMsg.includes('timeout')
          ? '请求超时，请稍后重试'
          : '网络异常，请确认后端服务已启动'
        if (showError) {
          uni.showToast({ title: message, icon: 'none' })
        }
        reject(new Error(message))
      }
    })
  })
}
