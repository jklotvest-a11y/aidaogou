<script setup>
import { Lock, User, View } from '@element-plus/icons-vue'
import { reactive, ref } from 'vue'
import { http } from '../api'

const visible = defineModel({ type: Boolean, default: false })
const emit = defineEmits(['success'])
const form = reactive({ username: '', password: '', remember: true })
const loading = ref(false)
const error = ref('')

async function submit () {
  if (!form.username || !form.password) { error.value = '请输入账号和密码'; return }
  loading.value = true; error.value = ''
  try {
    const { data } = await http.post('/auth/login', form)
    if (data.code !== 0) throw new Error(data.message)
    localStorage.setItem('aidaogou_token', data.data.token)
    emit('success', data.data)
    visible.value = false
  } catch (e) {
    // 本地前端演示不阻断体验；配置 VITE_API_BASE_URL 后会优先使用真实后端。
    if (import.meta.env.VITE_DEMO_MODE === 'true') {
      localStorage.setItem('aidaogou_token', 'demo-token')
      emit('success', { token: 'demo-token', role: form.username === 'admin' ? 'ADMIN' : 'USER', demo: true })
      visible.value = false
    } else error.value = e.response?.data?.message || '登录服务暂不可用，请稍后重试'
  } finally { loading.value = false }
}
</script>

<template>
  <el-dialog v-model="visible" class="login-dialog" :show-close="false" :close-on-click-modal="true" width="760px" align-center>
    <section class="login-showcase">
      <img src="/assets/ai-shopping-hero.png" alt="AI 导购精选商品" />
      <div class="login-shade"></div>
      <div class="showcase-content">
        <div class="login-brand"><span>🤖</span><div><b>智选商城</b><small>AI SHOPPING ASSISTANT</small></div></div>
        <p class="signal">● 你的专属智能导购</p>
        <h1>不只是搜索商品<br /><em>更懂你的每次选择</em></h1>
        <p class="showcase-copy">说出需求，AI 将结合预算、偏好、库存和真实评价，为你筛选更合适的商品。</p>
        <div class="mini-card"><div class="mini-head"><span>🤖</span><div><b>为你筛选 3 款高匹配商品</b><small>已综合预算、使用场景与真实库存</small></div></div><div class="mini-product"><span>AirSound Pro</span><b>¥699</b></div><div class="mini-product"><span>CloudBook 3</span><b>¥529</b></div></div>
        <div class="feature-line">✓ 个性推荐　✓ 智能比价　✓ 售前售后问答</div>
      </div>
    </section>
    <section class="login-form-wrap">
      <div class="welcome">WELCOME BACK</div><h2>登录智选商城</h2><p>开启更高效、更懂你的智能购物体验</p>
      <el-form @submit.prevent="submit"><label>账号</label><el-input v-model="form.username" size="large" placeholder="请输入商城账号" :prefix-icon="User" autocomplete="username" /><label>密码</label><el-input v-model="form.password" size="large" type="password" show-password placeholder="请输入登录密码" :prefix-icon="Lock" autocomplete="current-password" @keyup.enter="submit" /><p v-if="error" class="login-error">{{ error }}</p><el-button class="login-submit" type="primary" size="large" :loading="loading" @click="submit">进入商城 →</el-button></el-form>
      <div class="login-divider">新用户</div><p class="signup">还没有商城账号？ <a href="javascript:void(0)">立即注册</a></p><p class="safe">● 账号信息已加密保护，请放心登录</p>
    </section>
  </el-dialog>
</template>
