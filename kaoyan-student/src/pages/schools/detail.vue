<template>
  <view class="page">
    <view v-if="program" class="content">
      <view class="hero">
        <view class="tag-row">
          <text v-for="tag in program.school.tags || []" :key="tag" class="hero-tag">{{ tag }}</text>
          <text class="hero-location">{{ program.school.province }} · {{ program.school.city }}</text>
        </view>
        <text class="school-name">{{ program.school.name }}</text>
        <text class="major-name">{{ program.majorName }}</text>
        <view class="hero-meta">
          <text class="meta-chip">{{ program.degreeType }}</text>
          <text class="meta-chip">{{ program.studyMode }}</text>
          <text class="meta-chip">{{ program.majorCode }}</text>
        </view>
        <view class="hero-actions">
          <button class="hero-btn ghost" :class="{ active: program.favorite }" @tap="toggleFavorite">
            {{ program.favorite ? '★ 已收藏' : '☆ 收藏' }}
          </button>
          <button class="hero-btn" :class="{ active: compared }" @tap="toggleCompare">
            {{ compared ? '✓ 已选对比' : '+ 加入对比' }}
          </button>
        </view>
      </view>

      <view class="source-card">
        <view class="source-head">
          <view class="source-mark">源</view>
          <view class="source-info">
            <text class="source-title">{{ program.sourceName || '数据来源待补充' }}</text>
            <text class="source-sub">数据说明：{{ program.dataNote || '暂无说明' }}</text>
          </view>
        </view>
        <view v-if="program.sourceUrl" class="source-link-row">
          <text class="source-url">{{ program.sourceUrl }}</text>
          <text class="copy-link" @tap="copySourceUrl">复制链接</text>
        </view>
        <text class="updated-at">最近更新：{{ formatDateTime(program.updatedAt) || '—' }}</text>
        <text class="source-warning">数据仅作择校参考。年份、统计口径及缺失项请以来源平台和招生单位正式公告为准。</text>
      </view>

      <view class="card">
        <text class="block-title">专业基本信息</text>
        <view class="info-grid">
          <view v-for="row in basicInfo" :key="row.label" class="info-item" :class="{ wide: row.wide }">
            <text class="info-label">{{ row.label }}</text>
            <text class="info-value">{{ row.value || '—' }}</text>
          </view>
        </view>
        <view class="section-line">
          <text class="sub-title">考试科目</text>
          <view class="subject-chips">
            <text v-for="subject in program.examSubjects || []" :key="subject" class="subject-chip">{{ subject }}</text>
            <text v-if="!(program.examSubjects || []).length" class="muted">暂无数据</text>
          </view>
        </view>
        <view class="section-line">
          <text class="sub-title">参考书目</text>
          <view v-if="(program.referenceBooks || []).length" class="book-list">
            <text v-for="(book, index) in program.referenceBooks" :key="index" class="book-item">{{ index + 1 }}. {{ book }}</text>
          </view>
          <text v-else class="muted">暂无参考书目</text>
        </view>
      </view>

      <view class="card">
        <view class="card-head">
          <view>
            <text class="block-title">历年趋势</text>
            <text class="block-sub">按年份查看历年数据变化</text>
          </view>
          <text class="year-count">{{ program.stats.length }} 年数据</text>
        </view>
        <view class="metric-tabs">
          <text
            v-for="metric in metrics"
            :key="metric.key"
            class="metric-tab"
            :class="{ active: activeMetric === metric.key }"
            @tap="activeMetric = metric.key"
          >{{ metric.label }}</text>
        </view>
        <view v-if="hasChartData" class="chart-area">
          <view class="bar-chart">
            <view v-for="row in chartValues" :key="row.year" class="bar-column">
              <text class="bar-value">{{ row.text }}</text>
              <view class="bar-track">
                <view class="bar-fill" :style="{ height: row.height + '%', background: activeMetricInfo.color }"></view>
              </view>
              <text class="bar-year">{{ row.year }}</text>
            </view>
          </view>
          <text class="chart-note">{{ activeMetricInfo.note }}</text>
        </view>
        <view v-else class="chart-empty">
          <text>该指标暂无可用数据</text>
        </view>
      </view>

      <view class="card">
        <text class="block-title">历年招生录取数据</text>
        <view v-for="stat in yearStats" :key="stat.year" class="year-card">
          <view class="year-head">
            <text class="year-title">{{ stat.year }} 年</text>
            <text class="year-source">{{ stat.sourceName || program.sourceName || '来源待补充' }}</text>
          </view>
          <view class="year-stats">
            <view class="year-stat">
              <text class="year-num">{{ displayValue(stat.reexamLine) }}</text>
              <text class="year-label">复试线</text>
            </view>
            <view class="year-stat">
              <text class="year-num">{{ displayValue(stat.admissionMinScore) }}</text>
              <text class="year-label">录取最低</text>
            </view>
            <view class="year-stat">
              <text class="year-num">{{ displayValue(stat.admissionAvgScore) }}</text>
              <text class="year-label">录取平均</text>
            </view>
            <view class="year-stat">
              <text class="year-num">{{ displayValue(stat.enrollmentCount) }}</text>
              <text class="year-label">招生人数</text>
            </view>
            <view class="year-stat">
              <text class="year-num">{{ displayValue(stat.recommendedExemptCount) }}</text>
              <text class="year-label">推免人数</text>
            </view>
            <view class="year-stat">
              <text class="year-num">{{ displayValue(stat.applicationAdmitRatio, 2) }}</text>
              <text class="year-label">报录比</text>
            </view>
          </view>
          <text v-if="stat.note" class="year-note">{{ stat.note }}</text>
        </view>
        <text v-if="!program.stats.length" class="muted">暂无历年数据</text>
      </view>

      <view class="footnote">数据来自 {{ program.sourceName || '已标注来源' }} · 如有更新以招生单位公告为准</view>
    </view>

    <view v-else-if="!loading" class="empty-card">
      <text class="empty-title">没有找到这个专业</text>
      <text class="empty-link" @tap="goBack">返回院校库</text>
    </view>

    <view v-if="loading" class="loading-block">正在加载专业详情…</view>
  </view>
</template>

<script>
import { getProgramDetail, addFavorite, removeFavorite } from '@/api/school'
import { getCompareIds, toggleCompareId, COMPARE_LIMIT } from '@/utils/compare'
import { formatDateTime } from '@/utils/format'

export default {
  data() {
    return {
      programId: null,
      program: null,
      loading: true,
      comparedIds: [],
      activeMetric: 'reexamLine',
      metrics: [
        { key: 'reexamLine', label: '复试线', unit: '分', color: '#2f5bea', note: '展示历年复试分数线；缺失年份显示“—”。' },
        { key: 'admissionMinScore', label: '录取最低分', unit: '分', color: '#1f9d75', note: '展示历年录取最低分；不同年份难度不同，请结合多项指标判断。' },
        { key: 'admissionAvgScore', label: '录取平均分', unit: '分', color: '#7a5af8', note: '展示历年录取平均分；缺少数值时不做推测。' },
        { key: 'applicationAdmitRatio', label: '报录比', unit: '', color: '#d88a1f', note: '报录比 = 报考人数 / 录取人数，数值仅供参考。' },
        { key: 'enrollmentCount', label: '招生人数', unit: '人', color: '#2f5bea', note: '展示历年招生人数，含推免与否以来源说明为准。' }
      ]
    }
  },
  computed: {
    activeMetricInfo() {
      return this.metrics.find((metric) => metric.key === this.activeMetric) || this.metrics[0]
    },
    basicInfo() {
      const p = this.program || {}
      return [
        { label: '学院', value: p.collegeName },
        { label: '专业代码', value: p.majorCode },
        { label: '学科门类', value: p.category },
        { label: '学位类型', value: p.degreeType },
        { label: '学习方式', value: p.studyMode },
        { label: '学制', value: p.duration },
        { label: '学费', value: p.tuition },
        { label: '校区', value: p.campus },
        { label: '院校类型', value: p.school && p.school.schoolType, wide: true }
      ]
    },
    compared() {
      return this.comparedIds.some((id) => Number(id) === Number(this.programId))
    },
    yearStats() {
      return [...((this.program && this.program.stats) || [])].reverse()
    },
    chartValues() {
      const info = this.activeMetricInfo
      const stats = (this.program && this.program.stats) || []
      const raw = stats.map((stat) => stat[info.key]).filter((value) => value !== null && value !== undefined && value !== '')
      const numeric = raw.map(Number).filter(Number.isFinite)
      const max = numeric.length ? Math.max(...numeric) : 0
      return stats.map((stat) => {
        const value = stat[info.key]
        const hasValue = value !== null && value !== undefined && value !== '' && Number.isFinite(Number(value))
        return {
          year: stat.year,
          valid: hasValue,
          text: hasValue ? (Number.isInteger(Number(value)) ? String(value) : Number(value).toFixed(2)) : '—',
          height: hasValue && max > 0 ? Math.max(5, Math.round((Number(value) / max) * 100)) : 2
        }
      })
    },
    hasChartData() {
      return this.chartValues.some((row) => row.valid)
    }
  },
  onLoad(options) {
    this.programId = Number(options.id)
    if (!this.programId) {
      this.loading = false
      return
    }
    this.loadProgram()
  },
  onShow() {
    this.comparedIds = getCompareIds()
  },
  methods: {
    formatDateTime,
    async loadProgram() {
      this.loading = true
      try {
        this.program = await getProgramDetail(this.programId)
      } catch (e) {
        this.program = null
      } finally {
        this.loading = false
      }
    },
    async toggleFavorite() {
      if (!this.program) {
        return
      }
      try {
        if (this.program.favorite) {
          await removeFavorite(this.program.id)
        } else {
          await addFavorite(this.program.id)
        }
        this.program = { ...this.program, favorite: !this.program.favorite }
      } catch (e) {
        // 请求层已提示
      }
    },
    toggleCompare() {
      const result = toggleCompareId(this.programId)
      this.comparedIds = result.ids
      if (result.full) {
        uni.showToast({ title: `最多对比 ${COMPARE_LIMIT} 个专业`, icon: 'none' })
      } else {
        uni.showToast({ title: result.added ? '已加入对比' : '已移出对比', icon: 'none' })
      }
    },
    copySourceUrl() {
      if (!this.program || !this.program.sourceUrl) {
        return
      }
      uni.setClipboardData({
        data: this.program.sourceUrl,
        success: () => uni.showToast({ title: '已复制来源链接', icon: 'none' })
      })
    },
    goBack() {
      uni.navigateBack({
        fail: () => uni.redirectTo({ url: '/pages/schools/schools' })
      })
    },
    displayValue(value, digits) {
      if (value === null || value === undefined || value === '') {
        return '—'
      }
      const number = Number(value)
      if (!Number.isFinite(number)) {
        return String(value)
      }
      if (digits) {
        return number.toFixed(digits)
      }
      return Number.isInteger(number) ? String(number) : number.toFixed(1)
    }
  }
}
</script>

<style scoped>
.page { min-height: 100vh; padding: 32rpx 32rpx 70rpx; box-sizing: border-box; background: #f4f6fb; }
.hero { padding: 32rpx; border-radius: 32rpx; color: #fff; background: linear-gradient(135deg, #2f5bea 0%, #6a8dff 100%); box-shadow: 0 24rpx 50rpx rgba(47, 91, 234, .22); }
.tag-row { display: flex; flex-wrap: wrap; align-items: center; gap: 10rpx; }
.hero-tag { padding: 4rpx 14rpx; border-radius: 999rpx; font-size: 21rpx; background: rgba(255, 255, 255, .18); }
.hero-location { margin-left: 4rpx; font-size: 22rpx; color: rgba(255, 255, 255, .76); }
.school-name { display: block; margin-top: 20rpx; font-size: 40rpx; font-weight: 700; line-height: 1.3; }
.major-name { display: block; margin-top: 8rpx; font-size: 29rpx; color: rgba(255, 255, 255, .9); }
.hero-meta { display: flex; flex-wrap: wrap; gap: 12rpx; margin-top: 18rpx; }
.meta-chip { padding: 6rpx 14rpx; border-radius: 999rpx; font-size: 21rpx; background: rgba(255, 255, 255, .14); }
.hero-actions { display: flex; gap: 16rpx; margin-top: 28rpx; }
.hero-btn { margin: 0; flex: 1; height: 72rpx; line-height: 72rpx; border-radius: 20rpx; padding: 0; font-size: 25rpx; color: #2f5bea; background: #fff; }
.hero-btn::after { border: none; }
.hero-btn.ghost { color: #fff; background: rgba(255, 255, 255, .16); border: 1rpx solid rgba(255, 255, 255, .34); }
.hero-btn.ghost.active { color: #ffe9b8; background: rgba(255, 255, 255, .22); }
.hero-btn.active { color: #fff; background: rgba(23, 32, 51, .72); }
.source-card { margin-top: 22rpx; padding: 24rpx; border-radius: 26rpx; background: #fff7ea; border: 1rpx solid #f7e6c8; }
.source-head { display: flex; gap: 16rpx; align-items: flex-start; }
.source-mark { width: 56rpx; height: 56rpx; flex-shrink: 0; border-radius: 18rpx; line-height: 56rpx; text-align: center; font-size: 26rpx; font-weight: 700; color: #b47716; background: #ffefd2; }
.source-info { flex: 1; display: flex; flex-direction: column; }
.source-title { font-size: 26rpx; font-weight: 600; color: #7b5316; line-height: 1.4; }
.source-sub { margin-top: 8rpx; font-size: 22rpx; color: #9a743a; line-height: 1.6; }
.source-link-row { display: flex; align-items: flex-start; gap: 12rpx; margin-top: 16rpx; padding-top: 16rpx; border-top: 1rpx dashed #efd9b3; }
.source-url { flex: 1; font-size: 20rpx; color: #9a743a; word-break: break-all; line-height: 1.5; }
.copy-link { flex-shrink: 0; font-size: 22rpx; color: #b47716; font-weight: 600; }
.updated-at { display: block; margin-top: 14rpx; font-size: 21rpx; color: #b08e57; }
.source-warning { display: block; margin-top: 10rpx; font-size: 21rpx; color: #b08e57; line-height: 1.6; }
.card { margin-top: 22rpx; padding: 28rpx; border-radius: 30rpx; background: #fff; box-shadow: 0 16rpx 40rpx rgba(31, 45, 80, .05); }
.block-title { display: block; font-size: 30rpx; font-weight: 700; color: #172033; }
.block-sub { display: block; margin-top: 6rpx; font-size: 22rpx; color: #8a94a8; }
.card-head { display: flex; justify-content: space-between; align-items: flex-start; }
.year-count { padding: 6rpx 14rpx; border-radius: 999rpx; font-size: 21rpx; color: #2f5bea; background: #eef3ff; }
.info-grid { display: flex; flex-wrap: wrap; margin-top: 22rpx; border-top: 1rpx solid #f0f2f7; padding-top: 18rpx; }
.info-item { width: 50%; display: flex; flex-direction: column; padding: 12rpx 0; box-sizing: border-box; }
.info-item.wide { width: 100%; }
.info-label { font-size: 21rpx; color: #8a94a8; }
.info-value { margin-top: 8rpx; font-size: 25rpx; color: #24314d; font-weight: 600; line-height: 1.5; }
.section-line { margin-top: 22rpx; padding-top: 20rpx; border-top: 1rpx solid #f0f2f7; }
.sub-title { display: block; font-size: 24rpx; color: #556176; font-weight: 600; }
.subject-chips { display: flex; flex-wrap: wrap; gap: 10rpx; margin-top: 14rpx; }
.subject-chip { padding: 8rpx 16rpx; border-radius: 14rpx; font-size: 23rpx; color: #2f5bea; background: #eef3ff; }
.book-list { margin-top: 12rpx; display: flex; flex-direction: column; gap: 8rpx; }
.book-item { font-size: 23rpx; color: #556176; line-height: 1.65; }
.muted { font-size: 23rpx; color: #9aa4b5; margin-top: 12rpx; display: block; }
.metric-tabs { display: flex; flex-wrap: wrap; gap: 10rpx; margin-top: 22rpx; }
.metric-tab { padding: 10rpx 18rpx; border-radius: 999rpx; font-size: 22rpx; color: #7c879b; background: #f6f8fc; }
.metric-tab.active { color: #fff; background: #2f5bea; font-weight: 600; }
.chart-area { margin-top: 20rpx; }
.bar-chart { display: flex; align-items: flex-end; min-height: 250rpx; padding: 10rpx 4rpx 0; }
.bar-column { flex: 1; min-width: 0; display: flex; flex-direction: column; align-items: center; }
.bar-value { height: 30rpx; font-size: 20rpx; color: #556176; white-space: nowrap; }
.bar-track { width: 46rpx; height: 170rpx; display: flex; align-items: flex-end; justify-content: center; background: #f6f8fc; border-radius: 16rpx; overflow: hidden; }
.bar-fill { width: 100%; border-radius: 16rpx 16rpx 0 0; }
.bar-year { margin-top: 10rpx; font-size: 21rpx; color: #8a94a8; }
.chart-note { display: block; margin-top: 14rpx; font-size: 20rpx; color: #9aa4b5; line-height: 1.5; }
.chart-empty { padding: 50rpx 0 20rpx; text-align: center; color: #9aa4b5; font-size: 23rpx; }
.year-card { margin-top: 20rpx; padding: 22rpx; border-radius: 22rpx; background: #f8faff; border: 1rpx solid #edf1fb; }
.year-head { display: flex; align-items: center; justify-content: space-between; gap: 16rpx; }
.year-title { font-size: 28rpx; font-weight: 700; color: #2f5bea; }
.year-source { font-size: 20rpx; color: #8a94a8; text-align: right; }
.year-stats { display: flex; flex-wrap: wrap; margin-top: 16rpx; }
.year-stat { width: 33.333%; display: flex; flex-direction: column; align-items: flex-start; padding: 8rpx 0; }
.year-num { font-size: 27rpx; font-weight: 600; color: #24314d; }
.year-label { margin-top: 4rpx; font-size: 20rpx; color: #8a94a8; }
.year-note { display: block; margin-top: 10rpx; font-size: 21rpx; color: #8a94a8; line-height: 1.5; }
.footnote { margin-top: 26rpx; text-align: center; font-size: 20rpx; color: #a6afbd; line-height: 1.6; }
.empty-card { padding-top: 120rpx; text-align: center; }
.empty-title { font-size: 30rpx; font-weight: 600; color: #374151; }
.empty-link { display: block; margin-top: 24rpx; font-size: 25rpx; color: #2f5bea; }
.loading-block { padding-top: 100rpx; text-align: center; font-size: 24rpx; color: #8a94a8; }
/* #ifdef H5 */
@media (min-width: 768px) {
  .page { max-width: 480px; margin: 0 auto; box-shadow: 0 0 80rpx rgba(31, 45, 80, .06); }
}
/* #endif */
</style>
