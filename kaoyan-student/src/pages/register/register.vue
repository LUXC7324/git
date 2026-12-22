<template>
  <view class="page">
    <view class="brand-area">
      <view class="brand-mark">研</view>
      <text class="brand-title">创建学生账号</text>
      <text class="brand-sub">注册后即可开始择校与备考</text>
    </view>

    <view class="card">
      <view class="card-head">
        <text class="card-title">注册</text>
        <text class="card-sub">用户名 3–20 位，密码至少 6 位</text>
      </view>

      <view class="field">
        <text class="label">用户名</text>
        <view class="input-wrap">
          <input
            v-model="form.username"
            class="input"
            placeholder="3–20 位，登录时使用"
            placeholder-style="color: #b9c1d1"
            maxlength="20"
          />
        </view>
      </view>

      <view class="field">
        <text class="label">昵称（选填）</text>
        <view class="input-wrap">
          <input
            v-model="form.nickname"
            class="input"
            placeholder="不填则默认使用用户名"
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
            placeholder="至少 6 位"
            placeholder-style="color: #b9c1d1"
            maxlength="32"
          />
        </view>
      </view>

      <view class="field">
        <text class="label">确认密码</text>
        <view class="input-wrap">
          <input
            v-model="form.confirmPassword"
            class="input"
            password
            placeholder="请再次输入密码"
            placeholder-style="color: #b9c1d1"
            maxlength="32"
            confirm-type="done"
            @confirm="handleRegister"
          />
        </view>
      </view>

      <button
        class="primary-btn"
        :loading="loading"
        :disabled="loading"
        @tap="handleRegister"
      >
        {{ loading ? '注册中...' : '注册并进入' }}
      </button>

      <view class="switch-row">
        <text class="muted">已有账号？</text>
        <text class="link" @tap="goLogin">返回登录</text>
      </view>
    </view>

    <text class="footer">毕业设计 · 学生端登录模块</text>
  </view>
</template>

<script>
import { register } from '@/api/auth'
import { getToken, setSession } from '@/utils/auth'

export default {
  data() {
    return {
      form: {
        username: '',
        nickname: '',
        password: '',
        confirmPassword: ''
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
    async handleRegister() {
      if (this.loading) {
        return
      }
      const username = this.form.username.trim()
      const nickname = this.form.nickname.trim()
      if (username.length < 3 || username.length > 20) {
        uni.showToast({ title: '用户名需为 3–20 位', icon: 'none' })
        return
      }
      if (this.form.password.length < 6) {
        uni.showToast({ title: '密码至少 6 位', icon: 'none' })
        return
      }
      if (this.form.password !== this.form.confirmPassword) {
        uni.showToast({ title: '两次输入的密码不一致', icon: 'none' })
        return
      }

      this.loading = true
      try {
        const data = await register({
          username,
          password: this.form.password,
          nickname: nickname || username
        })
        setSession(data)
        uni.showToast({ title: '注册成功', icon: 'success' })
        setTimeout(() => {
          uni.reLaunch({ url: '/pages/index/index' })
        }, 250)
      } catch (e) {
        // request 已统一提示错误，这里只恢复按钮状态
      } finally {
        this.loading = false
      }
    },
    goLogin() {
      uni.navigateBack({
        delta: 1,
        fail: () => {
          uni.redirectTo({ url: '/pages/login/login' })
        }
      })
    }
  }
}
</script>

<style scoped>
.page {
  min-height: 100vh;
  padding: 60rpx 32rpx 60rpx;
  background: linear-gradient(180deg, #eaf0ff 0%, #f4f6fb 46%, #f4f6fb 100%);
  box-sizing: border-box;
}

.brand-area {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-bottom: 40rpx;
}

.brand-mark {
  width: 96rpx;
  height: 96rpx;
  border-radius: 30rpx;
  background: linear-gradient(135deg, #2f5bea 0%, #6a8dff 100%);
  color: #ffffff;
  font-size: 42rpx;
  font-weight: 700;
  line-height: 96rpx;
  text-align: center;
  box-shadow: 0 18rpx 36rpx rgba(47, 91, 234, 0.25);
}

.brand-title {
  display: block;
  margin-top: 20rpx;
  font-size: 38rpx;
  font-weight: 700;
  color: #172033;
}

.brand-sub {
  display: block;
  margin-top: 8rpx;
  font-size: 24rpx;
  color: #7c879b;
}

.card {
  background: #ffffff;
  border-radius: 32rpx;
  padding: 36rpx 32rpx 30rpx;
  box-shadow: 0 24rpx 60rpx rgba(31, 45, 80, 0.08);
}

.card-head {
  display: flex;
  flex-direction: column;
  margin-bottom: 24rpx;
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

.primary-btn {
  display: block;
  width: 100%;
  margin-top: 10rpx;
  height: 92rpx;
  line-height: 92rpx;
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
  margin-top: 24rpx;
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
