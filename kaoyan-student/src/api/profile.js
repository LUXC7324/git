import { API_BASE_URL } from '@/config'
import { request } from '@/utils/request'
import { clearSession, getToken } from '@/utils/auth'

export function getProfile() {
  return request({
    url: '/api/profile',
    method: 'GET'
  })
}

export function updateProfile(nickname) {
  return request({
    url: '/api/profile',
    method: 'PUT',
    data: { nickname }
  })
}

export function changePassword(data) {
  return request({
    url: '/api/profile/password',
    method: 'PUT',
    data
  })
}

/**
 * 头像上传：uni.request 不支持文件，这里使用 uni.uploadFile 并手动处理统一响应。
 */
export function uploadAvatar(filePath) {
  const token = getToken()
  return new Promise((resolve, reject) => {
    uni.uploadFile({
      url: API_BASE_URL + '/api/profile/avatar',
      filePath,
      name: 'file',
      header: token ? { Authorization: `Bearer ${token}` } : {},
      success: (res) => {
        let body = res.data
        if (typeof body === 'string') {
          try {
            body = JSON.parse(body)
          } catch (e) {
            body = {}
          }
        }

        if (res.statusCode === 401) {
          clearSession()
          uni.showToast({ title: '登录已过期，请重新登录', icon: 'none' })
          setTimeout(() => uni.reLaunch({ url: '/pages/login/login' }), 200)
          reject(new Error('登录已过期'))
          return
        }

        if (res.statusCode >= 200 && res.statusCode < 300 && body && body.code === 0) {
          resolve(body.data)
          return
        }

        const message = (body && body.message) || '头像上传失败，请稍后重试'
        uni.showToast({ title: message, icon: 'none' })
        reject(new Error(message))
      },
      fail: () => {
        uni.showToast({ title: '头像上传失败，请检查网络', icon: 'none' })
        reject(new Error('头像上传失败'))
      }
    })
  })
}
