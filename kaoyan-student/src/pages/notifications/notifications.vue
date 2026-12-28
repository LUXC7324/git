<template>
  <view class="page">
    <view class="head-card">
      <view class="head-top">
        <view>
          <text class="eyebrow">数据更新提醒</text>
          <text class="head-title">{{ unreadCount ? unreadCount + ' 条未读' : '全部已读' }}</text>
        </view>
        <text v-if="unreadCount" class="read-all" @tap="markAllRead">全部标为已读</text>
      </view>
      <text class="head-desc">收藏专业的数据更新、招生目录变化会出现在这里。</text>
    </view>

    <view v-if="items.length" class="notice-list">
      <view v-for="item in items" :key="item.id" class="notice-card" :class="{ unread: !item.read }" @tap="openNotice(item)">
        <view class="notice-top">
          <view class="notice-heading">
            <view v-if="!item.read" class="unread-dot"></view>
            <text class="notice-title">{{ item.title || '数据更新' }}</text>
          </view>
          <text class="notice-time">{{ formatDateTime(item.createdAt) }}</text>
        </view>
        <text class="notice-content">{{ item.content }}</text>
        <view class="notice-foot">
          <text class="notice-meta">{{ item.schoolName }}{{ item.programName ? ' · ' + item.programName : '' }}</text>
          <text v-if="item.programId" class="notice-link">查看详情 ›</text>
        </view>
      </view>
    </view>

    <view v-else-if="!loading" class="empty-card">
      <view class="empty-mark">铃</view>
      <text class="empty-title">暂时没有更新提醒</text>
      <text class="empty-desc">收藏一个专业，管理员更新它的招生数据后会通知你。</text>
      <button class="go-btn" @tap="goSchools">去院校库看看</button>
    </view>

    <view v-if="loading && !items.length" class="loading-block">正在加载提醒…</view>
  </view>
</template>

<script>
import {
  getNotifications,
  markNotificationRead,
  markAllNotificationsRead
} from '@/api/school'
import { formatDateTime } from '@/utils/format'

export default {
  data() {
    return {
      items: [],
      loading: true
    }
  },
  computed: {
    unreadCount() {
      return this.items.filter((item) => !item.read).length
    }
  },
  onShow() {
    this.loadNotifications()
  },
  methods: {
    formatDateTime,
    async loadNotifications() {
      this.loading = true
      try {
        this.items = await getNotifications()
      } catch (e) {
        this.items = []
      } finally {
        this.loading = false
      }
    },
    async markAllRead() {
      try {
        await markAllNotificationsRead()
        this.items = this.items.map((item) => ({ ...item, read: true }))
        uni.showToast({ title: '已全部标为已读', icon: 'none' })
      } catch (e) {
        // 请求层已提示
      }
    },
    async openNotice(item) {
      if (!item.read) {
        try {
          await markNotificationRead(item.id)
          this.items = this.items.map((row) => Number(row.id) === Number(item.id) ? { ...row, read: true } : row)
        } catch (e) {
          return
        }
      }
      if (item.programId) {
        uni.navigateTo({ url: `/pages/schools/detail?id=${item.programId}` })
      }
    },
    goSchools() {
      uni.navigateTo({ url: '/pages/schools/schools' })
    }
  }
}
</script>

<style scoped>
.page { min-height: 100vh; padding: 36rpx 32rpx 70rpx; box-sizing: border-box; background: #f4f6fb; }
.head-card { padding: 30rpx; border-radius: 30rpx; background: linear-gradient(135deg, #2f5bea 0%, #5d7dfa 100%); color: #fff; box-shadow: 0 24rpx 50rpx rgba(47, 91, 234, .22); }
.head-top { display: flex; justify-content: space-between; align-items: flex-start; gap: 20rpx; }
.eyebrow { display: block; font-size: 22rpx; color: rgba(255, 255, 255, .72); }
.head-title { display: block; margin-top: 10rpx; font-size: 40rpx; font-weight: 700; }
.read-all { flex-shrink: 0; margin-top: 10rpx; padding: 10rpx 18rpx; border-radius: 999rpx; font-size: 22rpx; background: rgba(255, 255, 255, .18); }
.head-desc { display: block; margin-top: 20rpx; font-size: 22rpx; color: rgba(255, 255, 255, .78); line-height: 1.6; }
.notice-list { margin-top: 24rpx; }
.notice-card { margin-bottom: 18rpx; padding: 26rpx; border-radius: 26rpx; background: #fff; border: 1rpx solid #edf1fb; box-shadow: 0 14rpx 36rpx rgba(31, 45, 80, .04); }
.notice-card.unread { border-color: #c8d6ff; background: #fbfcff; }
.notice-top { display: flex; justify-content: space-between; align-items: flex-start; gap: 16rpx; }
.notice-heading { flex: 1; display: flex; align-items: center; gap: 10rpx; min-width: 0; }
.unread-dot { width: 14rpx; height: 14rpx; flex-shrink: 0; border-radius: 50%; background: #2f5bea; }
.notice-title { font-size: 26rpx; font-weight: 600; color: #172033; line-height: 1.5; }
.notice-time { flex-shrink: 0; font-size: 20rpx; color: #9aa4b5; }
.notice-content { display: block; margin-top: 14rpx; font-size: 23rpx; color: #5e6b80; line-height: 1.7; }
.notice-foot { display: flex; justify-content: space-between; align-items: center; margin-top: 16rpx; padding-top: 16rpx; border-top: 1rpx solid #f0f2f7; gap: 16rpx; }
.notice-meta { flex: 1; font-size: 21rpx; color: #8a94a8; line-height: 1.4; }
.notice-link { flex-shrink: 0; font-size: 22rpx; color: #2f5bea; font-weight: 600; }
.empty-card { margin-top: 20rpx; padding: 80rpx 32rpx; display: flex; flex-direction: column; align-items: center; border-radius: 30rpx; background: #fff; }
.empty-mark { width: 100rpx; height: 100rpx; line-height: 100rpx; text-align: center; border-radius: 30rpx; background: #eef3ff; color: #2f5bea; font-size: 44rpx; font-weight: 700; }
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
