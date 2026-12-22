<template>
  <view class="page">
    <view class="brand-area">
      <view class="brand-mark">研</view>
      <text class="brand-title">考研择校助手</text>
      <text class="brand-sub">大模型驱动的择校与备考辅助系统</text>
    </view>

    <view class="card">
      <view class="card-head">
        <text class="card-title">欢迎回来</text>
        <text class="card-sub">登录学生端，继续你的备考计划</text>
      </view>

      <view class="field">
        <text class="label">用户名</text>
        <view class="input-wrap">
          <input
            v-model="form.username"
            class="input"
            placeholder="请输入用户名"
            placeholder-style="color: #b9c1d1"
            maxlength="20"
          />
        </view>
      </view>

      <view class="field">
        <text class="label">密码</text>
        <view class="input-wrap">
          <input
            v-model="form.password"
            class="input"
            password
            placeholder="请输入密码"
            placeholder-style="color: #b9c1d1"
            maxlength="32"
            confirm-type="done"
            @confirm="handleLogin"
          />
        </view>
      </view>

      <button
        class="primary-btn"
        :loading="loading"
        :disabled="loading"
        @tap="handleLogin"
      >
        {{ loading ? '登录中...' : '登录' }}
      </button>

      <view class="switch-row">
        <text class="muted">还没有账号？</text>
        <text class="link" @tap="goRegister">立即注册</text>
      </view>
    </view>

    <view class="demo-tip">
      <text class="demo-title">演示账号</text>
      <text class="demo-line">student / 123456</text>
    </view>

    <text class="footer">毕业设计 · 学生端登录模块</text>
  </view>
</template>

<script>
import { login } from '@/api/auth'
import { getToken, setSession } from '@/utils/auth'

export default {
  data() {
    return {
      form: {
        username: '',
        password: ''
      },
      loading: false
    }
  },
  onLoad() {
    if (getToken()) {
      uni.reLaunch({ url: '/pages/index/index' })
    }
  },
  methods: {
    async handleLogin() {
      if (this.loading) {
        return
      }
      const username = this.form.username.trim()
      if (!username) {
        uni.showToast({ title: '请输入用户名', icon: 'none' })
        return
      }
      if (!this.form.password) {
        uni.showToast({ title: '请输入密码', icon: 'none' })
        return
      }

      this.loading = true
      try {
        const data = await login({
          username,
          password: this.form.password
        })
        setSession(data)
        uni.showToast({ title: '登录成功', icon: 'success' })
        setTimeout(() => {
          uni.reLaunch({ url: '/pages/index/index' })
        }, 250)
      } catch (e) {
        // request 已统一提示错误，这里只负责恢复按钮状态
      } finally {
        this.loading = false
      }
    },
    goRegister() {
      uni.navigateTo({ url: '/pages/register/register' })
    }
  }
}
</script>

<style scoped>
.page {
  min-height: 100vh;
  padding: 80rpx 32rpx 60rpx;
  background: linear-gradient(180deg, #eaf0ff 0%, #f4f6fb 46%, #f4f6fb 100%);
  box-sizing: border-box;
}

.brand-area {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-bottom: 56rpx;
}

.brand-mark {
  width: 108rpx;
  height: 108rpx;
  border-radius: 32rpx;
  background: linear-gradient(135deg, #2f5bea 0%, #6a8dff 100%);
  color: #ffffff;
  font-size: 48rpx;
  font-weight: 700;
  line-height: 108rpx;
  text-align: center;
  box-shadow: 0 20rpx 40rpx rgba(47, 91, 234, 0.25);
}

.brand-title {
  display: block;
  margin-top: 24rpx;
  font-size: 42rpx;
  font-weight: 700;
  color: #172033;
}

.brand-sub {
  display: block;
  margin-top: 10rpx;
  font-size: 24rpx;
  color: #7c879b;
}

.card {
  background: #ffffff;
  border-radius: 32rpx;
  padding: 40rpx 32rpx 34rpx;
  box-shadow: 0 24rpx 60rpx rgba(31, 45, 80, 0.08);
}

.card-head {
  display: flex;
  flex-direction: column;
  margin-bottom: 30rpx;
}

.card-title {
  font-size: 34rpx;
  font-weight: 700;
  color: #172033;
}

.card-sub {
  margin-top: 8rpx;
  font-size: 24rpx;
  color: #8a94a8;
}

.field {
  margin-bottom: 26rpx;
}

.label {
  display: block;
  margin-bottom: 12rpx;
  font-size: 24rpx;
  font-weight: 600;
  color: #374151;
}

.input-wrap {
  height: 92rpx;
  padding: 0 26rpx;
  border-radius: 22rpx;
  background: #f6f8fc;
  border: 2rpx solid #eef1f7;
  display: flex;
  align-items: center;
}

.input {
  width: 100%;
  height: 88rpx;
  font-size: 28rpx;
  color: #172033;
}

.primary-btn {
  display: block;
  width: 100%;
  margin-top: 12rpx;
  height: 94rpx;
  line-height: 94rpx;
  border-radius: 24rpx;
  background: linear-gradient(135deg, #2f5bea 0%, #5d7dfa 100%);
  color: #ffffff;
  font-size: 30rpx;
  font-weight: 700;
  box-shadow: 0 16rpx 30rpx rgba(47, 91, 234, 0.22);
}

.primary-btn::after {
  border: none;
}

.primary-btn[disabled] {
  opacity: 0.7;
}

.switch-row {
  display: flex;
  justify-content: center;
  align-items: center;
  margin-top: 28rpx;
}

.muted {
  font-size: 24rpx;
  color: #8a94a8;
}

.link {
  margin-left: 8rpx;
  font-size: 24rpx;
  font-weight: 600;
  color: #2f5bea;
}

.demo-tip {
  margin-top: 28rpx;
  padding: 22rpx 26rpx;
  border-radius: 22rpx;
  background: rgba(255, 255, 255, 0.72);
  border: 1rpx solid #e3e9f5;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.demo-title {
  font-size: 22rpx;
  color: #8a94a8;
}

.demo-line {
  font-size: 24rpx;
  font-weight: 600;
  color: #374151;
}

.footer {
  display: block;
  margin-top: 44rpx;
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
