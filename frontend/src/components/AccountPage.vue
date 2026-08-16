<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { shopApi } from '../api'

const PROFILE_KEY = 'aidaogou_profile'
const ADDRESS_KEY = 'aidaogou_addresses'

const defaultProfile = {
  account: 'aaa',
  name: '张三',
  phone: '18800009999',
  email: 'buyer@aishop.com'
}

const defaultAddresses = [
  {
    id: 1,
    receiver: '张晓然',
    phone: '18800009999',
    address: '浙江省杭州市西湖区文三路 168 号未来科技大厦 8 层',
    postalCode: '310000',
    isDefault: true
  },
  {
    id: 2,
    receiver: '张晓然',
    phone: '18800009999',
    address: '上海市 上海市 浦东新区 张江高科园区商城公寓 3 幢 1202 室',
    postalCode: '200120',
    isDefault: false
  }
]

function readJson (key, fallback) {
  try {
    const parsed = JSON.parse(localStorage.getItem(key) || 'null')
    return parsed && typeof parsed === 'object' ? parsed : fallback
  } catch {
    return fallback
  }
}

const profile = ref({ ...defaultProfile, ...readJson(PROFILE_KEY, {}) })
const addresses = ref(Array.isArray(readJson(ADDRESS_KEY, null)) ? readJson(ADDRESS_KEY, null) : defaultAddresses)
const addressDialogVisible = ref(false)
const editingAddressId = ref(null)
const addressForm = ref({ receiver: '', phone: '', address: '', postalCode: '', isDefault: false })
const addressFormError = ref('')

const defaultAddress = computed(() => addresses.value.find(item => item.isDefault) || addresses.value[0])

async function saveProfile () {
  try { profile.value = await shopApi.updateProfile(profile.value); localStorage.setItem(PROFILE_KEY, JSON.stringify(profile.value)); ElMessage.success('个人资料已保存') }
  catch (error) { ElMessage.error(error.message || '保存失败') }
}

function resetAddressForm () {
  addressForm.value = {
    receiver: profile.value.name || '张三',
    phone: profile.value.phone || '',
    address: '',
    postalCode: '',
    isDefault: addresses.value.length === 0
  }
  addressFormError.value = ''
}

function openAddressEditor (address = null) {
  editingAddressId.value = address?.id || null
  if (address) {
    addressForm.value = { ...address }
    addressFormError.value = ''
  } else {
    resetAddressForm()
  }
  addressDialogVisible.value = true
}

async function saveAddress () {
  const form = addressForm.value
  if (!form.receiver || !form.phone || !form.address) {
    addressFormError.value = '请填写收货人、联系电话和详细地址'
    return
  }
  const next = { ...form, ...(editingAddressId.value ? { id: editingAddressId.value } : {}), isDefault: Boolean(form.isDefault) }
  try {
    await shopApi.saveAddress(next)
    addresses.value = await shopApi.addresses()
    localStorage.setItem(ADDRESS_KEY, JSON.stringify(addresses.value))
    addressDialogVisible.value = false
    ElMessage.success(editingAddressId.value ? '地址已更新' : '地址已新增')
  } catch (error) { addressFormError.value = error.message || '地址保存失败' }
}

async function setDefault (address) {
  try { await shopApi.saveAddress({ ...address, isDefault: true }); addresses.value = await shopApi.addresses(); localStorage.setItem(ADDRESS_KEY, JSON.stringify(addresses.value)); ElMessage.success('默认地址已更新') }
  catch (error) { ElMessage.error(error.message || '设置默认地址失败') }
}

async function removeAddress (address) {
  try {
    await ElMessageBox.confirm('删除后将无法恢复，确定删除这个地址吗？', '删除地址', { type: 'warning' })
    await shopApi.deleteAddress(address.id)
    addresses.value = await shopApi.addresses()
    localStorage.setItem(ADDRESS_KEY, JSON.stringify(addresses.value))
    ElMessage.success('地址已删除')
  } catch {
    // The user cancelled the confirmation dialog.
  }
}

onMounted(async () => {
  try {
    const [remoteProfile, remoteAddresses] = await Promise.all([shopApi.profile(), shopApi.addresses()])
    profile.value = remoteProfile
    addresses.value = remoteAddresses
  } catch (_) {
    // The stored values remain only as an offline development fallback.
  }
})
</script>

<template>
  <main class="page account-page">
    <section class="account-hero" aria-label="账户概览">
      <div class="account-identity">
        <div class="account-avatar account-avatar-large" aria-label="张三头像"><span class="avatar-dinosaur">🦕</span></div>
        <div>
          <h1>{{ profile.name || '张三' }}</h1>
          <p>普通用户</p>
        </div>
      </div>
      <div class="account-quick-stats">
        <div class="account-stat"><strong>{{ addresses.length }}</strong><span>收货地址</span></div>
        <div class="account-stat"><strong>{{ defaultAddress ? '已设置' : '未设置' }}</strong><span>默认地址</span></div>
      </div>
    </section>

    <section class="account-content-grid">
      <article class="account-card profile-card">
        <header class="account-card-heading">
          <h2>个人资料</h2>
          <p>用于订单收货和售后联系</p>
        </header>
        <form class="profile-form" @submit.prevent="saveProfile">
          <label><span>账号</span><el-input v-model="profile.account" disabled /></label>
          <label><span>姓名</span><el-input v-model="profile.name" /></label>
          <label><span>电话</span><el-input v-model="profile.phone" /></label>
          <label><span>邮箱</span><el-input v-model="profile.email" /></label>
          <div class="profile-actions"><el-button type="primary" native-type="submit">保存资料</el-button></div>
        </form>
      </article>

      <article class="account-card address-card">
        <header class="account-card-heading address-heading">
          <div><h2>收货地址</h2><p>后续提交订单时会优先使用默认地址</p></div>
          <el-button type="primary" plain @click="openAddressEditor()">新增地址</el-button>
        </header>
        <div class="address-list">
          <div v-for="address in addresses" :key="address.id" class="address-item">
            <div class="address-main">
              <div class="address-line address-recipient"><strong>{{ address.receiver }}</strong><span>{{ address.phone }}</span><el-tag v-if="address.isDefault" size="small" type="info" effect="light">默认地址</el-tag></div>
              <p class="address-text">{{ address.address }}</p>
              <p class="address-postal">邮编：{{ address.postalCode || '—' }}</p>
            </div>
            <div class="address-actions">
              <button type="button" class="address-action edit" @click="openAddressEditor(address)">编辑</button>
              <button v-if="!address.isDefault" type="button" class="address-action default" @click="setDefault(address)">设为默认</button>
              <button type="button" class="address-action delete" @click="removeAddress(address)">删除</button>
            </div>
          </div>
          <div v-if="!addresses.length" class="address-empty">还没有收货地址，点击右上角新增一个吧。</div>
        </div>
      </article>
    </section>

    <el-dialog v-model="addressDialogVisible" :title="editingAddressId ? '编辑地址' : '新增地址'" width="560px" destroy-on-close>
      <el-form label-position="top" class="address-form" @submit.prevent="saveAddress">
        <div class="address-form-grid">
          <el-form-item label="收货人" required><el-input v-model="addressForm.receiver" placeholder="请输入收货人姓名" /></el-form-item>
          <el-form-item label="联系电话" required><el-input v-model="addressForm.phone" placeholder="请输入联系电话" /></el-form-item>
        </div>
        <el-form-item label="详细地址" required><el-input v-model="addressForm.address" type="textarea" :rows="3" placeholder="请输入省市区、街道和门牌号" /></el-form-item>
        <div class="address-form-grid">
          <el-form-item label="邮政编码"><el-input v-model="addressForm.postalCode" placeholder="可选" /></el-form-item>
          <el-form-item label="地址设置"><el-checkbox v-model="addressForm.isDefault">设为默认地址</el-checkbox></el-form-item>
        </div>
        <p v-if="addressFormError" class="address-form-error" role="alert">{{ addressFormError }}</p>
      </el-form>
      <template #footer><el-button @click="addressDialogVisible = false">取消</el-button><el-button type="primary" @click="saveAddress">保存地址</el-button></template>
    </el-dialog>
  </main>
</template>

<style scoped>
.account-page{max-width:1328px;padding:28px 0 80px}
.account-hero{min-height:198px;display:flex;align-items:center;justify-content:space-between;padding:27px 38px;background:#edf8fa;border:1px solid #e6f0f2;border-radius:9px;box-shadow:0 5px 15px rgba(44,86,102,.04)}
.account-identity{display:flex;align-items:center;gap:24px}.account-identity h1{margin:0 0 9px;color:#1c2b38;font-size:31px;line-height:1.15}.account-identity p{margin:0;color:#75838d;font-size:16px}
.account-avatar{display:flex;align-items:center;justify-content:center;border-radius:50%;background:#fff;border:8px solid rgba(255,255,255,.95);box-shadow:0 1px 0 rgba(67,105,111,.08);overflow:hidden}.account-avatar-large{width:126px;height:126px}.avatar-dinosaur{font-size:82px;line-height:1;transform:translateY(5px)}
.account-quick-stats{display:flex;gap:14px}.account-stat{width:145px;min-height:106px;padding:27px 20px 18px;background:rgba(255,255,255,.92);border:1px solid #e1ebed;border-radius:9px}.account-stat strong{display:block;margin-bottom:10px;color:#2b756e;font-size:25px;line-height:1.05}.account-stat span{color:#7c8990;font-size:15px}
.account-content-grid{display:grid;grid-template-columns:minmax(420px,476px) minmax(0,1fr);gap:16px;margin-top:18px}.account-card{min-width:0;padding:28px 27px 25px;background:#fff;border:1px solid #e5eaee;border-radius:9px;box-shadow:0 5px 16px rgba(35,64,79,.04)}.account-card-heading{margin-bottom:24px}.account-card-heading h2{margin:0 0 10px;color:#1f2c38;font-size:24px;line-height:1.2}.account-card-heading p{margin:0;color:#77848d;font-size:15px}.address-heading{display:flex;align-items:flex-start;justify-content:space-between;gap:16px}.address-heading .el-button{flex:none;margin-top:-1px}
.profile-form{display:flex;flex-direction:column;gap:17px}.profile-form label{display:grid;grid-template-columns:72px minmax(0,1fr);align-items:center;gap:15px}.profile-form label>span{color:#697680;font-size:15px;text-align:right}.profile-form .el-input{height:39px}.profile-actions{display:flex;justify-content:flex-end;margin-top:5px}.profile-actions .el-button{height:39px;padding:0 19px}
.address-list{display:flex;flex-direction:column;gap:14px}.address-item{display:flex;justify-content:space-between;gap:20px;min-height:139px;padding:23px 20px 19px;border:1px solid #e3e8ec;border-radius:9px;background:#fff}.address-main{min-width:0}.address-line{display:flex;align-items:center;gap:12px}.address-recipient strong{color:#263540;font-size:17px}.address-recipient span{color:#74818b;font-size:15px}.address-recipient .el-tag{border:0;color:#7c8991;background:#f0f5f5}.address-text{margin:15px 0 15px;color:#65737d;font-size:15px;line-height:1.5}.address-postal{margin:0;color:#a0a9b0;font-size:14px}.address-actions{display:flex;align-items:center;gap:16px;flex:none;padding-top:35px}.address-action{border:0;background:transparent;cursor:pointer;font-size:14px;padding:2px 0}.address-action.edit{color:#55a4d5}.address-action.default{color:#68b36b}.address-action.delete{color:#d66e72}.address-action:hover{text-decoration:underline}.address-empty{padding:30px;text-align:center;color:#99a5ad;border:1px dashed #d8e1e5;border-radius:9px}
.address-form{padding:0 4px}.address-form-grid{display:grid;grid-template-columns:1fr 1fr;gap:18px}.address-form .el-form-item{margin-bottom:18px}.address-form-error{margin:0;color:#d9534f;font-size:13px}
@media(max-width:1000px){.account-hero{padding:24px}.account-content-grid{grid-template-columns:1fr}.profile-card,.address-card{width:100%}.account-quick-stats{gap:10px}.account-stat{width:128px}}
@media(max-width:650px){.account-page{padding:16px 12px 50px}.account-hero{display:block;padding:25px 20px}.account-identity{gap:16px}.account-avatar-large{width:90px;height:90px;border-width:6px}.avatar-dinosaur{font-size:58px}.account-identity h1{font-size:26px}.account-identity p{font-size:14px}.account-quick-stats{margin-top:22px}.account-stat{min-height:82px;padding:18px 14px}.account-stat strong{font-size:21px}.account-stat span{font-size:13px}.account-card{padding:22px 18px}.account-card-heading h2{font-size:21px}.profile-form label{grid-template-columns:58px minmax(0,1fr);gap:10px}.profile-form label>span{font-size:13px}.address-heading{display:block}.address-heading .el-button{margin-top:15px}.address-item{display:block;padding:18px 16px}.address-actions{justify-content:flex-end;padding-top:16px}.address-text{font-size:14px}.address-form-grid{grid-template-columns:1fr;gap:0}}
</style>
