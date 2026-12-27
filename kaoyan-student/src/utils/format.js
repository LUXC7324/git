export function formatDateTime(value) {
  if (!value) {
    return ''
  }
  return String(value).replace('T', ' ').slice(0, 16)
}

export function minutesToHours(minutes) {
  if (!minutes) {
    return ''
  }
  const hours = minutes / 60
  return Number.isInteger(hours) ? `${hours} 小时` : `${hours.toFixed(1)} 小时`
}

export function initialOf(text) {
  const value = String(text || '').trim()
  return value ? value.charAt(0) : '研'
}
