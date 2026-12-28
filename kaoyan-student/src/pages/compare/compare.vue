<template>
  <view class="page">
    <view class="page-head">
      <text class="eyebrow">院校专业对比</text>
      <text class="page-title">把目标放在一起看</text>
      <text class="page-desc">最多同时对比 4 个专业。横向滑动查看全部字段。</text>
    </view>

    <view v-if="programs.length >= 2" class="compare-card">
      <view class="compare-top">
        <text class="compare-count">正在对比 {{ programs.length }} 个专业</text>
        <text class="go-schools" @tap="goSchools">继续选专业 +</text>
      </view>
      <scroll-view scroll-x class="table-scroll" :show-scrollbar="true">
        <view class="compare-table">
          <view class="table-row table-head">
            <view class="field-cell head-label">对比项</view>
            <view v-for="program in programs" :key="program.id" class="data-cell head-cell">
              <text class="head-school">{{ program.school.name }}</text>
              <text class="head-major">{{ program.majorName }}</text>
              <text class="remove-link" @tap="removeProgram(program.id)">移除</text>
            </view>
          </view>
          <view v-for="row in rows" :key="row.label" class="table-row">
            <view class="field-cell">{{ row.label }}</view>
            <view v-for="(value, index) in row.values" :key="index" class="data-cell" :class="{ emphasized: row.emphasized }">{{ value }}</view>
          </view>
        </view>
      </scroll-view>
      <text class="compare-note">注：对比表中“复试线、录取最低/平均分、报录比、招生人数”取各专业最近一年数据；完整历年趋势请进入专业详情查看。</text>
    </view>

    <view v-else-if="!loading" class="empty-card">
      <view class="empty-mark">比</view>
      <text class="empty-title">至少选择 2 个专业才能对比</text>
      <text class="empty-desc">在院校库的专业卡片上点“加入对比”，再回来这里。</text>
      <button class="go-btn" @tap="goSchools">去院校库选专业</button>
      <text v-if="ids.length === 1" class="selected-tip">当前已选 {{ ids.length }} 个专业</text>
    </view>

    <view v-if="loading" class="loading-block">正在整理对比数据…</view>
  </view>
</template>

<script>
import { comparePrograms } from '@/api/school'
import { getCompareIds, saveCompareIds } from '@/utils/compare'

export default {
  data() {
    return {
      ids: [],
      programs: [],
      loading: true
    }
  },
  computed: {
    rows() {
      const list = this.programs || []
      const latest = (program) => {
        const stats = program.stats || []
        return stats.length ? stats[stats.length - 1] : {}
      }
      const join = (program, field, sep) => {
        const value = program[field]
        return Array.isArray(value) && value.length ? value.join(sep) : '—'
      }
      const valueOrDash = (value, digits) => {
        if (value === null || value === undefined || value === '') {
          return '—'
        }
        const number = Number(value)
        if (!Number.isFinite(number)) {
          return String(value)
        }
        return digits ? number.toFixed(digits) : (Number.isInteger(number) ? String(number) : number.toFixed(1))
      }
      return [
        { label: '院校层次', values: list.map((p) => join({ value: (p.school && p.school.tags) || [] }, 'value', ' / ')) },
        { label: '所在地区', values: list.map((p) => `${p.school.province} · ${p.school.city}`) },
        { label: '学院', values: list.map((p) => p.collegeName || '—') },
        { label: '专业代码', values: list.map((p) => p.majorCode || '—') },
        { label: '学科门类', values: list.map((p) => p.category || '—') },
        { label: '学位类型', values: list.map((p) => p.degreeType || '—') },
        { label: '学习方式', values: list.map((p) => p.studyMode || '—') },
        { label: '考试科目', values: list.map((p) => join(p, 'examSubjects', '；')) },
        { label: '最新数据年份', values: list.map((p) => { const s = latest(p); return s.year ? String(s.year) : '—' }) },
        { label: '复试线', values: list.map((p) => valueOrDash(latest(p).reexamLine)), emphasized: true },
        { label: '录取最低分', values: list.map((p) => valueOrDash(latest(p).admissionMinScore)), emphasized: true },
        { label: '录取平均分', values: list.map((p) => valueOrDash(latest(p).admissionAvgScore)) },
        { label: '报录比', values: list.map((p) => valueOrDash(latest(p).applicationAdmitRatio, 2)), emphasized: true },
        { label: '招生人数', values: list.map((p) => valueOrDash(latest(p).enrollmentCount)) },
        { label: '推免人数', values: list.map((p) => valueOrDash(latest(p).recommendedExemptCount)) },
        { label: '学制', values: list.map((p) => p.duration || '—') },
        { label: '学费', values: list.map((p) => p.tuition || '—') },
        { label: '校区', values: list.map((p) => p.campus || '—') },
        { label: '数据来源', values: list.map((p) => { const s = latest(p); return s.sourceName || p.sourceName || '—' }) }
      ]
    }
  },
  onLoad(options) {
    const source = options && options.ids ? options.ids : getCompareIds().join(',')
    this.ids = String(source || '').split(',').map((item) => Number(item)).filter((item) => Number.isFinite(item) && item > 0)
    this.loadCompare()
  },
  methods: {
    async loadCompare() {
      if (this.ids.length < 2) {
        this.programs = []
        this.loading = false
        return
      }
      this.loading = true
      try {
        this.programs = await comparePrograms(this.ids.slice(0, 4))
      } catch (e) {
        this.programs = []
      } finally {
        this.loading = false
      }
    },
    async removeProgram(id) {
      this.ids = saveCompareIds(this.ids.filter((item) => Number(item) !== Number(id)))
      if (this.ids.length < 2) {
        this.programs = []
        return
      }
      await this.loadCompare()
    },
    goSchools() {
      uni.navigateTo({ url: '/pages/schools/schools' })
    }
  }
}
</script>

<style scoped>
.page { min-height: 100vh; padding: 34rpx 32rpx 70rpx; box-sizing: border-box; background: #f4f6fb; }
.page-head { display: flex; flex-direction: column; padding: 8rpx 4rpx 24rpx; }
.eyebrow { font-size: 22rpx; color: #5d7dfa; font-weight: 600; letter-spacing: 2rpx; }
.page-title { margin-top: 12rpx; font-size: 42rpx; font-weight: 700; color: #172033; }
.page-desc { margin-top: 10rpx; font-size: 23rpx; color: #7c879b; line-height: 1.6; }
.compare-card { padding: 24rpx; border-radius: 30rpx; background: #fff; box-shadow: 0 20rpx 50rpx rgba(31, 45, 80, .06); }
.compare-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 18rpx; }
.compare-count { font-size: 26rpx; font-weight: 600; color: #24314d; }
.go-schools { font-size: 23rpx; color: #2f5bea; font-weight: 600; }
.table-scroll { width: 100%; }
.compare-table { display: inline-block; min-width: 100%; border: 1rpx solid #edf1fb; border-radius: 20rpx; overflow: hidden; background: #fff; }
.table-row { display: flex; align-items: stretch; border-bottom: 1rpx solid #edf1fb; }
.table-row:last-child { border-bottom: none; }
.field-cell { width: 170rpx; flex-shrink: 0; padding: 18rpx 14rpx; box-sizing: border-box; font-size: 22rpx; color: #7c879b; background: #f8faff; display: flex; align-items: center; line-height: 1.4; }
.head-label { color: #2f5bea; font-weight: 600; }
.data-cell { width: 252rpx; flex-shrink: 0; padding: 18rpx 16rpx; box-sizing: border-box; font-size: 23rpx; color: #24314d; line-height: 1.6; word-break: break-all; border-left: 1rpx solid #edf1fb; display: flex; align-items: center; }
.data-cell.emphasized { color: #2f5bea; font-weight: 600; }
.head-cell { flex-direction: column; align-items: flex-start; justify-content: center; background: #f4f7ff; }
.head-school { font-size: 25rpx; font-weight: 700; color: #172033; line-height: 1.4; }
.head-major { margin-top: 8rpx; font-size: 22rpx; color: #5f6e86; line-height: 1.4; }
.remove-link { margin-top: 12rpx; font-size: 21rpx; color: #d9534f; }
.compare-note { display: block; margin-top: 18rpx; font-size: 20rpx; color: #9aa4b5; line-height: 1.6; }
.empty-card { margin-top: 20rpx; padding: 80rpx 32rpx; display: flex; flex-direction: column; align-items: center; border-radius: 30rpx; background: #fff; }
.empty-mark { width: 100rpx; height: 100rpx; line-height: 100rpx; text-align: center; border-radius: 30rpx; background: #eef3ff; color: #2f5bea; font-size: 44rpx; font-weight: 700; }
.empty-title { margin-top: 26rpx; font-size: 30rpx; font-weight: 600; color: #24314d; }
.empty-desc { margin-top: 12rpx; text-align: center; font-size: 23rpx; color: #8a94a8; line-height: 1.7; }
.go-btn { width: 100%; margin-top: 34rpx; height: 84rpx; line-height: 84rpx; border-radius: 22rpx; padding: 0; border: none; color: #fff; font-size: 27rpx; font-weight: 600; background: linear-gradient(135deg, #2f5bea, #5d7dfa); }
.go-btn::after { border: none; }
.selected-tip { margin-top: 18rpx; font-size: 22rpx; color: #8a94a8; }
.loading-block { padding-top: 100rpx; text-align: center; color: #8a94a8; font-size: 24rpx; }
/* #ifdef H5 */
@media (min-width: 768px) {
  .page { max-width: 480px; margin: 0 auto; box-shadow: 0 0 80rpx rgba(31, 45, 80, .06); }
}
/* #endif */
</style>
