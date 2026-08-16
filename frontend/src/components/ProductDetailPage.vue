<script setup>
import { computed, ref } from 'vue'
import { ArrowLeft, ChatDotRound, Collection, ShoppingCart, Star } from '@element-plus/icons-vue'

const props = defineProps({
  product: { type: Object, required: true },
  question: { type: String, default: '' },
  answer: { type: Object, default: null },
  isFavorite: { type: Boolean, default: false }
})

const emit = defineEmits(['update:question', 'ask', 'add-cart', 'back', 'toggle-favorite'])

const activeTab = ref('qa')
const selectedImage = ref(0)
const quantity = ref(1)
const favorite = computed({
  get: () => props.isFavorite,
  set: () => emit('toggle-favorite', props.product)
})

const image = computed(() => props.product?.imageUrl || props.product?.cover || '/assets/ai-shopping-hero.png')
const images = computed(() => [image.value, image.value, image.value])
const price = computed(() => Number(props.product?.price || 0))
const originalPrice = computed(() => Number(props.product?.originalPrice || Math.round(price.value * 1.125)))
const stock = computed(() => Number(props.product?.stock || 0))
const productNo = computed(() => props.product?.productNo || ('SP20260626' + String(props.product?.id || 0).padStart(4, '0')))
const ratingCount = computed(() => props.product?.rating ? 12 : 0)
const specRows = computed(() => [
  { group: '基础信息', name: '商品类别', value: props.product?.category || '3C 数码' },
  { group: '性能参数', name: '核心规格', value: props.product?.specs || '以商品详情页为准' },
  { group: '使用场景', name: '适用人群', value: '学生、办公人群、轻度创作者' },
  { group: '服务保障', name: '售后政策', value: '支持 7 天无理由退换，质量问题按品牌政策处理' }
])

const quickQuestions = [
  '这个商品的规格参数是怎样的？',
  '它适合什么场景使用？',
  '有哪些配件或包装清单？',
  '售后和保修是怎么规定的？'
]

function setQuestion (value) {
  emit('update:question', value)
  activeTab.value = 'qa'
}

function addToCart () {
  emit('add-cart', { ...props.product, qty: quantity.value })
}
</script>

<template>
  <main class="product-detail-page">
    <button class="product-detail-back" type="button" @click="emit('back')">
      <el-icon><ArrowLeft /></el-icon>
      返回商品列表
    </button>

    <section class="product-detail-hero">
      <section class="product-detail-gallery" aria-label="商品图片">
        <div class="product-detail-main-image">
          <img :src="images[selectedImage]" :alt="product.name" />
        </div>
        <div class="product-detail-thumbnails">
          <button
            v-for="(src, index) in images"
            :key="src + '-' + index"
            type="button"
            :class="{ selected: selectedImage === index }"
            @click="selectedImage = index"
          >
            <img :src="src" :alt="product.name + ' 缩略图 ' + (index + 1)" />
          </button>
        </div>
      </section>

      <section class="product-detail-info">
        <div class="product-detail-tags">
          <el-tag type="success" effect="light">推荐</el-tag>
          <el-tag type="info" effect="light">{{ product.category }}</el-tag>
          <el-tag type="primary" effect="light">{{ product.brand }}</el-tag>
        </div>
        <h1>{{ product.name }}</h1>
        <p class="product-detail-subtitle">{{ product.specs || product.desc }}</p>

        <div class="product-detail-price">
          <strong>¥{{ price.toFixed(2) }}</strong>
          <del>¥{{ originalPrice.toFixed(2) }}</del>
        </div>

        <div class="product-detail-meta">
          <span>商品编号：<b>{{ productNo }}</b></span>
          <span>库存：<strong>{{ stock }} 件</strong></span>
        </div>

        <div class="product-detail-actions">
          <el-input-number v-model="quantity" :min="1" :max="Math.max(stock, 1)" controls-position="right" />
          <el-button plain :class="{ 'is-favorite': favorite }" @click="favorite = !favorite">
            <el-icon><Star /></el-icon>
            {{ favorite ? '已收藏' : '收藏' }}
          </el-button>
          <el-button type="primary" :disabled="stock < 1" @click="addToCart">
            <el-icon><ShoppingCart /></el-icon>
            加入购物车
          </el-button>
        </div>
      </section>
    </section>

    <section class="product-detail-content">
      <nav class="product-detail-tabs" aria-label="商品信息标签页">
        <button :class="{ active: activeTab === 'detail' }" type="button" @click="activeTab = 'detail'">商品详情</button>
        <button :class="{ active: activeTab === 'specs' }" type="button" @click="activeTab = 'specs'">规格参数 ({{ specRows.length }})</button>
        <button :class="{ active: activeTab === 'reviews' }" type="button" @click="activeTab = 'reviews'">用户评价 ({{ ratingCount }})</button>
        <button :class="{ active: activeTab === 'qa' }" type="button" @click="activeTab = 'qa'">AI问答</button>
      </nav>

      <section v-if="activeTab === 'qa'" class="product-detail-qa">
        <p class="qa-intro">关于这个商品想问什么？AI 会先到商品知识库里检索资料，再依据检索到的资料回答，资料里没有的内容会直接说明。</p>
        <div class="qa-chips">
          <button v-for="item in quickQuestions" :key="item" type="button" @click="setQuestion(item)">{{ item }}</button>
        </div>
        <div class="qa-input-row">
          <el-input
            :model-value="question"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            placeholder="这个商品的规格参数是怎样的？"
            @update:model-value="value => emit('update:question', value)"
          />
          <el-button type="primary" @click="emit('ask')">
            <el-icon><ChatDotRound /></el-icon>
            提问
          </el-button>
        </div>
        <div class="product-detail-answer">
          <div class="answer-heading">
            <b>AI 回答</b>
            <el-tag type="info" effect="plain">PRODUCT_KNOWLEDGE_SEARCH → AI_CHAT</el-tag>
          </div>
          <p>{{ answer?.answer || '这款商品的规格参数可在商品详情与知识库资料中查询；库存和价格以当前页面显示的实时数据为准。' }}</p>
          <button type="button" class="answer-source"><Collection /> 查看 AI 引用的商品资料 <span>›</span></button>
        </div>
      </section>

      <section v-else-if="activeTab === 'detail'" class="product-detail-copy">
        <h2>商品详情</h2>
        <p>{{ product.desc || (product.name + '，' + product.specs + '，适合日常使用与品质升级。') }}</p>
        <p>商品图片、包装清单和售后说明均来自平台维护的商品知识资料，实际以订单和品牌官方政策为准。</p>
      </section>

      <section v-else-if="activeTab === 'specs'" class="product-detail-specs">
        <div v-for="item in specRows" :key="item.group + '-' + item.name" class="spec-row">
          <span>{{ item.group }}</span>
          <b>{{ item.name }}</b>
          <em>{{ item.value }}</em>
        </div>
      </section>

      <section v-else class="product-detail-reviews">
        <div class="review-score">
          <strong>{{ Number(product.rating || 0).toFixed(1) }}</strong>
          <span>★ ★ ★ ★ ★</span>
          <small>综合评分</small>
        </div>
        <el-empty v-if="!ratingCount" description="暂时还没有用户评价" />
        <p v-else>已有用户评价，平台正在整理高频好评关键词和售后风险点。</p>
      </section>
    </section>
  </main>
</template>

<style scoped>
.product-detail-page{max-width:1320px;margin:0 auto;padding:26px 18px 70px;color:#1b2a3d}
.product-detail-back{display:inline-flex;align-items:center;gap:5px;margin:0 0 14px;padding:5px 0;border:0;background:transparent;color:#718298;cursor:pointer;font-size:13px}
.product-detail-back:hover{color:#409eff}
.product-detail-hero,.product-detail-content{background:#fff;border:1px solid #e7edf3;border-radius:13px;box-shadow:0 8px 25px rgba(25,57,80,.04)}
.product-detail-hero{display:grid;grid-template-columns:450px minmax(0,1fr);gap:31px;padding:26px 28px 27px}
.product-detail-main-image{height:380px;border-radius:9px;overflow:hidden;background:#f1f4f7}
.product-detail-main-image img{width:100%;height:100%;display:block;object-fit:cover}
.product-detail-thumbnails{display:flex;gap:11px;margin-top:15px}
.product-detail-thumbnails button{width:70px;height:70px;padding:0;border:2px solid transparent;border-radius:7px;overflow:hidden;background:#f3f6f8;cursor:pointer}
.product-detail-thumbnails button.selected{border-color:#ff655d}
.product-detail-thumbnails img{width:100%;height:100%;display:block;object-fit:cover}
.product-detail-info{padding:2px 2px 0}
.product-detail-tags{display:flex;gap:8px;margin:0 0 16px}
.product-detail-info h1{margin:0;color:#162438;font-size:30px;line-height:1.3;font-weight:750;letter-spacing:-.3px}
.product-detail-subtitle{margin:12px 0 22px;color:#8b97a4;font-size:16px;line-height:1.6}
.product-detail-price{display:flex;align-items:baseline;gap:16px;padding:21px 20px;background:#fff5f4;border-radius:9px}
.product-detail-price strong{color:#f0645f;font-size:37px;line-height:1;font-weight:750}
.product-detail-price del{color:#acb3bb;font-size:15px}
.product-detail-meta{display:flex;gap:54px;margin:22px 0 27px;color:#8592a1;font-size:15px}
.product-detail-meta b{color:#788595;font-weight:500}.product-detail-meta strong{color:#64b74c;font-weight:700}
.product-detail-actions{display:flex;align-items:center;gap:14px}.product-detail-actions .el-input-number{width:170px}.product-detail-actions .el-button{height:38px;padding:0 20px}.product-detail-actions .el-button.is-favorite{color:#409eff;border-color:#b8d9fa;background:#f6fbff}
.product-detail-content{margin-top:16px;padding:0 27px 27px}
.product-detail-tabs{height:60px;display:flex;align-items:stretch;gap:43px;border-bottom:1px solid #dfe7ef}
.product-detail-tabs button{position:relative;border:0;background:transparent;color:#334255;font-size:16px;font-weight:650;cursor:pointer;white-space:nowrap}
.product-detail-tabs button.active{color:#409eff}.product-detail-tabs button.active::after{content:"";position:absolute;left:0;right:0;bottom:-1px;height:3px;background:#409eff;border-radius:3px 3px 0 0}
.product-detail-qa{padding-top:25px}.qa-intro{margin:0;color:#8795a5;font-size:16px;line-height:1.65}.qa-chips{display:flex;flex-wrap:wrap;gap:10px;margin:17px 0 13px}.qa-chips button{padding:7px 11px;border:1px solid #b9d9f8;border-radius:5px;background:#fff;color:#409eff;font-size:13px;cursor:pointer}.qa-chips button:hover{background:#f1f8ff}
.qa-input-row{display:flex;align-items:flex-end;gap:13px}.qa-input-row .el-input{flex:1}.qa-input-row .el-button{height:38px;padding:0 19px}.product-detail-answer{margin-top:19px;padding:15px 16px 0;background:#f7f9fb;border-radius:8px;color:#2d3e53}.answer-heading{display:flex;align-items:center;gap:10px}.answer-heading b{font-size:16px}.product-detail-answer p{margin:13px 0;color:#4c5e72;line-height:1.7}.answer-source{display:flex;align-items:center;gap:6px;width:100%;padding:12px 0;border:0;border-top:1px solid #e5ebf0;background:transparent;color:#526a80;text-align:left;cursor:pointer}.answer-source svg{width:16px;height:16px}.answer-source span{margin-left:auto;font-size:21px;color:#a2afba}
.product-detail-copy{padding:28px 3px;color:#5f7183;line-height:1.8}.product-detail-copy h2{margin:0 0 13px;color:#223146;font-size:20px}.product-detail-copy p{margin:7px 0}
.product-detail-specs{padding-top:21px}.spec-row{display:grid;grid-template-columns:170px 190px minmax(0,1fr);align-items:center;min-height:50px;border-bottom:1px solid #edf1f4;color:#667789}.spec-row span{color:#8a97a5}.spec-row b{color:#334457}.spec-row em{font-style:normal}
.product-detail-reviews{display:flex;align-items:center;gap:32px;padding:32px 3px;color:#758495}.review-score{display:flex;flex-direction:column;gap:3px;min-width:110px}.review-score strong{font-size:38px;color:#f2ab34}.review-score span{color:#f2ab34;letter-spacing:2px}.review-score small{color:#9ba8b5}
@media(max-width:900px){.product-detail-page{padding:16px 12px 50px}.product-detail-hero{grid-template-columns:1fr;padding:18px;gap:20px}.product-detail-main-image{height:min(380px,72vw)}.product-detail-info h1{font-size:24px}.product-detail-meta{gap:20px;flex-wrap:wrap}.product-detail-content{padding:0 17px 20px}.product-detail-tabs{gap:20px;overflow:auto}.product-detail-tabs button{font-size:14px}.qa-input-row{display:block}.qa-input-row .el-button{margin-top:10px;width:100%}.spec-row{grid-template-columns:1fr 1.1fr 2fr;font-size:13px}}
</style>
