<script setup>
import { ArrowRight, Lock, User } from '@element-plus/icons-vue'
import { reactive, ref } from 'vue'
import { http } from '../api'

const emit = defineEmits(['success'])
const form = reactive({ username: '', password: '' })
const loading = ref(false)
const error = ref(new URLSearchParams(window.location.search).get('reason') === 'session-expired'
  ? '登录状态已失效，请重新登录'
  : '')

async function submit () {
  if (!form.username.trim() || !form.password.trim()) {
    error.value = '请输入账号和密码'
    return
  }
  error.value = ''
  loading.value = true
  try {
    const { data } = await http.post('/auth/login', form)
    if (data.code !== 0) throw new Error(data.message)
    localStorage.setItem('aidaogou_token', data.data.token)
    localStorage.setItem('aidaogou_role', data.data.role)
    emit('success', data.data)
  } catch (requestError) {
    if (import.meta.env.VITE_DEMO_MODE !== 'true') {
      error.value = requestError.response?.data?.message || '登录服务暂不可用，请稍后重试'
      return
    }
    await new Promise(resolve => window.setTimeout(resolve, 180))
    const role = form.username.trim().toLowerCase() === 'admin' ? 'ADMIN' : 'USER'
    localStorage.setItem('aidaogou_token', 'demo-token')
    localStorage.setItem('aidaogou_role', role)
    emit('success', { token: 'demo-token', role, demo: true })
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <main class="login-page">
    <section class="login-shell">
      <section class="login-showcase">
        <img src="/assets/ai-shopping-hero.png" alt="AI 导购精选商品" />
        <div class="login-shade"></div>
        <div class="showcase-content">
          <div class="login-brand"><span class="brand-bot">🤖</span><div><b>智选商城</b><small>AI SHOPPING ASSISTANT</small></div></div>
          <p class="signal">● 你的专属智能导购</p>
          <h1>不只是搜索商品<br /><em>更懂你的每次选择</em></h1>
          <p class="showcase-copy">说出需求，AI 将结合预算、偏好、库存和真实评价，为你筛选更合适的商品。</p>
          <div class="mini-card"><div class="mini-prompt">预算 800 元，想买一款通勤降噪耳机</div><div class="mini-head"><span class="mini-bot">🤖</span><div><b>为你精选 3 款高匹配商品</b><small>已综合降噪效果、续航和 2,680 条评价</small></div></div><div class="mini-product"><span class="mini-product-icon cyan">降噪</span><span>AirSound Pro</span><b>¥699</b><small>96% 匹配</small></div><div class="mini-product"><span class="mini-product-icon violet">轻盈</span><span>CloudBuds 3</span><b>¥529</b><small>92% 匹配</small></div></div>
          <div class="feature-line">✓ 个性推荐　 ✓ 智能比价　 ✓ 售前售后问答</div>
        </div>
      </section>
      <section class="login-form-wrap">
        <div class="welcome">WELCOME BACK</div>
        <h2>登录智选商城</h2>
        <p class="login-lead">开启更高效、更懂你的智能购物体验</p>
        <form autocomplete="off" @submit.prevent="submit">
          <label for="login-account">账号</label>
          <el-input id="login-account" v-model="form.username" size="large" placeholder="请输入商城账号" :prefix-icon="User" autocomplete="off" />
          <label for="login-password">密码</label>
          <el-input id="login-password" v-model="form.password" size="large" type="password" show-password placeholder="请输入登录密码" :prefix-icon="Lock" autocomplete="new-password" />
          <p v-if="error" class="login-error">{{ error }}</p>
          <el-button native-type="submit" class="login-submit" type="primary" size="large" :loading="loading">进入商城 <el-icon><ArrowRight /></el-icon></el-button>
        </form>
        <div class="login-divider">新用户</div>
        <p class="signup">测试账号：<b>aaa / 123456</b>（管理员：<b>admin / 123456</b>）</p>
        <p class="safe"><span>●</span> 登录后数据会写入本地 MySQL 数据库</p>
      </section>
    </section>
  </main>
</template>
