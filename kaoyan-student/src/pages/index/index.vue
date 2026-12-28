<template>
  <view class="page">
    <view class="top-row">
      <view class="brand-inline">
        <view class="mini-mark">研</view>
        <text class="app-name">考研择校助手</text>
      </view>
      <view class="status-dot" :class="{ online: online }">
        <view class="dot"></view>
        <text>{{ online ? '服务在线' : '离线' }}</text>
      </view>
    </view>

    <view class="hero">
      <view class="hero-head">
        <view>
          <text class="hello">你好，{{ displayName }}</text>
          <text class="hero-sub">今天也要按计划向前一步</text>
        </view>
        <view class="role-pill">{{ roleLabel }}</view>
      </view>
      <view class="meta-row">
        <view class="meta-item">
          <text class="meta-label">账号</text>
          <text class="meta-value">{{ user.username || '-' }}</text>
        </view>
        <view class="meta-item">
          <text class="meta-label">昵称</text>
          <text class="meta-value">{{ user.nickname || '-' }}</text>
        </view>
      </view>
    </view>

    <view class="section-head">
      <text class="section-title">个人与档案</text>
      <text class="section-sub">先把基础信息完善好</text>
    </view>

    <view class="module-card">
      <view class="module-item" @tap="goProfile">
        <view class="module-avatar">
          <image v-if="avatarUrl" class="avatar-img" :src="avatarUrl" mode="aspectFill" />
          <text v-else>{{ initial }}</text>
        </view>
        <view class="module-body">
          <text class="module-title">个人中心</text>
          <text class="module-desc">头像、昵称与账号设置</text>
        </view>
        <text class="module-arrow">›</text>
      </view>
      <view class="module-divider"></view>
      <view class="module-item" @tap="goArchive">
        <view class="module-icon archive-icon">档</view>
        <view class="module-body">
          <text class="module-title">考研档案</text>
          <text class="module-desc">
            {{ archiveLoaded ? '档案完整度 ' + profileCompleteness + '%' : '管理本科背景、目标专业与学习基础' }}
          </text>
        </view>
        <text class="module-arrow">›</text>
      </view>
      <view class="module-divider"></view>
      <view class="module-item" @tap="goGoal">
        <view class="module-icon goal-icon">标</view>
        <view class="module-body">
          <text class="module-title">择校目标</text>
          <text class="module-desc">
            {{ archiveLoaded ? (overview.currentGoal ? '已设置 · 目标完整度 ' + goalCompleteness + '%' : '还没有目标，去设置一个') : '设置目标院校与专业' }}
          </text>
        </view>
        <text class="module-arrow">›</text>
      </view>
    </view>

    <view class="section-head">
      <text class="section-title">院校与专业</text>
      <text class="section-sub">当前阶段：数据服务</text>
    </view>

    <view class="school-hero" @tap="goSchools">
      <view class="school-hero-head">
        <view class="school-mark">校</view>
        <view class="school-hero-text">
          <text class="school-hero-title">院校与专业库</text>
          <text class="school-hero-desc">按地区、层次、学科和考试科目查找</text>
        </view>
        <text class="school-hero-arrow">›</text>
      </view>
      <view class="school-hero-stats">
        <view class="school-hero-stat">
          <text class="school-hero-num">{{ schoolLoaded ? programOverview.schoolCount : '—' }}</text>
          <text class="school-hero-label">所院校</text>
        </view>
        <view class="school-hero-stat">
          <text class="school-hero-num">{{ schoolLoaded ? programOverview.programCount : '—' }}</text>
          <text class="school-hero-label">个专业</text>
        </view>
        <text class="school-hero-tip">数据来源与年份可查</text>
      </view>
    </view>

    <view class="quick-row">
      <view class="quick-card" @tap="goFavorites">
        <view class="quick-icon fav-icon">藏</view>
        <text class="quick-title">我的收藏</text>
        <text class="quick-desc">收藏的专业</text>
      </view>
      <view class="quick-card" @tap="goCompare">
        <view class="quick-icon cmp-icon">比</view>
        <text class="quick-title">院校对比</text>
        <text class="quick-desc">{{ compareCount ? '已选 ' + compareCount + ' 个' : '选 2–4 个专业' }}</text>
      </view>
      <view class="quick-card" @tap="goNotifications">
        <view class="quick-icon notice-icon">铃</view>
        <text class="quick-title">更新提醒</text>
        <text class="quick-desc">{{ unreadCount ? unreadCount + ' 条未读' : '暂无未读' }}</text>
        <text v-if="unreadCount" class="quick-badge">{{ unreadCount > 99 ? '99+' : unreadCount }}</text>
      </view>
    </view>

    <view class="section-head">
      <text class="section-title">我的功能</text>
      <text class="section-sub">后续功能，逐步开放</text>
    </view>

    <view class="feature-list">
      <view v-for="item in features" :key="item.name" class="feature-item">
        <view class="feature-icon" :style="{ background: item.bg, color: item.color }">
          <text>{{ item.icon }}</text>
        </view>
        <view class="feature-content">
          <text class="feature-name">{{ item.name }}</text>
          <text class="feature-desc">{{ item.desc }}</text>
        </view>
        <text class="feature-tag">即将上线</text>
      </view>
    </view>

    <button class="logout-btn" @tap="handleLogout">退出登录</button>
    <text class="footer">考研择校与备考辅助系统 · 学生端</text>
  </view>
</template>

<script>
import { logout, me } from '@/api/auth'
import { getArchive } from '@/api/archive'
import { getProgramFilters, getUnreadCount } from '@/api/school'
import { API_BASE_URL } from '@/config'
import { clearSession, getStoredUser, getToken } from '@/utils/auth'
import { getCompareIds } from '@/utils/compare'
import { initialOf } from '@/utils/format'

export default {
  data() {
    return {
      user: {},
      online: false,
      archiveLoaded: false,
      schoolLoaded: false,
      programOverview: {
        schoolCount: 0,
        programCount: 0
      },
      unreadCount: 0,
      compareCount: 0,
      overview: {
        profile: {},
        currentGoal: null,
        goalHistory: [],
        profileCompleteness: 0,
        goalCompleteness: 0
      },
      features: [
        {
          icon: '择',
          name: '择校推荐',
          desc: '基于画像与历年数据生成冲稳保方案',
          bg: '#eef3ff',
          color: '#2f5bea'
        },
        {
          icon: '学',
          name: 'AI 学习计划',
          desc: '按目标院校和剩余时间安排阶段任务',
          bg: '#ecfbf5',
          color: '#1f9d75'
        },
        {
          icon: '题',
          name: '题库与模考',
          desc: '刷题、组卷、错题与能力分析',
          bg: '#fff6e8',
          color: '#d88a1f'
        },
        {
          icon: '课',
          name: '网络课程参考',
          desc: '查看课程信息、对比与评价',
          bg: '#f3efff',
          color: '#7a5af8'
        }
      ]
    }
  },
  computed: {
    displayName() {
      return this.user.nickname || this.user.username || '同学'
    },
    roleLabel() {
      if (this.user.role === 'ADMIN') {
        return '管理员'
      }
      return '学生'
    },
    avatarUrl() {
      const avatar = this.user.avatar
      if (!avatar) {
        return ''
      }
      return avatar.startsWith('http') ? avatar : API_BASE_URL + avatar
    },
    initial() {
      return initialOf(this.displayName)
    },
    profileCompleteness() {
      return this.overview.profileCompleteness ?? 0
    },
    goalCompleteness() {
      return this.overview.goalCompleteness ?? 0
    }
  },
  onShow() {
    if (!getToken()) {
      uni.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.user = getStoredUser() || {}
    this.loadUser()
    this.loadArchive()
    this.loadSchoolSummary()
  },
  methods: {
    async loadUser() {
      try {
        const user = await me()
        this.user = user
        this.online = true
        uni.setStorageSync('kaoyan_user', user)
      } catch (e) {
        this.online = false
      }
    },
    async loadArchive() {
      try {
        const data = await getArchive()
        this.overview = data
        this.archiveLoaded = true
      } catch (e) {
        this.archiveLoaded = false
      }
    },
    async loadSchoolSummary() {
      this.compareCount = getCompareIds().length
      try {
        const [filters, unread] = await Promise.all([getProgramFilters(), getUnreadCount()])
        this.programOverview = {
          schoolCount: (filters && filters.schoolCount) || 0,
          programCount: (filters && filters.programCount) || 0
        }
        this.unreadCount = (unread && unread.count) || 0
        this.schoolLoaded = true
      } catch (e) {
        this.schoolLoaded = false
      }
    },
    goProfile() {
      uni.navigateTo({ url: '/pages/profile/profile' })
    },
    goArchive() {
      uni.navigateTo({ url: '/pages/archive/archive' })
    },
    goGoal() {
      uni.navigateTo({ url: '/pages/goal/goal' })
    },
    goSchools() {
      uni.navigateTo({ url: '/pages/schools/schools' })
    },
    goFavorites() {
      uni.navigateTo({ url: '/pages/favorites/favorites' })
    },
    goCompare() {
      if (this.compareCount < 2) {
        uni.showToast({ title: '请先在院校库选择至少 2 个专业', icon: 'none' })
        return
      }
      uni.navigateTo({ url: `/pages/compare/compare?ids=${getCompareIds().join(',')}` })
    },
    goNotifications() {
      uni.navigateTo({ url: '/pages/notifications/notifications' })
    },
    handleLogout() {
      uni.showModal({
        title: '退出登录',
        content: '确定退出当前账号吗？',
        confirmColor: '#2f5bea',
        success: async (res) => {
          if (!res.confirm) {
            return
          }
          try {
            await logout()
          } catch (e) {
            // 后端不可用时也允许本地退出
          }
          clearSession()
          uni.reLaunch({ url: '/pages/login/login' })
        }
      })
    }
  }
}
</script>

<style scoped>
.page {
  min-height: 100vh;
  padding: 40rpx 32rpx 60rpx;
  background: #f4f6fb;
  box-sizing: border-box;
}

.top-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 30rpx;
}

.brand-inline {
  display: flex;
  align-items: center;
}

.mini-mark {
  width: 56rpx;
  height: 56rpx;
  border-radius: 18rpx;
  background: linear-gradient(135deg, #2f5bea 0%, #6a8dff 100%);
  color: #ffffff;
  font-size: 28rpx;
  font-weight: 700;
  line-height: 56rpx;
  text-align: center;
}

.app-name {
  margin-left: 14rpx;
  font-size: 28rpx;
  font-weight: 700;
  color: #172033;
}

.status-dot {
  display: flex;
  align-items: center;
  font-size: 22rpx;
  color: #8a94a8;
}

.dot {
  width: 12rpx;
  height: 12rpx;
  border-radius: 50%;
  background: #c3cad8;
  margin-right: 8rpx;
}

.status-dot.online .dot {
  background: #34c78f;
}

.hero {
  border-radius: 34rpx;
  padding: 36rpx 32rpx;
  background: linear-gradient(135deg, #2f5bea 0%, #5d7dfa 100%);
  color: #ffffff;
  box-shadow: 0 24rpx 50rpx rgba(47, 91, 234, 0.22);
}

.hero-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.hello {
  display: block;
  font-size: 42rpx;
  font-weight: 700;
}

.hero-sub {
  display: block;
  margin-top: 10rpx;
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.78);
}

.module-card {
  background: #ffffff;
  border-radius: 30rpx;
  padding: 8rpx 24rpx;
  box-shadow: 0 20rpx 50rpx rgba(31, 45, 80, 0.06);
}

.module-item {
  display: flex;
  align-items: center;
  padding: 24rpx 0;
}

.module-divider {
  height: 1rpx;
  margin-left: 96rpx;
  background: #f0f2f7;
}

.module-avatar {
  width: 76rpx;
  height: 76rpx;
  flex-shrink: 0;
  border-radius: 50%;
  overflow: hidden;
  background: linear-gradient(135deg, #2f5bea 0%, #6a8dff 100%);
  color: #ffffff;
  font-size: 32rpx;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}

.avatar-img {
  width: 100%;
  height: 100%;
}

.module-icon {
  width: 76rpx;
  height: 76rpx;
  flex-shrink: 0;
  border-radius: 22rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 32rpx;
  font-weight: 700;
}

.archive-icon {
  background: #ecfbf5;
  color: #1f9d75;
}

.goal-icon {
  background: #eef3ff;
  color: #2f5bea;
}

.module-body {
  flex: 1;
  margin-left: 20rpx;
  display: flex;
  flex-direction: column;
}

.module-title {
  font-size: 28rpx;
  font-weight: 600;
  color: #172033;
}

.module-desc {
  margin-top: 6rpx;
  font-size: 22rpx;
  color: #8a94a8;
  line-height: 1.5;
}

.module-arrow {
  margin-left: 12rpx;
  font-size: 40rpx;
  line-height: 1;
  color: #c3cad8;
}

.role-pill {
  padding: 8rpx 18rpx;
  border-radius: 999rpx;
  background: rgba(255, 255, 255, 0.18);
  font-size: 22rpx;
  white-space: nowrap;
}

.meta-row {
  display: flex;
  margin-top: 34rpx;
  padding-top: 26rpx;
  border-top: 1rpx solid rgba(255, 255, 255, 0.18);
}

.meta-item {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.meta-label {
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.65);
}

.meta-value {
  margin-top: 8rpx;
  font-size: 26rpx;
  font-weight: 600;
}

.section-head {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  margin: 40rpx 4rpx 20rpx;
}

.section-title {
  font-size: 30rpx;
  font-weight: 700;
  color: #172033;
}

.section-sub {
  font-size: 22rpx;
  color: #8a94a8;
}

.feature-list {
  background: #ffffff;
  border-radius: 30rpx;
  padding: 8rpx 24rpx;
  box-shadow: 0 20rpx 50rpx rgba(31, 45, 80, 0.06);
}

.feature-item {
  display: flex;
  align-items: center;
  padding: 24rpx 0;
  border-bottom: 1rpx solid #f0f2f7;
}

.feature-item:last-child {
  border-bottom: none;
}

.feature-icon {
  width: 76rpx;
  height: 76rpx;
  border-radius: 22rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 32rpx;
  font-weight: 700;
  flex-shrink: 0;
}

.feature-content {
  flex: 1;
  margin-left: 20rpx;
  display: flex;
  flex-direction: column;
}

.feature-name {
  font-size: 28rpx;
  font-weight: 600;
  color: #172033;
}

.feature-desc {
  margin-top: 6rpx;
  font-size: 22rpx;
  color: #8a94a8;
}

.feature-tag {
  font-size: 20rpx;
  color: #a2abbb;
  white-space: nowrap;
}

.logout-btn {
  display: block;
  width: 100%;
  margin-top: 40rpx;
  height: 88rpx;
  line-height: 88rpx;
  border-radius: 24rpx;
  background: #ffffff;
  color: #d9534f;
  font-size: 28rpx;
  border: 1rpx solid #f2d8d8;
}

.logout-btn::after {
  border: none;
}

.footer {
  display: block;
  margin-top: 36rpx;
  text-align: center;
  font-size: 22rpx;
  color: #b0b8c8;
}

.school-hero {
  padding: 28rpx;
  border-radius: 32rpx;
  background: linear-gradient(135deg, #ffffff 0%, #eef3ff 100%);
  border: 1rpx solid #dfe8ff;
  box-shadow: 0 18rpx 44rpx rgba(47, 91, 234, 0.08);
}

.school-hero-head {
  display: flex;
  align-items: center;
}

.school-mark {
  width: 82rpx;
  height: 82rpx;
  flex-shrink: 0;
  border-radius: 24rpx;
  background: linear-gradient(135deg, #2f5bea, #6a8dff);
  color: #ffffff;
  font-size: 34rpx;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}

.school-hero-text {
  flex: 1;
  margin-left: 18rpx;
  display: flex;
  flex-direction: column;
}

.school-hero-title {
  font-size: 31rpx;
  font-weight: 700;
  color: #172033;
}

.school-hero-desc {
  margin-top: 6rpx;
  font-size: 22rpx;
  color: #7c879b;
  line-height: 1.5;
}

.school-hero-arrow {
  margin-left: 10rpx;
  font-size: 42rpx;
  color: #a7b5d3;
  line-height: 1;
}

.school-hero-stats {
  display: flex;
  align-items: flex-end;
  margin-top: 22rpx;
  padding-top: 20rpx;
  border-top: 1rpx solid #dfe8ff;
}

.school-hero-stat {
  display: flex;
  flex-direction: column;
  margin-right: 42rpx;
}

.school-hero-num {
  font-size: 38rpx;
  font-weight: 700;
  color: #2f5bea;
  line-height: 1.1;
}

.school-hero-label {
  margin-top: 4rpx;
  font-size: 21rpx;
  color: #7c879b;
}

.school-hero-tip {
  flex: 1;
  text-align: right;
  font-size: 20rpx;
  color: #8a94a8;
  padding-bottom: 4rpx;
}

.quick-row {
  display: flex;
  gap: 16rpx;
  margin-top: 16rpx;
}

.quick-card {
  position: relative;
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 22rpx 10rpx;
  border-radius: 26rpx;
  background: #ffffff;
  box-shadow: 0 16rpx 40rpx rgba(31, 45, 80, 0.05);
}

.quick-icon {
  width: 58rpx;
  height: 58rpx;
  border-radius: 18rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 26rpx;
  font-weight: 700;
}

.fav-icon {
  background: #fff6e8;
  color: #d88a1f;
}

.cmp-icon {
  background: #ecfbf5;
  color: #1f9d75;
}

.notice-icon {
  background: #eef3ff;
  color: #2f5bea;
}

.quick-title {
  margin-top: 12rpx;
  font-size: 24rpx;
  font-weight: 600;
  color: #24314d;
}

.quick-desc {
  margin-top: 4rpx;
  font-size: 19rpx;
  color: #8a94a8;
  text-align: center;
  line-height: 1.4;
}

.quick-badge {
  position: absolute;
  top: 14rpx;
  right: 18rpx;
  min-width: 30rpx;
  height: 30rpx;
  line-height: 30rpx;
  padding: 0 8rpx;
  box-sizing: border-box;
  border-radius: 999rpx;
  background: #ef5b5b;
  color: #ffffff;
  font-size: 18rpx;
  text-align: center;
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
