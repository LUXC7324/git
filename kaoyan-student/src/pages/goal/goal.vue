<template>
  <view class="page">
    <view class="hero-card">
      <view class="hero-top">
        <text class="eyebrow">择校目标</text>
        <text class="percent">{{ overview.goalCompleteness }}%</text>
      </view>
      <text class="hero-title">{{ overview.currentGoal ? '目标已设置，继续按计划前进' : '先确定一个目标，再开始规划' }}</text>
      <view class="progress-track">
        <view class="progress-fill" :style="{ width: overview.goalCompleteness + '%' }"></view>
      </view>
      <text class="hero-sub">目标信息越完整，后续择校推荐与学习计划越有依据</text>
    </view>

    <view class="card">
      <view class="card-head">
        <text class="card-title">当前目标</text>
        <text class="card-sub">修改已保存的目标会生成新的版本，历史记录会保留</text>
      </view>

      <view class="field">
        <text class="label">目标院校 <text class="required">*</text></text>
        <view class="input-wrap">
          <input v-model="form.targetSchool" class="input" maxlength="100" placeholder="如：某某大学" placeholder-style="color: #b9c1d1" />
        </view>
      </view>

      <view class="field">
        <text class="label">目标专业 <text class="required">*</text></text>
        <view class="input-wrap">
          <input v-model="form.targetMajor" class="input" maxlength="100" placeholder="如：计算机科学与技术" placeholder-style="color: #b9c1d1" />
        </view>
      </view>

      <view class="row">
        <view class="field half">
          <text class="label">考试年份 <text class="required">*</text></text>
          <view class="input-wrap picker-wrap">
            <picker :range="examYearOptions" :value="examYearIndex" @change="onExamYearChange">
              <view class="picker-display">{{ form.examYear }}</view>
            </picker>
          </view>
        </view>
        <view class="field half">
          <text class="label">目标分数</text>
          <view class="input-wrap unit-wrap">
            <input v-model="form.targetScore" class="input" type="number" maxlength="4" placeholder="如：360" placeholder-style="color: #b9c1d1" />
            <text class="unit">分</text>
          </view>
        </view>
      </view>

      <view class="field">
        <text class="label">考试科目</text>
        <view class="input-wrap">
          <input v-model="form.examSubjects" class="input" maxlength="255" placeholder="如：政治、英语一、数学一、408" placeholder-style="color: #b9c1d1" />
        </view>
      </view>

      <view class="field">
        <text class="label">每日学习时长</text>
        <view class="input-wrap unit-wrap">
          <input v-model="form.dailyStudyMinutes" class="input" type="number" maxlength="4" placeholder="如：300" placeholder-style="color: #b9c1d1" />
          <text class="unit">分钟</text>
        </view>
      </view>

      <button class="primary-btn" :loading="saving" :disabled="saving" @tap="save">
        {{ saving ? '保存中...' : '保存目标' }}
      </button>
    </view>

    <view class="card history-card">
      <view class="history-head">
        <view class="card-head">
          <text class="card-title">历史版本</text>
          <text class="card-sub">可以看到每次修改留下的目标记录</text>
        </view>
        <text class="history-count">{{ history.length }} 个版本</text>
      </view>

      <view v-if="!history.length" class="empty-box">
        <text class="empty-title">还没有目标记录</text>
        <text class="empty-sub">填写上面的信息并保存后，会显示在版本历史中</text>
      </view>

      <view v-else>
        <view
          v-for="item in history"
          :key="item.id"
          class="history-item"
          :class="{ active: item.current }"
        >
          <view class="history-top">
            <view class="version-wrap">
              <text class="version">v{{ item.versionNo }}</text>
              <text v-if="item.current" class="current-tag">当前</text>
            </view>
            <text class="history-time">{{ formatTime(item.createdAt) }}</text>
          </view>
          <text class="history-school">{{ item.targetSchool }} · {{ item.targetMajor }}</text>
          <text class="history-meta">
            {{ item.examYear }} 年考试 · {{ item.targetScore == null ? '目标分数待定' : '目标 ' + item.targetScore + ' 分' }}
          </text>
          <text v-if="item.examSubjects" class="history-subjects">科目：{{ item.examSubjects }}</text>
          <text v-if="item.dailyStudyMinutes" class="history-meta">每日学习 {{ minutesText(item.dailyStudyMinutes) }}</text>
        </view>
      </view>
    </view>

    <text class="footer">考研择校助手 · 择校目标</text>
  </view>
</template>

<script>
import { getArchive, saveAdmissionGoal } from '@/api/archive'
import { getToken } from '@/utils/auth'
import { formatDateTime, minutesToHours } from '@/utils/format'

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
      form: {
        targetSchool: '',
        targetMajor: '',
        targetScore: '',
        examYear: '2027',
        examSubjects: '',
        dailyStudyMinutes: ''
      },
      examYearOptions: ['2027', '2028', '2029', '2030', '2031', '2032', '2033', '2034', '2035'],
      saving: false
    }
  },
  computed: {
    history() {
      return this.overview.goalHistory || []
    },
    examYearIndex() {
      const index = this.examYearOptions.indexOf(String(this.form.examYear))
      return index >= 0 ? index : 0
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
        if (data.currentGoal) {
          this.fillForm(data.currentGoal)
        } else {
          const profile = data.profile || {}
          this.form = {
            targetSchool: '',
            targetMajor: profile.targetMajor || '',
            targetScore: '',
            examYear: '2027',
            examSubjects: '',
            dailyStudyMinutes: profile.dailyStudyMinutes == null ? '' : String(profile.dailyStudyMinutes)
          }
        }
      } catch (e) {
        // request 已统一处理错误提示
      }
    },
    fillForm(goal) {
      this.form = {
        targetSchool: goal.targetSchool || '',
        targetMajor: goal.targetMajor || '',
        targetScore: goal.targetScore == null ? '' : String(goal.targetScore),
        examYear: goal.examYear == null ? '2027' : String(goal.examYear),
        examSubjects: goal.examSubjects || '',
        dailyStudyMinutes: goal.dailyStudyMinutes == null ? '' : String(goal.dailyStudyMinutes)
      }
    },
    onExamYearChange(event) {
      this.form.examYear = this.examYearOptions[Number(event.detail.value)]
    },
    formatTime(value) {
      return formatDateTime(value)
    },
    minutesText(minutes) {
      return minutesToHours(minutes)
    },
    async save() {
      if (this.saving) {
        return
      }
      const targetSchool = this.form.targetSchool.trim()
      const targetMajor = this.form.targetMajor.trim()
      if (!targetSchool) {
        uni.showToast({ title: '请填写目标院校', icon: 'none' })
        return
      }
      if (!targetMajor) {
        uni.showToast({ title: '请填写目标专业', icon: 'none' })
        return
      }

      const examYear = Number(this.form.examYear)
      if (!Number.isInteger(examYear) || examYear < 2027 || examYear > 2035) {
        uni.showToast({ title: '考试年份需为 2027–2035', icon: 'none' })
        return
      }

      const scoreText = String(this.form.targetScore ?? '').trim()
      let targetScore = null
      if (scoreText !== '') {
        targetScore = Number(scoreText)
        if (!Number.isInteger(targetScore) || targetScore < 0 || targetScore > 1000) {
          uni.showToast({ title: '目标分数需为 0–1000 的整数', icon: 'none' })
          return
        }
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

      const subjects = this.form.examSubjects.trim()
      const payload = {
        targetSchool,
        targetMajor,
        targetScore,
        examYear,
        examSubjects: subjects || null,
        dailyStudyMinutes
      }

      this.saving = true
      try {
        const data = await saveAdmissionGoal(payload)
        this.overview = data
        if (data.currentGoal) {
          this.fillForm(data.currentGoal)
        }
        const version = data.currentGoal ? data.currentGoal.versionNo : ''
        uni.showToast({ title: version ? `目标已保存（v${version}）` : '目标已保存', icon: 'none' })
      } catch (e) {
        // request 已统一处理错误提示
      } finally {
        this.saving = false
      }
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

.hero-card {
  padding: 32rpx 30rpx 28rpx;
  border-radius: 34rpx;
  background: linear-gradient(135deg, #2f5bea 0%, #5d7dfa 100%);
  color: #ffffff;
  box-shadow: 0 24rpx 50rpx rgba(47, 91, 234, 0.22);
}

.hero-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.eyebrow {
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.72);
}

.percent {
  font-size: 56rpx;
  font-weight: 700;
  line-height: 1;
}

.hero-title {
  display: block;
  margin-top: 8rpx;
  font-size: 31rpx;
  font-weight: 700;
  line-height: 1.5;
}

.progress-track {
  height: 14rpx;
  margin-top: 24rpx;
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

.hero-sub {
  display: block;
  margin-top: 18rpx;
  font-size: 22rpx;
  line-height: 1.5;
  color: rgba(255, 255, 255, 0.8);
}

.card {
  margin-top: 26rpx;
  padding: 32rpx 30rpx 30rpx;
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
  line-height: 1.5;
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

.required {
  color: #e05252;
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

.primary-btn {
  display: block;
  width: 100%;
  height: 92rpx;
  line-height: 92rpx;
  margin-top: 10rpx;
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

.history-card {
  padding-bottom: 10rpx;
}

.history-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.history-head .card-head {
  margin-bottom: 18rpx;
}

.history-count {
  margin-top: 6rpx;
  padding: 6rpx 16rpx;
  border-radius: 999rpx;
  background: #eef3ff;
  color: #2f5bea;
  font-size: 21rpx;
  white-space: nowrap;
}

.empty-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 32rpx 0 36rpx;
}

.empty-title {
  font-size: 26rpx;
  font-weight: 600;
  color: #5e6a7d;
}

.empty-sub {
  margin-top: 10rpx;
  font-size: 22rpx;
  color: #a0a9b8;
  text-align: center;
}

.history-item {
  display: flex;
  flex-direction: column;
  padding: 24rpx 22rpx;
  margin-bottom: 18rpx;
  border-radius: 22rpx;
  background: #f7f9fd;
  border: 2rpx solid #eef2fa;
}

.history-item.active {
  background: #f4f7ff;
  border-color: #cfdcff;
}

.history-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.version-wrap {
  display: flex;
  align-items: center;
}

.version {
  font-size: 27rpx;
  font-weight: 700;
  color: #2f5bea;
}

.current-tag {
  margin-left: 12rpx;
  padding: 3rpx 12rpx;
  border-radius: 999rpx;
  background: #2f5bea;
  color: #ffffff;
  font-size: 19rpx;
}

.history-time {
  font-size: 21rpx;
  color: #9aa5b6;
}

.history-school {
  margin-top: 12rpx;
  font-size: 27rpx;
  font-weight: 600;
  color: #263247;
  line-height: 1.5;
}

.history-meta,
.history-subjects {
  margin-top: 6rpx;
  font-size: 22rpx;
  color: #7b879a;
  line-height: 1.5;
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
