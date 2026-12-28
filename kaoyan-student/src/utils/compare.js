const COMPARE_KEY = 'kaoyan_compare_ids'

export const COMPARE_LIMIT = 4

export function getCompareIds() {
  const raw = uni.getStorageSync(COMPARE_KEY)
  let list = []
  if (Array.isArray(raw)) {
    list = raw
  } else if (typeof raw === 'string' && raw) {
    try {
      list = JSON.parse(raw)
    } catch (e) {
      list = []
    }
  }
  if (!Array.isArray(list)) {
    return []
  }
  return list.map((item) => Number(item)).filter((item) => Number.isFinite(item))
}

export function saveCompareIds(ids) {
  const clean = [...new Set((ids || []).map((item) => Number(item)).filter((item) => Number.isFinite(item)))]
  const limited = clean.slice(0, COMPARE_LIMIT)
  uni.setStorageSync(COMPARE_KEY, JSON.stringify(limited))
  return limited
}

export function toggleCompareId(id) {
  const target = Number(id)
  const ids = getCompareIds()
  const index = ids.indexOf(target)
  if (index >= 0) {
    ids.splice(index, 1)
    saveCompareIds(ids)
    return { ids, added: false, full: false }
  }
  if (ids.length >= COMPARE_LIMIT) {
    return { ids, added: false, full: true }
  }
  ids.push(target)
  saveCompareIds(ids)
  return { ids, added: true, full: false }
}

export function removeCompareId(id) {
  const ids = getCompareIds().filter((item) => item !== Number(id))
  return saveCompareIds(ids)
}

export function clearCompareIds() {
  uni.removeStorageSync(COMPARE_KEY)
  return []
}
