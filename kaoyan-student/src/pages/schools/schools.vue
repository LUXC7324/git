<template>
  <view class="page">
    <view class="page-intro">
      <text class="eyebrow">院校与专业数据服务</text>
      <text class="page-title">找到适合你的目标</text>
      <text class="page-desc">按地区、层次、学科和考试科目检索，数据年份与来源一目了然。</text>
    </view>

    <view class="search-card">
      <view class="search-row">
        <view class="search-box">
          <text class="search-icon">⌕</text>
          <input
            v-model="filters.keyword"
            class="search-input"
            placeholder="搜院校、专业或学院"
            confirm-type="search"
            @confirm="handleSearch"
          />
        </view>
        <button class="search-btn" @tap="handleSearch">搜索</button>
      </view>
      <view class="filter-grid">
        <picker
          v-for="item in filterDefs"
          :key="item.field"
          class="filter-picker"
          :range="pickerRanges[item.field]"
          :value="pickerIndexes[item.field]"
          @change="onPick(item.field, $event)"
        >
          <view class="filter-pill" :class="{ active: filters[item.field] }">
            <text class="filter-value">{{ filters[item.field] || item.label }}</text>
            <text class="filter-caret">▾</text>
          </view>
        </picker>
      </view>
      <view class="filter-foot">
        <text class="result-count">共 {{ total }} 个专业</text>
        <text v-if="hasActiveFilter" class="reset-link" @tap="resetFilters">清空筛选</text>
      </view>
    </view>

    <view v-if="compareIds.length" class="compare-bar">
      <text class="compare-bar-text">已选 {{ compareIds.length }}/{{ compareLimit }} 个专业</text>
      <text class="compare-bar-clear" @tap="clearCompare">清空</text>
      <text class="compare-bar-go" @tap="goCompare">开始对比 ›</text>
    </view>

    <view v-if="items.length" class="result-list">
      <view v-for="item in items" :key="item.id" class="program-card" @tap="openDetail(item)">
        <view class="card-head">
          <view class="school-wrap">
            <text class="school-name">{{ item.schoolName }}</text>
            <view class="tag-row">
              <text class="school-location">{{ item.province }} · {{ item.city }}</text>
              <text v-for="tag in item.schoolTags" :key="tag" class="mini-tag">{{ tag }}</text>
            </view>
          </view>
          <text class="fav-btn" :class="{ active: item.favorite }" @tap.stop="toggleFavorite(item)">
            {{ item.favorite ? '★ 已收藏' : '☆ 收藏' }}
          </text>
        </view>

        <text class="major-name">{{ item.majorName }}</text>
        <text class="major-meta">{{ item.collegeName }} · {{ item.majorCode }} · {{ item.degreeType }} · {{ item.studyMode }}</text>
        <text class="subject-line">{{ (item.examSubjects || []).join(' / ') || '考试科目待补充' }}</text>

        <view class="stat-row">
          <view class="stat-cell">
            <text class="stat-num">{{ displayValue(item.reexamLine) }}</text>
            <text class="stat-label">复试线</text>
          </view>
          <view class="stat-cell">
            <text class="stat-num">{{ displayValue(item.admissionMinScore) }}</text>
            <text class="stat-label">录取最低分</text>
          </view>
          <view class="stat-cell">
            <text class="stat-num">{{ displayValue(item.applicationAdmitRatio, 1) }}</text>
            <text class="stat-label">报录比</text>
          </view>
          <view class="stat-cell">
            <text class="stat-num">{{ displayValue(item.enrollmentCount) }}</text>
            <text class="stat-label">招生人数</text>
          </view>
        </view>

        <view class="card-foot">
          <text class="data-source">{{ item.latestYear ? item.latestYear + ' 年数据' : '暂无年度数据' }} · {{ item.dataSource || '来源待补充' }}</text>
          <text class="compare-toggle" :class="{ active: isCompared(item.id) }" @tap.stop="toggleCompare(item)">
            {{ isCompared(item.id) ? '✓ 已选对比' : '+ 加入对比' }}
          </text>
        </view>
      </view>

      <view v-if="page < totalPages" class="load-more" @tap="loadMore">
        <text>{{ loading ? '加载中…' : '加载更多' }}</text>
      </view>
      <text v-else class="list-end">— 已经到底了 —</text>
    </view>

    <view v-else-if="!loading" class="empty-card">
      <text class="empty-title">没有找到匹配的院校专业</text>
      <text class="empty-desc">试试减少筛选条件，或换一个关键词。</text>
      <text class="empty-link" @tap="resetFilters">清空条件重新找</text>
    </view>

    <view v-if="loading && !items.length" class="loading-block">
      <text>正在加载院校专业…</text>
    </view>
  </view>
</template>

<script>
import {
  getPrograms,
  getProgramFilters,
  getFavorites,
  addFavorite,
  removeFavorite
} from '@/api/school'
import { getCompareIds, toggleCompareId, clearCompareIds, COMPARE_LIMIT } from '@/utils/compare'

const EMPTY_FILTERS = {
  keyword: '',
  province: '',
  schoolTag: '',
  category: '',
  degreeType: '',
  studyMode: '',
  subject: '',
  year: ''
}

export default {
  data() {
    return {
      filters: { ...EMPTY_FILTERS },
      filterDefs: [
        { field: 'province', label: '省份' },
        { field: 'schoolTag', label: '院校层次' },
        { field: 'category', label: '学科门类' },
        { field: 'degreeType', label: '学位类型' },
        { field: 'studyMode', label: '学习方式' },
        { field: 'subject', label: '考试科目' },
        { field: 'year', label: '年份' }
      ],
      filterOptions: {
        provinces: [],
        schoolTags: [],
        categories: [],
        degreeTypes: [],
        studyModes: [],
        subjects: [],
        years: []
      },
      items: [],
      total: 0,
      page: 1,
      size: 6,
      totalPages: 0,
      loading: false,
      loaded: false,
      compareIds: [],
      compareLimit: COMPARE_LIMIT
    }
  },
  computed: {
    hasActiveFilter() {
      return Object.values(this.filters).some((value) => value !== '' && value !== null && value !== undefined)
    },
    pickerRanges() {
      const options = this.filterOptions
      return {
        province: ['不限', ...(options.provinces || [])],
        schoolTag: ['不限', ...(options.schoolTags || [])],
        category: ['不限', ...(options.categories || [])],
        degreeType: ['不限', ...(options.degreeTypes || [])],
        studyMode: ['不限', ...(options.studyModes || [])],
        subject: ['不限', ...(options.subjects || [])],
        year: ['不限', ...(options.years || []).map((year) => String(year))]
      }
    },
    pickerIndexes() {
      const indexes = {}
      this.filterDefs.forEach(({ field }) => {
        const value = this.filters[field] || '不限'
        const index = this.pickerRanges[field].indexOf(value)
        indexes[field] = index < 0 ? 0 : index
      })
      return indexes
    }
  },
  onLoad() {
    this.loadFilterOptions()
    this.loadPrograms(true)
  },
  onShow() {
    this.compareIds = getCompareIds()
    if (this.loaded) {
      this.refreshFavorites()
    }
  },
  onReachBottom() {
    if (!this.loading && this.page < this.totalPages) {
      this.loadMore()
    }
  },
  methods: {
    async loadFilterOptions() {
      try {
        this.filterOptions = await getProgramFilters()
      } catch (e) {
        // 请求层已提示错误，页面保留默认选项
      }
    },
    async loadPrograms(reset) {
      if (this.loading) {
        return
      }
      if (reset) {
        this.page = 1
      }
      this.loading = true
      try {
        const params = this.buildParams()
        params.page = this.page
        params.size = this.size
        const data = await getPrograms(params)
        this.items = reset ? (data.items || []) : this.items.concat(data.items || [])
        this.total = data.total || 0
        this.totalPages = data.totalPages || 0
        this.page = data.page || this.page
        this.loaded = true
      } catch (e) {
        if (reset) {
          this.items = []
        }
      } finally {
        this.loading = false
      }
    },
    buildParams() {
      const params = {}
      Object.keys(this.filters).forEach((key) => {
        const value = this.filters[key]
        if (value !== '' && value !== null && value !== undefined) {
          params[key] = key === 'year' ? Number(value) : String(value).trim()
        }
      })
      return params
    },
    async refreshFavorites() {
      try {
        const favorites = await getFavorites()
        const favoriteIds = new Set((favorites || []).map((item) => Number(item.id)))
        this.items = this.items.map((item) => ({ ...item, favorite: favoriteIds.has(Number(item.id)) }))
      } catch (e) {
        // 收藏状态刷新失败不阻塞列表
      }
    },
    handleSearch() {
      this.loadPrograms(true)
    },
    onPick(field, event) {
      const range = this.pickerRanges[field] || ['不限']
      const picked = range[Number(event.detail.value)] || '不限'
      this.filters[field] = picked === '不限' ? '' : picked
      this.loadPrograms(true)
    },
    resetFilters() {
      this.filters = { ...EMPTY_FILTERS }
      this.loadPrograms(true)
    },
    loadMore() {
      if (this.loading || this.page >= this.totalPages) {
        return
      }
      this.page += 1
      this.loadPrograms(false)
    },
    openDetail(item) {
      uni.navigateTo({ url: `/pages/schools/detail?id=${item.id}` })
    },
    async toggleFavorite(item) {
      try {
        if (item.favorite) {
          await removeFavorite(item.id)
        } else {
          await addFavorite(item.id)
        }
        this.items = this.items.map((row) => (
          Number(row.id) === Number(item.id) ? { ...row, favorite: !item.favorite } : row
        ))
      } catch (e) {
        // 请求层已提示
      }
    },
    isCompared(id) {
      return this.compareIds.some((item) => Number(item) === Number(id))
    },
    toggleCompare(item) {
      const result = toggleCompareId(item.id)
      this.compareIds = result.ids
      if (result.full) {
        uni.showToast({ title: `最多对比 ${COMPARE_LIMIT} 个专业`, icon: 'none' })
      } else {
        uni.showToast({ title: result.added ? '已加入对比' : '已移出对比', icon: 'none' })
      }
    },
    clearCompare() {
      this.compareIds = clearCompareIds()
    },
    goCompare() {
      if (this.compareIds.length < 2) {
        uni.showToast({ title: '请选择至少 2 个专业进行对比', icon: 'none' })
        return
      }
      uni.navigateTo({ url: `/pages/compare/compare?ids=${this.compareIds.join(',')}` })
    },
    displayValue(value, digits) {
      if (value === null || value === undefined || value === '') {
        return '—'
      }
      const number = Number(value)
      if (!Number.isFinite(number)) {
        return String(value)
      }
      return digits ? number.toFixed(digits) : (Number.isInteger(number) ? String(number) : number.toFixed(1))
    }
  }
}
</script>

<style scoped>
.page {
  min-height: 100vh;
  padding: 36rpx 32rpx 70rpx;
  box-sizing: border-box;
  background: #f4f6fb;
}
.page-intro { display: flex; flex-direction: column; padding: 8rpx 4rpx 26rpx; }
.eyebrow { font-size: 22rpx; color: #5d7dfa; font-weight: 600; letter-spacing: 2rpx; }
.page-title { margin-top: 12rpx; font-size: 44rpx; font-weight: 700; color: #172033; }
.page-desc { margin-top: 12rpx; font-size: 24rpx; color: #7c879b; line-height: 1.6; }
.search-card { padding: 26rpx; border-radius: 30rpx; background: #fff; box-shadow: 0 20rpx 50rpx rgba(31, 45, 80, .06); }
.search-row { display: flex; align-items: center; gap: 16rpx; }
.search-box { flex: 1; height: 80rpx; display: flex; align-items: center; padding: 0 22rpx; border-radius: 22rpx; background: #f6f8fc; border: 1rpx solid #eef1f7; }
.search-icon { font-size: 34rpx; color: #8a94a8; margin-right: 10rpx; }
.search-input { flex: 1; height: 76rpx; font-size: 27rpx; color: #172033; }
.search-btn { margin: 0; width: 144rpx; height: 80rpx; line-height: 80rpx; border-radius: 22rpx; padding: 0; font-size: 27rpx; font-weight: 600; color: #fff; background: linear-gradient(135deg, #2f5bea, #5d7dfa); }
.search-btn::after { border: none; }
.filter-grid { display: flex; flex-wrap: wrap; gap: 14rpx; margin-top: 24rpx; }
.filter-picker { width: calc((100% - 28rpx) / 3); }
.filter-pill { height: 64rpx; display: flex; align-items: center; justify-content: space-between; padding: 0 18rpx; border-radius: 18rpx; background: #f7f9fd; border: 1rpx solid #edf0f7; }
.filter-pill.active { background: #eef3ff; border-color: #b9c9ff; }
.filter-value { font-size: 23rpx; color: #556176; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.filter-pill.active .filter-value { color: #2f5bea; font-weight: 600; }
.filter-caret { color: #a2abbb; font-size: 20rpx; margin-left: 8rpx; }
.filter-foot { display: flex; justify-content: space-between; align-items: center; margin-top: 22rpx; }
.result-count { font-size: 23rpx; color: #8a94a8; }
.reset-link { font-size: 23rpx; color: #2f5bea; font-weight: 600; }
.compare-bar { display: flex; align-items: center; margin-top: 22rpx; padding: 20rpx 24rpx; border-radius: 22rpx; background: #172033; color: #fff; }
.compare-bar-text { flex: 1; font-size: 24rpx; }
.compare-bar-clear { font-size: 22rpx; color: rgba(255,255,255,.62); margin-right: 24rpx; }
.compare-bar-go { font-size: 24rpx; font-weight: 600; color: #bcd0ff; }
.result-list { margin-top: 24rpx; }
.program-card { margin-bottom: 22rpx; padding: 28rpx; border-radius: 30rpx; background: #fff; box-shadow: 0 16rpx 40rpx rgba(31, 45, 80, .05); }
.card-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 14rpx; }
.school-wrap { flex: 1; min-width: 0; }
.school-name { display: block; font-size: 31rpx; font-weight: 700; color: #172033; }
.tag-row { display: flex; flex-wrap: wrap; align-items: center; margin-top: 10rpx; gap: 8rpx; }
.school-location { font-size: 22rpx; color: #8a94a8; margin-right: 4rpx; }
.mini-tag { font-size: 20rpx; color: #2f5bea; background: #eef3ff; border-radius: 8rpx; padding: 4rpx 10rpx; }
.fav-btn { flex-shrink: 0; font-size: 23rpx; color: #8a94a8; padding: 6rpx 0 6rpx 12rpx; }
.fav-btn.active { color: #e29a23; font-weight: 600; }
.major-name { display: block; margin-top: 18rpx; font-size: 29rpx; font-weight: 600; color: #24314d; }
.major-meta { display: block; margin-top: 8rpx; font-size: 22rpx; color: #8a94a8; line-height: 1.5; }
.subject-line { display: block; margin-top: 14rpx; padding: 12rpx 16rpx; border-radius: 14rpx; background: #f7f9fd; font-size: 22rpx; color: #5e6b80; line-height: 1.5; }
.stat-row { display: flex; margin-top: 22rpx; padding: 18rpx 0; border-top: 1rpx solid #f0f2f7; border-bottom: 1rpx solid #f0f2f7; }
.stat-cell { flex: 1; display: flex; flex-direction: column; align-items: center; }
.stat-num { font-size: 32rpx; font-weight: 700; color: #172033; line-height: 1.1; }
.stat-label { margin-top: 8rpx; font-size: 20rpx; color: #8a94a8; }
.card-foot { display: flex; align-items: center; justify-content: space-between; margin-top: 18rpx; gap: 14rpx; }
.data-source { flex: 1; font-size: 20rpx; color: #9aa4b5; line-height: 1.4; }
.compare-toggle { flex-shrink: 0; padding: 8rpx 16rpx; border-radius: 999rpx; font-size: 22rpx; color: #2f5bea; background: #eef3ff; }
.compare-toggle.active { color: #fff; background: #2f5bea; }
.load-more { margin: 6rpx 0 20rpx; height: 76rpx; line-height: 76rpx; text-align: center; border-radius: 22rpx; color: #2f5bea; background: #eef3ff; font-size: 25rpx; font-weight: 600; }
.list-end { display: block; margin: 10rpx 0 24rpx; text-align: center; font-size: 21rpx; color: #b0b8c8; }
.empty-card { margin-top: 30rpx; padding: 70rpx 30rpx; display: flex; flex-direction: column; align-items: center; border-radius: 30rpx; background: #fff; }
.empty-title { font-size: 29rpx; font-weight: 600; color: #374151; }
.empty-desc { margin-top: 14rpx; font-size: 23rpx; color: #8a94a8; }
.empty-link { margin-top: 26rpx; font-size: 24rpx; color: #2f5bea; font-weight: 600; }
.loading-block { padding: 60rpx 0; text-align: center; color: #8a94a8; font-size: 24rpx; }
/* #ifdef H5 */
@media (min-width: 768px) {
  .page { max-width: 480px; margin: 0 auto; box-shadow: 0 0 80rpx rgba(31, 45, 80, .06); }
}
/* #endif */
</style>
