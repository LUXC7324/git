const TOKEN_KEY = 'kaoyan_token'
const USER_KEY = 'kaoyan_user'

export function getToken() {
  return uni.getStorageSync(TOKEN_KEY) || ''
}

export function getStoredUser() {
  const raw = uni.getStorageSync(USER_KEY)
  if (!raw) {
    return null
  }
  if (typeof raw === 'string') {
    try {
      return JSON.parse(raw)
    } catch (e) {
      return null
    }
  }
  return raw
}

export function setSession({ token, user }) {
  uni.setStorageSync(TOKEN_KEY, token)
  uni.setStorageSync(USER_KEY, user)
}

export function clearSession() {
  uni.removeStorageSync(TOKEN_KEY)
  uni.removeStorageSync(USER_KEY)
}
