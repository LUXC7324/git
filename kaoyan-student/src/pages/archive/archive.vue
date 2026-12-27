<template>
  <view class="page">
    <view class="summary-card">
      <view class="summary-top">
        <view class="summary-copy">
          <text class="eyebrow">考研档案</text>
          <text class="summary-title">{{ completenessMessage }}</text>
        </view>
        <text class="percent">{{ overview.profileCompleteness }}%</text>
      </view>
      <view class="progress-track">
        <view class="progress-fill" :style="{ width: overview.profileCompleteness + '%' }"></view>
      </view>
      <view class="summary-foot">
        <text>已填写 {{ completedFields }}/10 项</text>
        <text v-if="profileUpdatedAt">更新于 {{ profileUpdatedAt }}</text>
      </view>
    </view>

    <view class="tip-strip">
      <text class="tip-dot">●</text>
      <text class="tip-text">档案是择校推荐与学习计划的数据依据，可随时修改并保存</text>
    </view>

    <view class="card">
      <view class="card-head">
        <text class="card-title">本科背景与备考基础</text>
        <text class="card-sub">请按实际情况填写，未确定的内容可以留空</text>
      </view>

      <view class="field">
        <text class="label">本科院校</text>
        <view class="input-wrap">
          <input v-model="form.undergraduateSchool" class="input" maxlength="100" placeholder="如：某某大学" placeholder-style="color: #b9c1d1" />
        </view>
      </view>

      <view class="field">
        <text class="label">本科专业</text>
        <view class="input-wrap">
          <input v-model="form.undergraduateMajor" class="input" maxlength="100" placeholder="如：软件工程" placeholder-style="color: #b9c1d1" />
        </view>
      </view>

      <view class="row">
        <view class="field half">
          <text class="label">GPA（0–5）</text>
          <view class="input-wrap">
            <input v-model="form.gpa" class="input" type="digit" maxlength="4" placeholder="如：3.6" placeholder-style="color: #b9c1d1" />
          </view>
        </view>
        <view class="field half">
          <text class="label">英语水平</text>
          <view class="input-wrap picker-wrap">
            <picker :range="englishOptions" :value="englishIndex" @change="onEnglishChange">
              <view class="picker-display" :class="{ placeholder: !form.englishLevel }">{{ englishDisplay }}</view>
            </picker>
          </view>
        </view>
      </view>

      <view class="row">
        <view class="field half">
          <text class="label">数学基础</text>
          <view class="input-wrap picker-wrap">
            <picker :range="mathOptions" :value="mathIndex" @change="onMathChange">
              <view class="picker-display" :class="{ placeholder: !form.mathLevel }">{{ mathDisplay }}</view>
            </picker>
          </view>
        </view>
        <view class="field half">
          <text class="label">每日学习时长</text>
          <view class="input-wrap unit-wrap">
            <input v-model="form.dailyStudyMinutes" class="input" type="number" maxlength="4" placeholder="如：240" placeholder-style="color: #b9c1d1" />
            <text class="unit">分钟</text>
          </view>
        </view>
      </view>

      <view class="field">
        <text class="label">目标专业</text>
        <view class="input-wrap">
          <input v-model="form.targetMajor" class="input" maxlength="100" placeholder="如：计算机科学与技术" placeholder-style="color: #b9c1d1" />
        </view>
      </view>

      <view class="field">
        <text class="label">目标地区</text>
        <view class="input-wrap">
          <input v-model="form.targetRegion" class="input" maxlength="100" placeholder="如：北京、上海、江苏" placeholder-style="color: #b9c1d1" />
        </view>
      </view>

      <view class="field">
        <text class="label">备考开始日期</text>
        <view class="input-wrap picker-wrap">
          <picker mode="date" :value="form.prepStartDate || defaultDate" start="2024-01-01" end="2036-12-31" @change="onDateChange">
            <view class="picker-display" :class="{ placeholder: !form.prepStartDate }">{{ form.prepStartDate || '请选择日期' }}</view>
          </picker>
        </view>
      </view>

      <view class="switch-row">
        <view class="switch-copy">
          <text class="switch-title">是否跨考</text>
          <text class="switch-sub">跨专业或跨学科报考时打开</text>
        </view>
        <switch :checked="form.crossMajor" color="#2f5bea" @change="onCrossChange" />
      </view>
    </view>

    <button class="primary-btn" :loading="saving" :disabled="saving" @tap="save">
      {{ saving ? '保存中...' : '保存档案' }}
    </button>

    <view class="goal-card" @tap="goGoal">
      <view class="goal-icon">标</view>
      <view class="goal-main">
        <view class="goal-head">
          <text class="goal-title">择校目标</text>
          <text class="goal-percent">目标完整度 {{ overview.goalCompleteness }}%</text>
        </view>
        <text class="goal-desc">{{ goalDescription }}</text>
        <text v-if="goalMeta" class="goal-meta">{{ goalMeta }}</text>
      </view>
      <text class="goal-arrow">›</text>
    </view>

    <text class="footer">考研择校助手 · 我的档案</text>
  </view>
</template>

<script>
import { getArchive, saveExamProfile } from '@/api/archive'
import { getToken } from '@/utils/auth'
import { formatDateTime } from '@/utils/format'

function emptyForm() {
  return {
    undergraduateSchool: '',
    undergraduateMajor: '',
    gpa: '',
    englishLevel: null,
    mathLevel: null,
    targetMajor: '',
    targetRegion: '',
    prepStartDate: '',
    dailyStudyMinutes: '',
    crossMajor: false
  }
}

export default {
  data() {
    return {
      overview: {
        profile: {},
        currentGoal: null,
        goalHistory: [],
        profileCompleteness: 0,
        goalCompleteness: 0
      },
      form: emptyForm(),
      saving: false,
      englishOptions: ['请选择', '未过四级', '四级', '六级', '雅思/托福等'],
      mathOptions: ['请选择', '薄弱', '一般', '扎实']
    }
  },
  computed: {
    completedFields() {
      return Math.round((this.overview.profileCompleteness || 0) / 10)
    },
    completenessMessage() {
      const value = this.overview.profileCompleteness || 0
      if (value >= 100) {
        return '档案已完整，可以设置择校目标了'
      }
      if (value <= 0) {
        return '先完善档案，择校推荐会更准确'
      }
      return '档案完善中，继续补充本科背景与备考基础'
    },
    profileUpdatedAt() {
      return formatDateTime(this.overview.profile && this.overview.profile.updatedAt)
    },
    englishIndex() {
      const index = this.englishOptions.indexOf(this.form.englishLevel)
      return index > 0 ? index : 0
    },
    englishDisplay() {
      return this.form.englishLevel || '请选择'
    },
    mathIndex() {
      const index = this.mathOptions.indexOf(this.form.mathLevel)
      return index > 0 ? index : 0
    },
    mathDisplay() {
      return this.form.mathLevel || '请选择'
    },
    defaultDate() {
      const now = new Date()
      const m = String(now.getMonth() + 1).padStart(2, '0')
      const d = String(now.getDate()).padStart(2, '0')
      return `${now.getFullYear()}-${m}-${d}`
    },
    goalDescription() {
      const goal = this.overview.currentGoal
      if (!goal) {
        return '还没有设置目标，点击填写目标院校、专业与分数'
      }
      return `${goal.targetSchool} · ${goal.targetMajor}`
    },
    goalMeta() {
      const goal = this.overview.currentGoal
      if (!goal) {
        return ''
      }
      const score = goal.targetScore == null ? '目标分数待定' : `目标 ${goal.targetScore} 分`
      return `${goal.examYear} 年考试 · ${score} · 第 ${goal.versionNo} 版`
    }
  },
  onShow() {
    if (!getToken()) {
      uni.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.loadArchive()
  },
  methods: {
    async loadArchive() {
      try {
        const data = await getArchive()
        this.overview = data
        this.fillForm(data.profile || {})
      } catch (e) {
        // request 已统一处理错误提示
      }
    },
    fillForm(profile) {
      this.form = {
        undergraduateSchool: profile.undergraduateSchool || '',
        undergraduateMajor: profile.undergraduateMajor || '',
        gpa: profile.gpa == null ? '' : String(profile.gpa),
        englishLevel: profile.englishLevel || null,
        mathLevel: profile.mathLevel || null,
        targetMajor: profile.targetMajor || '',
        targetRegion: profile.targetRegion || '',
        prepStartDate: profile.prepStartDate || '',
        dailyStudyMinutes: profile.dailyStudyMinutes == null ? '' : String(profile.dailyStudyMinutes),
        crossMajor: profile.crossMajor === true
      }
    },
    onEnglishChange(event) {
      const index = Number(event.detail.value)
      this.form.englishLevel = index > 0 ? this.englishOptions[index] : null
    },
    onMathChange(event) {
      const index = Number(event.detail.value)
      this.form.mathLevel = index > 0 ? this.mathOptions[index] : null
    },
    onDateChange(event) {
      this.form.prepStartDate = event.detail.value
    },
    onCrossChange(event) {
      this.form.crossMajor = event.detail.value
    },
    async save() {
      if (this.saving) {
        return
      }
      const gpaText = String(this.form.gpa ?? '').trim()
      let gpa = null
      if (gpaText !== '') {
        gpa = Number(gpaText)
        if (Number.isNaN(gpa) || gpa < 0 || gpa > 5) {
          uni.showToast({ title: 'GPA 需在 0–5 之间', icon: 'none' })
          return
        }
        gpa = Number(gpa.toFixed(2))
      }

      const minutesText = String(this.form.dailyStudyMinutes ?? '').trim()
      let dailyStudyMinutes = null
      if (minutesText !== '') {
        dailyStudyMinutes = Number(minutesText)
        if (!Number.isInteger(dailyStudyMinutes) || dailyStudyMinutes < 30 || dailyStudyMinutes > 1440) {
          uni.showToast({ title: '每日学习时长需为 30–1440 分钟', icon: 'none' })
          return
        }
      }

      const clean = (value) => {
        const text = String(value ?? '').trim()
        return text === '' ? null : text
      }

      const payload = {
        undergraduateSchool: clean(this.form.undergraduateSchool),
        undergraduateMajor: clean(this.form.undergraduateMajor),
        gpa,
        englishLevel: this.form.englishLevel,
        mathLevel: this.form.mathLevel,
        targetMajor: clean(this.form.targetMajor),
        targetRegion: clean(this.form.targetRegion),
        prepStartDate: this.form.prepStartDate || null,
        dailyStudyMinutes,
        crossMajor: this.form.crossMajor
      }

      this.saving = true
      try {
        const data = await saveExamProfile(payload)
        this.overview = data
        this.fillForm(data.profile || {})
        uni.showToast({ title: '档案已保存', icon: 'success' })
      } catch (e) {
        // request 已统一处理错误提示
      } finally {
        this.saving = false
      }
    },
    goGoal() {
      uni.navigateTo({ url: '/pages/goal/goal' })
    }
  }
}
</script>

<style scoped>
.page {
  min-height: 100vh;
  padding: 32rpx 32rpx 60rpx;
  background: #f4f6fb;
  box-sizing: border-box;
}

.summary-card {
  padding: 32rpx 30rpx 28rpx;
  border-radius: 34rpx;
  background: linear-gradient(135deg, #2f5bea 0%, #5d7dfa 100%);
  color: #ffffff;
  box-shadow: 0 24rpx 50rpx rgba(47, 91, 234, 0.22);
}

.summary-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.summary-copy {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.eyebrow {
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.72);
}

.summary-title {
  margin-top: 8rpx;
  font-size: 30rpx;
  font-weight: 700;
  line-height: 1.5;
}

.percent {
  margin-left: 20rpx;
  font-size: 58rpx;
  font-weight: 700;
  line-height: 1.1;
}

.progress-track {
  height: 14rpx;
  margin-top: 26rpx;
  border-radius: 999rpx;
  background: rgba(255, 255, 255, 0.22);
  overflow: hidden;
}

.progress-fill {
  height: 100%;
  border-radius: 999rpx;
  background: #ffffff;
  transition: width 0.25s ease;
}

.summary-foot {
  display: flex;
  justify-content: space-between;
  margin-top: 18rpx;
  font-size: 21rpx;
  color: rgba(255, 255, 255, 0.76);
}

.tip-strip {
  display: flex;
  align-items: flex-start;
  margin: 20rpx 4rpx 0;
  font-size: 22rpx;
  color: #8a94a8;
  line-height: 1.5;
}

.tip-dot {
  margin-right: 8rpx;
  font-size: 16rpx;
  color: #5d7dfa;
}

.tip-text {
  flex: 1;
}

.card {
  margin-top: 26rpx;
  padding: 32rpx 30rpx 10rpx;
  border-radius: 30rpx;
  background: #ffffff;
  box-shadow: 0 20rpx 50rpx rgba(31, 45, 80, 0.06);
}

.card-head {
  display: flex;
  flex-direction: column;
  margin-bottom: 24rpx;
}

.card-title {
  font-size: 32rpx;
  font-weight: 700;
  color: #172033;
}

.card-sub {
  margin-top: 8rpx;
  font-size: 22rpx;
  color: #8a94a8;
}

.row {
  display: flex;
  justify-content: space-between;
}

.field {
  margin-bottom: 22rpx;
}

.half {
  width: calc(50% - 10rpx);
}

.label {
  display: block;
  margin-bottom: 10rpx;
  font-size: 24rpx;
  font-weight: 600;
  color: #374151;
}

.input-wrap {
  height: 88rpx;
  padding: 0 22rpx;
  border-radius: 22rpx;
  background: #f6f8fc;
  border: 2rpx solid #eef1f7;
  display: flex;
  align-items: center;
  box-sizing: border-box;
}

.input {
  width: 100%;
  height: 84rpx;
  font-size: 27rpx;
  color: #172033;
}

.picker-wrap {
  padding: 0 22rpx;
}

.picker-wrap picker {
  width: 100%;
}

.picker-display {
  font-size: 27rpx;
  color: #172033;
  line-height: 84rpx;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.picker-display.placeholder {
  color: #b9c1d1;
}

.unit-wrap {
  padding-right: 20rpx;
}

.unit {
  flex-shrink: 0;
  margin-left: 8rpx;
  font-size: 22rpx;
  color: #8a94a8;
}

.switch-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 4rpx 2rpx 26rpx;
}

.switch-copy {
  display: flex;
  flex-direction: column;
}

.switch-title {
  font-size: 28rpx;
  font-weight: 600;
  color: #374151;
}

.switch-sub {
  margin-top: 6rpx;
  font-size: 22rpx;
  color: #8a94a8;
}

.primary-btn {
  display: block;
  width: 100%;
  height: 92rpx;
  line-height: 92rpx;
  margin-top: 28rpx;
  border-radius: 24rpx;
  background: linear-gradient(135deg, #2f5bea 0%, #5d7dfa 100%);
  color: #ffffff;
  font-size: 28rpx;
  font-weight: 700;
  box-shadow: 0 14rpx 26rpx rgba(47, 91, 234, 0.2);
}

.primary-btn::after {
  border: none;
}

.primary-btn[disabled] {
  opacity: 0.7;
}

.goal-card {
  display: flex;
  align-items: center;
  margin-top: 26rpx;
  padding: 28rpx 26rpx;
  border-radius: 30rpx;
  background: #ffffff;
  box-shadow: 0 20rpx 50rpx rgba(31, 45, 80, 0.06);
}

.goal-icon {
  width: 74rpx;
  height: 74rpx;
  flex-shrink: 0;
  border-radius: 22rpx;
  background: #eef3ff;
  color: #2f5bea;
  font-size: 32rpx;
  font-weight: 700;
  line-height: 74rpx;
  text-align: center;
}

.goal-main {
  flex: 1;
  min-width: 0;
  margin-left: 20rpx;
  display: flex;
  flex-direction: column;
}

.goal-head {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
}

.goal-title {
  font-size: 29rpx;
  font-weight: 700;
  color: #172033;
}

.goal-percent {
  font-size: 21rpx;
  color: #2f5bea;
}

.goal-desc {
  margin-top: 8rpx;
  font-size: 23rpx;
  color: #4b5565;
  line-height: 1.5;
}

.goal-meta {
  margin-top: 6rpx;
  font-size: 21rpx;
  color: #8a94a8;
}

.goal-arrow {
  margin-left: 12rpx;
  font-size: 44rpx;
  color: #b0b8c8;
  line-height: 1;
}

.footer {
  display: block;
  margin-top: 36rpx;
  text-align: center;
  font-size: 22rpx;
  color: #b0b8c8;
}

/* #ifdef H5 */
@media (min-width: 768px) {
  .page {
    max-width: 480px;
    margin: 0 auto;
    box-shadow: 0 0 80rpx rgba(31, 45, 80, 0.06);
  }
}
/* #endif */
</style>
