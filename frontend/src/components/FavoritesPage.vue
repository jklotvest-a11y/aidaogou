<script setup>
import { computed, ref } from 'vue'
import { ArrowRight, Search, ShoppingCart, Star } from '@element-plus/icons-vue'

const props = defineProps({
  products: { type: Array, default: () => [] },
  favoriteIds: { type: Array, default: () => [] }
})

const emit = defineEmits(['continue', 'add-cart', 'remove', 'open'])
const keyword = ref('')

const favoriteProducts = computed(() => {
  const ids = new Set(props.favoriteIds.map(id => String(id)))
  const query = keyword.value.trim().toLowerCase()
  const productsById = new Map(props.products.map(product => [String(product.id), product]))
  return props.favoriteIds.map(id => productsById.get(String(id))).filter(Boolean).filter(product => {
    if (!ids.has(String(product.id))) return false
    if (!query) return true
    return [product.name, product.brand, product.category, product.specs, product.desc]
      .filter(Boolean)
      .some(value => String(value).toLowerCase().includes(query))
  })
})

function productNumber (product) {
  return product.productNo || `SP20260626${String(product.id).padStart(4, '0')}`
}
</script>

<template>
  <main class="page favorites-page">
    <section class="favorites-heading">
      <h1>我的收藏</h1>
      <el-button plain @click="emit('continue')">
        继续逛商城
        <el-icon><ArrowRight /></el-icon>
      </el-button>
    </section>

    <section class="favorites-search">
      <el-input v-model="keyword" clearable placeholder="搜索收藏商品" @keyup.enter="keyword = keyword.trim()">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-button type="primary" @click="keyword = keyword.trim()">查询</el-button>
    </section>

    <section v-if="favoriteProducts.length" class="favorites-grid" aria-label="收藏商品列表">
      <article v-for="product in favoriteProducts" :key="product.id" class="favorite-card">
        <button class="favorite-visual" type="button" @click="emit('open', product)">
          <img :src="product.imageUrl || product.cover" :alt="product.name" loading="lazy" />
          <span class="favorite-mark"><el-icon><Star /></el-icon></span>
        </button>
        <div class="favorite-card-body">
          <div class="favorite-tags">
            <el-tag size="small" effect="plain">{{ product.category }}</el-tag>
            <el-tag size="small" type="primary" effect="plain">{{ product.brand }}</el-tag>
          </div>
          <button class="favorite-title" type="button" @click="emit('open', product)">{{ product.name }}</button>
          <p class="favorite-desc">{{ product.specs || product.desc }}</p>
          <div class="favorite-price-row">
            <strong>¥{{ Number(product.price || 0).toFixed(2) }}</strong>
            <small>{{ productNumber(product) }}</small>
          </div>
          <div class="favorite-actions">
            <el-button type="primary" @click="emit('add-cart', product)">
              <el-icon><ShoppingCart /></el-icon>
              加入购物车
            </el-button>
            <el-button plain @click="emit('remove', product)">取消收藏</el-button>
          </div>
        </div>
      </article>
    </section>

    <section v-else class="favorites-empty panel">
      <el-empty :description="keyword ? '没有匹配的收藏商品' : '还没有收藏商品'">
        <el-button type="primary" @click="emit('continue')">去商城逛逛</el-button>
      </el-empty>
    </section>
  </main>
</template>

<style scoped>
.favorites-page{max-width:1328px;padding-top:28px;padding-bottom:72px}
.favorites-heading,.favorites-search{display:flex;align-items:center;background:#fff;border:1px solid #e5eaf0;border-radius:10px;box-shadow:0 3px 12px rgba(32,66,88,.025)}
.favorites-heading{justify-content:space-between;min-height:74px;padding:0 22px;margin-bottom:20px}
.favorites-heading h1{margin:0;color:#1d2b3d;font-size:25px;line-height:1.2;font-weight:750}
.favorites-heading .el-button{height:38px;color:#516173;border-color:#dce3ea;padding:0 18px}.favorites-heading .el-icon{margin-left:6px}
.favorites-search{gap:14px;padding:17px 18px;margin-bottom:20px}.favorites-search .el-input{flex:1}.favorites-search .el-button{height:38px;min-width:68px}
.favorites-grid{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:18px}
.favorite-card{overflow:hidden;background:#fff;border:1px solid #e0e7ee;border-radius:10px;box-shadow:0 3px 12px rgba(32,66,88,.025);transition:transform .2s,box-shadow .2s,border-color .2s}.favorite-card:hover{border-color:#b8d9f4;box-shadow:0 10px 24px rgba(50,110,150,.12);transform:translateY(-2px)}
.favorite-visual{position:relative;display:block;width:100%;height:236px;padding:0;border:0;background:#f2f5f7;cursor:pointer}.favorite-visual img{display:block;width:100%;height:100%;object-fit:cover}.favorite-mark{position:absolute;top:14px;right:15px;display:grid;place-items:center;width:30px;height:30px;border-radius:50%;background:rgba(255,255,255,.92);color:#f3af2e;box-shadow:0 3px 9px rgba(26,48,63,.12)}
.favorite-card-body{padding:14px 15px 16px}.favorite-tags{display:flex;gap:7px;margin-bottom:11px}.favorite-tags .el-tag{border:0;background:#f3f5f7;color:#708093}.favorite-tags .el-tag--primary{background:#eef7ff;color:#5b9cd7}.favorite-title{display:block;max-width:100%;overflow:hidden;padding:0;border:0;background:transparent;color:#203147;text-align:left;text-overflow:ellipsis;white-space:nowrap;font-size:18px;font-weight:720;cursor:pointer}.favorite-title:hover{color:#358fdc}.favorite-desc{height:42px;margin:14px 0 11px;overflow:hidden;color:#84909c;font-size:14px;line-height:1.55}.favorite-price-row{display:flex;align-items:baseline;justify-content:space-between;gap:8px;margin-bottom:16px}.favorite-price-row strong{color:#bd3c38;font-size:22px;line-height:1.15}.favorite-price-row small{overflow:hidden;color:#a0aab4;font-size:12px;text-overflow:ellipsis;white-space:nowrap}.favorite-actions{display:grid;grid-template-columns:1fr 1fr;gap:12px}.favorite-actions .el-button{width:100%;height:38px;margin:0;padding:0 8px}.favorite-actions .el-icon{margin-right:5px}.favorites-empty{padding:58px 20px;margin-top:2px}
@media(max-width:1000px){.favorites-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}
@media(max-width:650px){.favorites-page{padding:16px 12px 50px}.favorites-heading{min-height:64px;padding:0 16px}.favorites-heading h1{font-size:22px}.favorites-search{padding:12px}.favorites-grid{grid-template-columns:1fr;gap:14px}.favorite-visual{height:min(64vw,270px)}}
</style>
