import { request } from '@/utils/request'

export function register(data) {
  return request({
    url: '/api/auth/register',
    method: 'POST',
    data,
    skipAuthRedirect: true
  })
}

export function login(data) {
  return request({
    url: '/api/auth/login',
    method: 'POST',
    data,
    skipAuthRedirect: true
  })
}

export function me() {
  return request({
    url: '/api/auth/me',
    method: 'GET'
  })
}

export function logout() {
  return request({
    url: '/api/auth/logout',
    method: 'POST',
    skipAuthRedirect: true,
    showError: false
  })
}
