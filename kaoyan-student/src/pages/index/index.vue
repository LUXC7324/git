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
      <text class="section-title">我的功能</text>
      <text class="section-sub">当前阶段：登录模块</text>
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
import { clearSession, getStoredUser, getToken } from '@/utils/auth'

export default {
  data() {
    return {
      user: {},
      online: false,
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
    }
  },
  onShow() {
    if (!getToken()) {
      uni.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.user = getStoredUser() || {}
    this.loadUser()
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
