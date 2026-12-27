<template>
  <view class="page">
    <view class="profile-card">
      <view class="avatar-wrap" @tap="chooseAvatar">
        <image
          v-if="user.avatar"
          class="avatar-image"
          :src="avatarDisplay"
          mode="aspectFill"
        />
        <view v-else class="avatar-placeholder">{{ avatarInitial }}</view>
        <view class="avatar-edit">{{ avatarUploading ? '上传中' : '更换头像' }}</view>
      </view>
      <view class="profile-main">
        <text class="profile-name">{{ user.nickname || user.username || '研友' }}</text>
        <text class="profile-handle">@{{ user.username || '-' }}</text>
        <view class="role-pill">{{ roleLabel }}</view>
      </view>
    </view>

    <view class="tip-strip">
      <text class="tip-dot">●</text>
      <text class="tip-text">头像支持 JPG、PNG、WEBP，大小不超过 2MB</text>
    </view>

    <view class="card">
      <view class="card-head">
        <text class="card-title">个人资料</text>
        <text class="card-sub">昵称会显示在首页和个人中心</text>
      </view>
      <view class="field">
        <text class="label">昵称</text>
        <view class="input-wrap">
          <input
            v-model="nickname"
            class="input"
            placeholder="请输入昵称（最多 20 个字符）"
            placeholder-style="color: #b9c1d1"
            maxlength="20"
          />
        </view>
      </view>
      <view class="readonly-row">
        <text class="readonly-label">用户名</text>
        <text class="readonly-value">{{ user.username || '-' }}</text>
      </view>
      <button
        class="primary-btn"
        :loading="saving"
        :disabled="saving"
        @tap="saveNickname"
      >
        {{ saving ? '保存中...' : '保存昵称' }}
      </button>
    </view>

    <view class="card">
      <view class="card-head">
        <text class="card-title">修改密码</text>
        <text class="card-sub">修改后当前登录仍然有效，下次请使用新密码</text>
      </view>
      <view class="field">
        <text class="label">原密码</text>
        <view class="input-wrap">
          <input
            v-model="pwd.oldPassword"
            class="input"
            password
            placeholder="请输入原密码"
            placeholder-style="color: #b9c1d1"
            maxlength="32"
          />
        </view>
      </view>
      <view class="field">
        <text class="label">新密码</text>
        <view class="input-wrap">
          <input
            v-model="pwd.newPassword"
            class="input"
            password
            placeholder="6–32 位新密码"
            placeholder-style="color: #b9c1d1"
            maxlength="32"
          />
        </view>
      </view>
      <view class="field">
        <text class="label">确认新密码</text>
        <view class="input-wrap">
          <input
            v-model="pwd.confirmPassword"
            class="input"
            password
            placeholder="请再次输入新密码"
            placeholder-style="color: #b9c1d1"
            maxlength="32"
            confirm-type="done"
            @confirm="changePwd"
          />
        </view>
      </view>
      <button
        class="secondary-btn"
        :loading="changingPwd"
        :disabled="changingPwd"
        @tap="changePwd"
      >
        {{ changingPwd ? '提交中...' : '修改密码' }}
      </button>
    </view>

    <text class="footer">考研择校助手 · 个人中心</text>
  </view>
</template>

<script>
import { API_BASE_URL } from '@/config'
import { changePassword, getProfile, updateProfile, uploadAvatar } from '@/api/profile'
import { getToken } from '@/utils/auth'
import { formatDateTime, initialOf } from '@/utils/format'

export default {
  data() {
    return {
      user: {},
      nickname: '',
      pwd: {
        oldPassword: '',
        newPassword: '',
        confirmPassword: ''
      },
      saving: false,
      changingPwd: false,
      avatarUploading: false
    }
  },
  computed: {
    avatarInitial() {
      return initialOf(this.user.nickname || this.user.username)
    },
    avatarDisplay() {
      const avatar = this.user.avatar || ''
      if (!avatar) {
        return ''
      }
      return avatar.startsWith('http') ? avatar : API_BASE_URL + avatar
    },
    roleLabel() {
      return this.user.role === 'ADMIN' ? '管理员' : '学生'
    }
  },
  onShow() {
    if (!getToken()) {
      uni.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.loadProfile()
  },
  methods: {
    async loadProfile() {
      try {
        const user = await getProfile()
        this.applyUser(user)
        this.nickname = user.nickname || ''
      } catch (e) {
        // request 已统一处理错误提示
      }
    },
    applyUser(user) {
      this.user = user || {}
      uni.setStorageSync('kaoyan_user', this.user)
    },
    chooseAvatar() {
      if (this.avatarUploading) {
        return
      }
      uni.chooseImage({
        count: 1,
        sizeType: ['compressed'],
        sourceType: ['album', 'camera'],
        success: (res) => {
          const path = res.tempFilePaths && res.tempFilePaths[0]
          if (path) {
            this.handleAvatar(path)
          }
        }
      })
    },
    async handleAvatar(path) {
      this.avatarUploading = true
      try {
        const user = await uploadAvatar(path)
        this.applyUser(user)
        uni.showToast({ title: '头像已更新', icon: 'success' })
      } catch (e) {
        // request/uploadAvatar 已统一处理错误提示
      } finally {
        this.avatarUploading = false
      }
    },
    async saveNickname() {
      if (this.saving) {
        return
      }
      const nickname = this.nickname.trim()
      if (!nickname) {
        uni.showToast({ title: '请输入昵称', icon: 'none' })
        return
      }
      if (nickname === (this.user.nickname || '')) {
        uni.showToast({ title: '昵称没有变化', icon: 'none' })
        return
      }
      this.saving = true
      try {
        const user = await updateProfile(nickname)
        this.applyUser(user)
        this.nickname = user.nickname || ''
        uni.showToast({ title: '昵称已更新', icon: 'success' })
      } catch (e) {
        // request 已统一处理错误提示
      } finally {
        this.saving = false
      }
    },
    async changePwd() {
      if (this.changingPwd) {
        return
      }
      if (!this.pwd.oldPassword) {
        uni.showToast({ title: '请输入原密码', icon: 'none' })
        return
      }
      if (this.pwd.newPassword.length < 6 || this.pwd.newPassword.length > 32) {
        uni.showToast({ title: '新密码长度需为 6–32 位', icon: 'none' })
        return
      }
      if (this.pwd.newPassword !== this.pwd.confirmPassword) {
        uni.showToast({ title: '两次输入的新密码不一致', icon: 'none' })
        return
      }
      if (this.pwd.newPassword === this.pwd.oldPassword) {
        uni.showToast({ title: '新密码不能与原密码相同', icon: 'none' })
        return
      }
      this.changingPwd = true
      try {
        await changePassword({
          oldPassword: this.pwd.oldPassword,
          newPassword: this.pwd.newPassword
        })
        this.pwd = { oldPassword: '', newPassword: '', confirmPassword: '' }
        uni.showToast({ title: '密码修改成功', icon: 'success' })
      } catch (e) {
        // request 已统一处理错误提示
      } finally {
        this.changingPwd = false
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

.profile-card {
  display: flex;
  align-items: center;
  padding: 34rpx 30rpx;
  border-radius: 34rpx;
  background: linear-gradient(135deg, #2f5bea 0%, #5d7dfa 100%);
  color: #ffffff;
  box-shadow: 0 24rpx 50rpx rgba(47, 91, 234, 0.22);
}

.avatar-wrap {
  width: 138rpx;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.avatar-image,
.avatar-placeholder {
  width: 112rpx;
  height: 112rpx;
  border-radius: 50%;
  border: 5rpx solid rgba(255, 255, 255, 0.7);
  box-sizing: border-box;
}

.avatar-placeholder {
  background: rgba(255, 255, 255, 0.18);
  color: #ffffff;
  font-size: 44rpx;
  font-weight: 700;
  line-height: 102rpx;
  text-align: center;
}

.avatar-edit {
  margin-top: 10rpx;
  font-size: 20rpx;
  color: rgba(255, 255, 255, 0.86);
  white-space: nowrap;
}

.profile-main {
  flex: 1;
  min-width: 0;
  margin-left: 20rpx;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.profile-name {
  font-size: 38rpx;
  font-weight: 700;
  line-height: 1.4;
}

.profile-handle {
  margin-top: 6rpx;
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.76);
}

.role-pill {
  margin-top: 14rpx;
  padding: 6rpx 18rpx;
  border-radius: 999rpx;
  background: rgba(255, 255, 255, 0.18);
  font-size: 22rpx;
}

.tip-strip {
  display: flex;
  align-items: center;
  margin: 20rpx 4rpx 0;
  font-size: 22rpx;
  color: #8a94a8;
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
}

.field {
  margin-bottom: 22rpx;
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
  padding: 0 26rpx;
  border-radius: 22rpx;
  background: #f6f8fc;
  border: 2rpx solid #eef1f7;
  display: flex;
  align-items: center;
}

.input {
  width: 100%;
  height: 84rpx;
  font-size: 28rpx;
  color: #172033;
}

.readonly-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 18rpx 4rpx 0;
  margin-bottom: 20rpx;
  font-size: 24rpx;
}

.readonly-label {
  color: #8a94a8;
}

.readonly-value {
  color: #374151;
  font-weight: 600;
}

.primary-btn,
.secondary-btn {
  display: block;
  width: 100%;
  height: 90rpx;
  line-height: 90rpx;
  border-radius: 24rpx;
  font-size: 28rpx;
  font-weight: 700;
}

.primary-btn {
  background: linear-gradient(135deg, #2f5bea 0%, #5d7dfa 100%);
  color: #ffffff;
  box-shadow: 0 14rpx 26rpx rgba(47, 91, 234, 0.2);
}

.secondary-btn {
  background: #eef3ff;
  color: #2f5bea;
}

.primary-btn::after,
.secondary-btn::after {
  border: none;
}

.primary-btn[disabled],
.secondary-btn[disabled] {
  opacity: 0.7;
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
