<template>
  <view class="page">
    <view class="page-head">
      <view>
        <text class="eyebrow">我的收藏</text>
        <text class="page-title">想去的学校，先存下来</text>
      </view>
      <text class="count-pill">{{ items.length }} 个专业</text>
    </view>

    <view v-if="items.length" class="list">
      <view v-for="item in items" :key="item.id" class="program-card" @tap="openDetail(item)">
        <view class="card-head">
          <view class="school-wrap">
            <text class="school-name">{{ item.schoolName }}</text>
            <text class="school-location">{{ item.province }} · {{ item.city }}</text>
          </view>
          <text class="remove-btn" @tap.stop="removeItem(item)">取消收藏</text>
        </view>
        <text class="major-name">{{ item.majorName }}</text>
        <text class="major-meta">{{ item.collegeName }} · {{ item.majorCode }} · {{ item.degreeType }} · {{ item.studyMode }}</text>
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
      <view v-if="compareIds.length >= 2" class="compare-tip" @tap="goCompare">已选 {{ compareIds.length }} 个专业，去对比 ›</view>
    </view>

    <view v-else-if="!loading" class="empty-card">
      <view class="empty-mark">藏</view>
      <text class="empty-title">还没有收藏的专业</text>
      <text class="empty-desc">去院校库看看，把感兴趣的专业加入收藏。</text>
      <button class="go-btn" @tap="goSchools">去院校库</button>
    </view>

    <view v-if="loading && !items.length" class="loading-block">正在加载收藏…</view>
  </view>
</template>

<script>
import { getFavorites, removeFavorite } from '@/api/school'
import { getCompareIds, toggleCompareId, COMPARE_LIMIT } from '@/utils/compare'

export default {
  data() {
    return {
      items: [],
      loading: true,
      compareIds: []
    }
  },
  onShow() {
    this.compareIds = getCompareIds()
    this.loadFavorites()
  },
  methods: {
    async loadFavorites() {
      this.loading = true
      try {
        this.items = await getFavorites()
      } catch (e) {
        this.items = []
      } finally {
        this.loading = false
      }
    },
    openDetail(item) {
      uni.navigateTo({ url: `/pages/schools/detail?id=${item.id}` })
    },
    async removeItem(item) {
      try {
        await removeFavorite(item.id)
        this.items = this.items.filter((row) => Number(row.id) !== Number(item.id))
        uni.showToast({ title: '已取消收藏', icon: 'none' })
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
    goCompare() {
      if (this.compareIds.length < 2) {
        return
      }
      uni.navigateTo({ url: `/pages/compare/compare?ids=${this.compareIds.join(',')}` })
    },
    goSchools() {
      uni.navigateTo({ url: '/pages/schools/schools' })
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
.page { min-height: 100vh; padding: 38rpx 32rpx 70rpx; box-sizing: border-box; background: #f4f6fb; }
.page-head { display: flex; justify-content: space-between; align-items: flex-start; padding: 4rpx 4rpx 26rpx; }
.eyebrow { display: block; font-size: 22rpx; color: #5d7dfa; font-weight: 600; }
.page-title { display: block; margin-top: 12rpx; font-size: 38rpx; font-weight: 700; color: #172033; line-height: 1.4; }
.count-pill { flex-shrink: 0; margin-top: 4rpx; padding: 8rpx 18rpx; border-radius: 999rpx; background: #eef3ff; color: #2f5bea; font-size: 22rpx; font-weight: 600; }
.program-card { margin-bottom: 22rpx; padding: 28rpx; border-radius: 30rpx; background: #fff; box-shadow: 0 16rpx 40rpx rgba(31, 45, 80, .05); }
.card-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 14rpx; }
.school-wrap { flex: 1; display: flex; flex-direction: column; }
.school-name { font-size: 31rpx; font-weight: 700; color: #172033; }
.school-location { margin-top: 8rpx; font-size: 22rpx; color: #8a94a8; }
.remove-btn { flex-shrink: 0; font-size: 22rpx; color: #d9534f; padding: 6rpx 0 6rpx 12rpx; }
.major-name { display: block; margin-top: 18rpx; font-size: 29rpx; font-weight: 600; color: #24314d; }
.major-meta { display: block; margin-top: 8rpx; font-size: 22rpx; color: #8a94a8; line-height: 1.5; }
.stat-row { display: flex; margin-top: 22rpx; padding: 18rpx 0; border-top: 1rpx solid #f0f2f7; border-bottom: 1rpx solid #f0f2f7; }
.stat-cell { flex: 1; display: flex; flex-direction: column; align-items: center; }
.stat-num { font-size: 32rpx; font-weight: 700; color: #172033; line-height: 1.1; }
.stat-label { margin-top: 8rpx; font-size: 20rpx; color: #8a94a8; }
.card-foot { display: flex; align-items: center; justify-content: space-between; margin-top: 18rpx; gap: 14rpx; }
.data-source { flex: 1; font-size: 20rpx; color: #9aa4b5; line-height: 1.4; }
.compare-toggle { flex-shrink: 0; padding: 8rpx 16rpx; border-radius: 999rpx; font-size: 22rpx; color: #2f5bea; background: #eef3ff; }
.compare-toggle.active { color: #fff; background: #2f5bea; }
.compare-tip { margin: 4rpx 0 20rpx; padding: 24rpx; border-radius: 22rpx; text-align: center; background: #172033; color: #bcd0ff; font-size: 25rpx; font-weight: 600; }
.empty-card { margin-top: 14rpx; padding: 90rpx 32rpx; display: flex; flex-direction: column; align-items: center; border-radius: 30rpx; background: #fff; }
.empty-mark { width: 100rpx; height: 100rpx; line-height: 100rpx; text-align: center; border-radius: 30rpx; background: #fff6e8; color: #d88a1f; font-size: 44rpx; font-weight: 700; }
.empty-title { margin-top: 26rpx; font-size: 30rpx; font-weight: 600; color: #24314d; }
.empty-desc { margin-top: 12rpx; text-align: center; font-size: 23rpx; color: #8a94a8; line-height: 1.7; }
.go-btn { width: 100%; margin-top: 34rpx; height: 84rpx; line-height: 84rpx; border-radius: 22rpx; padding: 0; border: none; color: #fff; font-size: 27rpx; font-weight: 600; background: linear-gradient(135deg, #2f5bea, #5d7dfa); }
.go-btn::after { border: none; }
.loading-block { padding-top: 100rpx; text-align: center; color: #8a94a8; font-size: 24rpx; }
/* #ifdef H5 */
@media (min-width: 768px) {
  .page { max-width: 480px; margin: 0 auto; box-shadow: 0 0 80rpx rgba(31, 45, 80, .06); }
}
/* #endif */
</style>
