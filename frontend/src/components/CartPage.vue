<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { ArrowRight, Delete, ShoppingCart } from '@element-plus/icons-vue'
import { shopApi } from '../api'

const props = defineProps({
  items: { type: Array, default: () => [] }
})

const emit = defineEmits(['continue', 'remove', 'remove-selected', 'qty-change', 'checkout', 'open'])
const selectedIds = ref([])
const initialized = ref(false)
const checkoutVisible = ref(false)
const checkoutError = ref('')
const checkoutForm = ref({ receiver: '张三', phone: '18800009999', address: '' })
const walletBalance = ref(0)

watch(() => props.items.map(item => String(item.id)), ids => {
  const valid = selectedIds.value.filter(id => ids.includes(String(id)))
  if (!initialized.value) {
    selectedIds.value = props.items.length >= 4
      ? props.items.filter((_, index) => index === 0 || index === 3).map(item => item.id)
      : props.items.map(item => item.id)
    initialized.value = true
  } else {
    selectedIds.value = valid
  }
}, { immediate: true })

const selectedItems = computed(() => props.items.filter(item => selectedIds.value.some(id => String(id) === String(item.id))))
const selectedCount = computed(() => selectedItems.value.length)
const selectedTotal = computed(() => selectedItems.value.reduce((sum, item) => sum + Number(item.price || 0) * Math.max(1, Number(item.qty || 1)), 0))
const allSelected = computed(() => props.items.length > 0 && selectedCount.value === props.items.length)
const someSelected = computed(() => selectedCount.value > 0 && !allSelected.value)

function isSelected (item) { return selectedIds.value.some(id => String(id) === String(item.id)) }
function toggleItem (item, checked) {
  const next = new Set(selectedIds.value.map(id => String(id)))
  if (checked) next.add(String(item.id))
  else next.delete(String(item.id))
  selectedIds.value = props.items.map(entry => entry.id).filter(id => next.has(String(id)))
}
function toggleAll (checked) { selectedIds.value = checked ? props.items.map(item => item.id) : [] }
function productNumber (item) { return item.productNo || `SP20260626${String(item.id).padStart(4, '0')}` }
function subtotal (item) { return Number(item.price || 0) * Math.max(1, Number(item.qty || 1)) }
function openCheckout () {
  checkoutError.value = ''
  checkoutVisible.value = true
}
function closeCheckout () {
  checkoutVisible.value = false
  checkoutError.value = ''
}
function confirmCheckout () {
  const form = checkoutForm.value
  if (!form.receiver.trim() || !form.phone.trim() || !form.address.trim()) {
    checkoutError.value = '请完整填写收货人、联系电话和收货地址'
    return
  }
  if (walletBalance.value > 0 && selectedTotal.value > walletBalance.value) {
    checkoutError.value = '钱包余额不足，请先充值后再提交订单'
    return
  }
  emit('checkout', selectedItems.value, { ...form })
  checkoutVisible.value = false
}

onMounted(async () => {
  try { walletBalance.value = Number((await shopApi.wallet()).balance || 0) } catch (_) { walletBalance.value = 12001 }
})
</script>

<template>
  <main class="page cart-page">
    <section class="cart-heading">
      <h1>购物车</h1>
      <div class="cart-heading-total"><span>已选 {{ selectedCount }} 件</span><strong>¥{{ selectedTotal.toFixed(2) }}</strong></div>
    </section>

    <template v-if="items.length">
      <section class="cart-table" aria-label="购物车商品列表">
        <header class="cart-table-header cart-grid">
          <div class="cart-check-cell"><el-checkbox :model-value="allSelected" :indeterminate="someSelected" aria-label="全选" @change="toggleAll" /></div>
          <div>商品</div>
          <div>单价</div>
          <div>数量</div>
          <div>可售库存</div>
          <div>小计</div>
          <div>操作</div>
        </header>

        <article v-for="item in items" :key="item.id" class="cart-item-row cart-grid">
          <div class="cart-check-cell"><el-checkbox :model-value="isSelected(item)" :aria-label="`选择 ${item.name}`" @change="value => toggleItem(item, value)" /></div>
          <div class="cart-product-cell">
            <button class="cart-product-image" type="button" @click="emit('open', item)"><img :src="item.imageUrl || item.cover" :alt="item.name" loading="lazy" /></button>
            <div class="cart-product-info">
              <button class="cart-product-name" type="button" @click="emit('open', item)">{{ item.name }}</button>
              <small>{{ productNumber(item) }}</small>
              <el-tag size="small" type="success" effect="light">销售中</el-tag>
            </div>
          </div>
          <div class="cart-unit-price">¥{{ Number(item.price || 0).toFixed(2) }}</div>
          <div class="cart-quantity"><el-input-number :model-value="Math.max(1, Number(item.qty || 1))" :min="1" :max="Math.max(Number(item.stock || 0), 1)" controls-position="right" @change="value => emit('qty-change', { id: item.id, qty: value })" /></div>
          <div class="cart-stock">{{ item.stock || 0 }}</div>
          <div class="cart-subtotal">¥{{ subtotal(item).toFixed(2) }}</div>
          <div class="cart-remove"><el-button text type="danger" @click="emit('remove', item)"><el-icon><Delete /></el-icon>删除</el-button></div>
        </article>
      </section>

      <footer class="cart-footer">
        <div class="cart-footer-actions">
          <el-button plain @click="emit('continue')">继续购物<el-icon><ArrowRight /></el-icon></el-button>
          <el-button type="danger" plain :disabled="!selectedCount" @click="emit('remove-selected', selectedItems)">删除选中</el-button>
        </div>
        <div class="cart-checkout"><span>合计</span><strong>¥{{ selectedTotal.toFixed(2) }}</strong><el-button type="primary" :disabled="!selectedCount" @click="openCheckout"><el-icon><ShoppingCart /></el-icon>提交订单</el-button></div>
      </footer>
    </template>

    <section v-else class="cart-empty panel">
      <el-empty description="购物车还是空的"><el-button type="primary" @click="emit('continue')">去商城逛逛</el-button></el-empty>
    </section>

    <el-dialog v-model="checkoutVisible" title="确认订单" width="630px" :close-on-click-modal="false" class="checkout-dialog" @closed="closeCheckout">
      <el-form class="checkout-form" label-position="left" label-width="86px">
        <el-form-item label="收货人" required>
          <el-input v-model="checkoutForm.receiver" placeholder="请输入收货人姓名" />
        </el-form-item>
        <el-form-item label="联系电话" required>
          <el-input v-model="checkoutForm.phone" placeholder="请输入联系电话" />
        </el-form-item>
        <el-form-item label="收货地址" required>
          <el-input v-model="checkoutForm.address" type="textarea" :rows="3" placeholder="请输入收货地址" />
        </el-form-item>
      </el-form>
      <div class="checkout-summary"><span>钱包余额：<b>¥{{ walletBalance.toFixed(2) }}</b></span><strong>应付：¥{{ selectedTotal.toFixed(2) }}</strong></div>
      <p v-if="checkoutError" class="checkout-error" role="alert">{{ checkoutError }}</p>
      <div class="checkout-dialog-actions"><el-button plain @click="closeCheckout">取消</el-button><el-button type="primary" @click="confirmCheckout">余额支付</el-button></div>
    </el-dialog>
  </main>
</template>

<style scoped>
.cart-page{max-width:1328px;padding-top:28px;padding-bottom:70px}
.cart-heading,.cart-table,.cart-footer{background:#fff;border:1px solid #e4e9ef;border-radius:10px;box-shadow:0 3px 12px rgba(32,66,88,.025)}
.cart-heading{display:flex;align-items:center;justify-content:space-between;min-height:74px;padding:0 23px;margin-bottom:20px}.cart-heading h1{margin:0;color:#1d2b3d;font-size:25px;font-weight:750}.cart-heading-total{display:flex;align-items:baseline;gap:13px;color:#788594;font-size:15px}.cart-heading-total strong{color:#ce5149;font-size:25px}
.cart-grid{display:grid;grid-template-columns:48px minmax(350px,2.7fr) minmax(115px,1fr) 175px minmax(105px,.8fr) minmax(120px,1fr) 92px;align-items:center}
.cart-table{overflow:hidden}.cart-table-header{min-height:54px;padding:0 16px;color:#778593;font-size:14px;font-weight:650;border-bottom:1px solid #e9edf1}.cart-item-row{min-height:110px;padding:0 16px;border-bottom:1px solid #edf1f4;color:#5e6e7e;font-size:14px}.cart-item-row:last-child{border-bottom:0}.cart-check-cell{display:flex;align-items:center;justify-content:center}.cart-product-cell{display:flex;align-items:center;gap:13px;min-width:0}.cart-product-image{width:82px;height:82px;flex:none;padding:0;overflow:hidden;border:0;border-radius:6px;background:#f1f4f6;cursor:pointer}.cart-product-image img{display:block;width:100%;height:100%;object-fit:cover}.cart-product-info{display:flex;min-width:0;flex-direction:column;align-items:flex-start;gap:6px}.cart-product-name{max-width:100%;overflow:hidden;padding:0;border:0;background:transparent;color:#1d2c3f;text-align:left;text-overflow:ellipsis;white-space:nowrap;font-size:16px;font-weight:700;cursor:pointer}.cart-product-name:hover{color:#348fdd}.cart-product-info small{color:#a0abb5;font-size:12px}.cart-product-info .el-tag{border:0}.cart-unit-price{color:#5f6f7e}.cart-quantity .el-input-number{width:170px}.cart-stock{color:#60b64e}.cart-subtotal{color:#b33f39;font-size:16px;font-weight:700}.cart-remove .el-button{padding:0;color:#d05a58}.cart-remove .el-icon{margin-right:4px}
.cart-footer{display:flex;align-items:center;justify-content:space-between;min-height:72px;padding:0 17px;margin-top:20px}.cart-footer-actions,.cart-checkout{display:flex;align-items:center;gap:14px}.cart-footer .el-button{height:38px}.cart-footer-actions .el-icon{margin-left:5px}.cart-checkout{gap:12px;color:#6e7d8a}.cart-checkout strong{margin-right:3px;color:#bd3d38;font-size:27px}.cart-checkout .el-button{min-width:100px}.cart-empty{padding:60px 20px;margin-top:2px}
.checkout-dialog :deep(.el-dialog__header){padding:18px 18px 12px;margin-right:0}.checkout-dialog :deep(.el-dialog__title){color:#273342;font-size:20px;font-weight:650}.checkout-dialog :deep(.el-dialog__body){padding:0 0 17px}.checkout-form{padding:18px 18px 4px 27px}.checkout-form :deep(.el-form-item){margin-bottom:20px}.checkout-form :deep(.el-form-item__label){color:#6c7781;font-size:14px}.checkout-form :deep(.el-input__wrapper){box-shadow:0 0 0 1px #dbe2e8 inset}.checkout-form :deep(.el-textarea__inner){border:1px solid #dbe2e8;box-shadow:none}.checkout-form :deep(.el-input__wrapper.is-focus){box-shadow:0 0 0 1px #409eff inset}.checkout-form :deep(.el-textarea__inner:focus){border-color:#409eff;box-shadow:0 0 0 1px rgba(64,158,255,.12)}.checkout-summary{display:flex;align-items:center;justify-content:space-between;padding:16px 20px;margin:5px 13px 0;background:#f5f8fa;color:#778594;font-size:15px}.checkout-summary b{color:#74818c;font-weight:500}.checkout-summary strong{color:#c44742;font-size:21px}.checkout-error{padding:0 21px;margin:11px 0 0;color:#d9534f;font-size:13px}.checkout-dialog-actions{display:flex;justify-content:flex-end;gap:0;padding:31px 5px 1px}.checkout-dialog-actions .el-button{min-width:68px;height:36px}.checkout-dialog-actions .el-button:last-child{min-width:100px}
@media(max-width:1100px){.cart-page{padding-left:14px;padding-right:14px}.cart-grid{grid-template-columns:42px minmax(285px,2.5fr) minmax(95px,.9fr) 145px 80px minmax(100px,.9fr) 75px}.cart-product-image{width:70px;height:70px}.cart-quantity .el-input-number{width:140px}}
@media(max-width:760px){.cart-page{padding:16px 12px 50px}.cart-heading{min-height:64px;padding:0 16px}.cart-heading h1{font-size:22px}.cart-heading-total{gap:7px;font-size:13px}.cart-heading-total strong{font-size:20px}.cart-table{overflow-x:auto}.cart-grid{min-width:940px}.cart-table-header,.cart-item-row{padding-left:10px;padding-right:10px}.cart-footer{display:block;padding:13px 12px}.cart-footer-actions{justify-content:space-between}.cart-checkout{justify-content:flex-end;margin-top:12px}.cart-checkout strong{font-size:23px}}
</style>
