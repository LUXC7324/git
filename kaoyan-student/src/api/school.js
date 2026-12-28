import { request } from '@/utils/request'

export function getPrograms(params) {
  return request({
    url: '/api/programs',
    method: 'GET',
    data: params
  })
}

export function getProgramFilters() {
  return request({
    url: '/api/programs/filters',
    method: 'GET'
  })
}

export function getProgramDetail(id) {
  return request({
    url: `/api/programs/${id}`,
    method: 'GET'
  })
}

export function comparePrograms(ids) {
  const value = Array.isArray(ids) ? ids.join(',') : String(ids || '')
  return request({
    url: '/api/programs/compare',
    method: 'GET',
    data: { ids: value }
  })
}

export function addFavorite(id) {
  return request({
    url: `/api/programs/${id}/favorite`,
    method: 'POST'
  })
}

export function removeFavorite(id) {
  return request({
    url: `/api/programs/${id}/favorite`,
    method: 'DELETE'
  })
}

export function getFavorites() {
  return request({
    url: '/api/favorites',
    method: 'GET'
  })
}

export function getNotifications() {
  return request({
    url: '/api/notifications',
    method: 'GET'
  })
}

export function getUnreadCount() {
  return request({
    url: '/api/notifications/unread-count',
    method: 'GET'
  })
}

export function markNotificationRead(id) {
  return request({
    url: `/api/notifications/${id}/read`,
    method: 'POST'
  })
}

export function markAllNotificationsRead() {
  return request({
    url: '/api/notifications/read-all',
    method: 'POST'
  })
}
