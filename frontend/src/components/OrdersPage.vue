<script setup>
import { computed, ref } from 'vue'
import { ArrowRight } from '@element-plus/icons-vue'

const props = defineProps({
  orders: { type: Array, default: () => [] }
})

const emit = defineEmits(['continue', 'review'])
const statusFilter = ref('')
const reviewVisible = ref(false)
const reviewError = ref('')
const reviewTarget = ref(null)
const reviewForm = ref({ rating: 5, content: '', images: '' })

const filteredOrders = computed(() => {
  if (!statusFilter.value) return props.orders
  return props.orders.filter(order => String(order.status || 'COMPLETED') === statusFilter.value)
})

function itemQuantity (item) {
  return Math.max(1, Number(item?.qty || 1))
}

function itemPrice (item) {
  return Number(item?.price || 0)
}

function itemSubtotal (item) {
  return itemPrice(item) * itemQuantity(item)
}

function orderQuantity (order) {
  if (Number.isFinite(Number(order?.totalQty))) return Number(order.totalQty)
  return (order?.items || []).reduce((sum, item) => sum + itemQuantity(item), 0)
}

function orderTotal (order) {
  if (Number.isFinite(Number(order?.total))) return Number(order.total)
  return (order?.items || []).reduce((sum, item) => sum + itemSubtotal(item), 0)
}

function productNumber (item) {
  return item?.productNo || `SP20260626${String(item?.id || '').padStart(4, '0')}`
}

function statusLabel (status) {
  return ({ COMPLETED: '已完成', PENDING: '待支付', CANCELLED: '已取消' })[status] || '已完成'
}

function statusType (status) {
  return status === 'CANCELLED' ? 'danger' : status === 'PENDING' ? 'warning' : 'success'
}

function openReview (order, item) {
  reviewTarget.value = { order, item }
  reviewForm.value = { rating: 5, content: '', images: '' }
  reviewError.value = ''
  reviewVisible.value = true
}

function closeReview () {
  reviewVisible.value = false
  reviewError.value = ''
}

function submitReview () {
  if (!reviewForm.value.content.trim()) {
    reviewError.value = '请填写评价内容'
    return
  }
  if (!reviewTarget.value) return
  emit('review', {
    orderNo: reviewTarget.value.order.orderNo,
    itemId: reviewTarget.value.item.id,
    orderItemId: reviewTarget.value.item.orderItemId || reviewTarget.value.item.id,
    productNo: productNumber(reviewTarget.value.item),
    rating: Number(reviewForm.value.rating || 5),
    content: reviewForm.value.content.trim(),
    images: reviewForm.value.images.trim()
  })
  reviewVisible.value = false
}
</script>

<template>
  <main class="page orders-page">
    <section class="orders-heading">
      <h1>我的订单</h1>
      <el-button plain @click="emit('continue')">
        继续购物
        <el-icon><ArrowRight /></el-icon>
      </el-button>
    </section>

    <section class="orders-filter">
      <el-select v-model="statusFilter" class="orders-status-select" placeholder="全部状态" aria-label="订单状态">
        <el-option label="全部状态" value="" />
        <el-option label="已完成" value="COMPLETED" />
        <el-option label="待支付" value="PENDING" />
        <el-option label="已取消" value="CANCELLED" />
      </el-select>
      <el-button type="primary">查询</el-button>
    </section>

    <section v-if="filteredOrders.length" class="orders-list" aria-label="订单列表">
      <article v-for="order in filteredOrders" :key="order.orderNo" class="order-card">
        <header class="order-card-header">
          <div class="order-header-main">
            <strong>{{ order.orderNo }}</strong>
            <time>{{ order.createdAt }}</time>
          </div>
          <el-tag :type="statusType(order.status)" effect="light">{{ statusLabel(order.status) }}</el-tag>
        </header>

        <div v-for="item in order.items || []" :key="`${order.orderNo}-${item.id}-${item.productNo}`" class="order-item-row">
          <div class="order-product-image">
            <img :src="item.imageUrl || item.cover" :alt="item.name" loading="lazy" />
          </div>
          <div class="order-product-info">
            <h2>{{ item.name }}</h2>
            <p>{{ productNumber(item) }}</p>
            <el-tag size="small" effect="plain">商品</el-tag>
          </div>
          <div class="order-item-price">¥{{ itemPrice(item).toFixed(2) }}</div>
          <div class="order-item-quantity">× {{ itemQuantity(item) }}</div>
          <strong class="order-item-subtotal">¥{{ itemSubtotal(item).toFixed(2) }}</strong>
          <el-button v-if="!item.reviewed" class="order-review-button" type="primary" plain @click="openReview(order, item)">评价</el-button>
          <el-tag v-else class="order-reviewed" type="success" effect="light">已评价</el-tag>
        </div>

        <footer class="order-card-footer">
          <div class="order-recipient">
            <span>{{ order.receiver || '商城用户' }}</span>
            <span>{{ order.phone || '18800009999' }}</span>
            <span>{{ order.address || '浙江省杭州市西湖区文三路 168 号' }}</span>
          </div>
          <div class="order-total">共 {{ orderQuantity(order) }} 件，实付 <strong>¥{{ orderTotal(order).toFixed(2) }}</strong></div>
        </footer>
      </article>
    </section>

    <section v-else class="orders-empty panel">
      <el-empty :description="statusFilter ? '没有符合条件的订单' : '暂无订单，去商城挑选心仪商品吧。'">
        <el-button type="primary" @click="emit('continue')">继续购物</el-button>
      </el-empty>
    </section>

    <el-dialog v-model="reviewVisible" title="商品评价" width="586px" class="review-dialog" :close-on-click-modal="false" @closed="closeReview">
      <div v-if="reviewTarget" class="review-form">
        <div class="review-product">
          <img :src="reviewTarget.item.imageUrl || reviewTarget.item.cover" :alt="reviewTarget.item.name" />
          <div>
            <h2>{{ reviewTarget.item.name }}</h2>
            <p>{{ productNumber(reviewTarget.item) }}</p>
          </div>
        </div>
        <div class="review-field review-rating-field">
          <label><i>*</i>评分</label>
          <el-rate v-model="reviewForm.rating" :max="5" show-score score-template="{value}" />
        </div>
        <div class="review-field">
          <label><i>*</i>评价</label>
          <el-input v-model="reviewForm.content" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="分享一下使用感受吧" />
        </div>
        <div class="review-field">
          <label>图片</label>
          <el-input v-model="reviewForm.images" placeholder="可填写评价图片地址，多个地址用逗号分隔" />
        </div>
        <p v-if="reviewError" class="review-error" role="alert">{{ reviewError }}</p>
        <div class="review-actions">
          <el-button plain @click="closeReview">取消</el-button>
          <el-button type="primary" @click="submitReview">提交评价</el-button>
        </div>
      </div>
    </el-dialog>
  </main>
</template>

<style scoped>
.orders-page{max-width:1360px;padding-top:28px;padding-bottom:72px}
.orders-heading,.orders-filter,.order-card,.orders-empty{background:#fff;border:1px solid #e4e9ef;border-radius:10px;box-shadow:0 3px 12px rgba(32,66,88,.025)}
.orders-heading{display:flex;align-items:center;justify-content:space-between;min-height:74px;padding:0 22px;margin-bottom:20px}.orders-heading h1{margin:0;color:#1d2b3d;font-size:25px;line-height:1.2;font-weight:750}.orders-heading .el-button{height:38px;color:#516173;border-color:#dce3ea;padding:0 18px}.orders-heading .el-icon{margin-left:6px}
.orders-filter{display:flex;align-items:center;gap:14px;padding:17px 18px;margin-bottom:20px}.orders-status-select{flex:1}.orders-filter>.el-button{height:38px;min-width:68px}.orders-filter>.el-button .el-icon{margin-right:5px}
.orders-list{display:grid;gap:16px}.order-card{overflow:hidden}.order-card-header{display:flex;align-items:center;justify-content:space-between;min-height:58px;padding:0 18px;background:#f7fafb;border-bottom:1px solid #edf1f4}.order-header-main{display:flex;align-items:center;gap:15px;min-width:0}.order-header-main strong{color:#273648;font-size:15px;letter-spacing:.2px}.order-header-main time{color:#8793a0;font-size:14px}.order-card-header .el-tag{min-width:63px;justify-content:center;border:0}.order-item-row{display:grid;grid-template-columns:80px minmax(350px,1fr) 126px 86px 145px 112px;align-items:center;gap:14px;min-height:108px;padding:0 18px;border-bottom:1px solid #edf1f4;color:#566677;font-size:14px}.order-product-image{width:72px;height:72px;overflow:hidden;border-radius:6px;background:#f1f4f6}.order-product-image img{display:block;width:100%;height:100%;object-fit:cover}.order-product-info{min-width:0}.order-product-info h2{margin:0 0 7px;overflow:hidden;color:#1e2d40;font-size:16px;line-height:1.35;font-weight:700;text-overflow:ellipsis;white-space:nowrap}.order-product-info p{margin:0 0 7px;color:#a0abb5;font-size:12px}.order-product-info .el-tag{border:0;color:#5eac6a;background:#eef9ed}.order-item-price{color:#4f6071}.order-item-quantity{color:#5c6d7d}.order-item-subtotal{color:#b63f39;font-size:16px}.order-reviewed{width:max-content;min-width:87px;justify-content:center;border:0}.order-review-button{width:87px;height:30px;padding:0}.order-card-footer{display:flex;align-items:center;justify-content:space-between;min-height:55px;padding:0 18px;background:#f7fafb;color:#758391;font-size:14px}.order-recipient{display:flex;align-items:center;gap:17px;min-width:0}.order-recipient span{white-space:nowrap}.order-recipient span:last-child{overflow:hidden;text-overflow:ellipsis}.order-total{white-space:nowrap}.order-total strong{color:#b63f39;font-size:17px}.orders-empty{padding:56px 20px;margin-top:2px}
.review-dialog :deep(.el-dialog__header){padding:18px 20px 12px;margin-right:0}.review-dialog :deep(.el-dialog__title){color:#273342;font-size:20px;font-weight:500}.review-dialog :deep(.el-dialog__body){padding:0 20px 18px}.review-form{padding:4px 0 0}.review-product{display:flex;align-items:center;gap:14px;padding:14px 13px;margin-bottom:24px;background:#f7fafb}.review-product img{width:74px;height:74px;object-fit:cover;border-radius:5px;background:#edf2f4}.review-product h2{margin:0 0 8px;color:#243347;font-size:16px;line-height:1.35}.review-product p{margin:0;color:#9ca7b1;font-size:12px}.review-field{display:grid;grid-template-columns:74px minmax(0,1fr);align-items:start;gap:12px;margin-bottom:18px}.review-field label{padding-top:8px;color:#657483;font-size:14px;text-align:right}.review-field label i{margin-right:4px;color:#e65b5b;font-style:normal}.review-rating-field{align-items:center;margin-bottom:23px}.review-rating-field label{padding-top:0}.review-rating-field :deep(.el-rate){height:28px}.review-rating-field :deep(.el-rate__icon){font-size:22px}.review-rating-field :deep(.el-rate__text){color:#4a5662;font-size:14px}.review-field :deep(.el-textarea__inner){height:130px!important;min-height:130px!important;border-color:#dbe2e8;box-shadow:none}.review-field :deep(.el-input__wrapper){min-height:34px;box-shadow:0 0 0 1px #dbe2e8 inset}.review-field :deep(.el-textarea__inner:focus){border-color:#409eff;box-shadow:0 0 0 1px rgba(64,158,255,.12)}.review-error{margin:0 0 14px 86px;color:#d9534f;font-size:13px}.review-actions{display:flex;justify-content:flex-end;gap:12px;padding-top:28px}.review-actions .el-button{min-width:68px;height:36px}.review-actions .el-button:last-child{min-width:98px}
@media(max-width:1000px){.order-item-row{grid-template-columns:72px minmax(260px,1fr) 112px 74px 125px 100px;gap:10px;padding:0 14px}.order-card-header,.order-card-footer{padding-left:14px;padding-right:14px}.order-recipient{gap:10px}}
@media(max-width:760px){.orders-page{padding:16px 12px 50px}.orders-heading{min-height:64px;padding:0 16px}.orders-heading h1{font-size:22px}.orders-filter{padding:12px;gap:10px}.order-card{overflow-x:auto}.order-card-header,.order-item-row,.order-card-footer{min-width:900px}.orders-list{gap:14px}.orders-empty{padding:45px 12px}.review-dialog{width:calc(100% - 24px)!important}.review-dialog :deep(.el-dialog__body){padding:0 14px 14px}.review-field{grid-template-columns:58px minmax(0,1fr);gap:8px}.review-error{margin-left:66px}}
</style>
