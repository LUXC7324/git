import { request } from '@/utils/request'

export function getArchive() {
  return request({
    url: '/api/archive',
    method: 'GET'
  })
}

export function saveExamProfile(data) {
  return request({
    url: '/api/archive/profile',
    method: 'PUT',
    data
  })
}

export function saveAdmissionGoal(data) {
  return request({
    url: '/api/archive/goal',
    method: 'PUT',
    data
  })
}
