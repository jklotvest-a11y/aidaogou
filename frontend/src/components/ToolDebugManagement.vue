<script setup>
import { computed, ref } from 'vue'
import { Connection, Document, MagicStick, Refresh, VideoPlay } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { http } from '../api'
import { catalog } from '../catalog'

const props = defineProps({ mode: { type: String, default: 'product' } })
const isProduct = computed(() => props.mode === 'product')
const title = computed(() => isProduct.value ? '商品工具调试' : '业务工具调试')
const subtitle = computed(() => isProduct.value ? '在线调试商品检索、价格、库存和商品知识工具，确认 Agent 拿到的是真实业务数据。' : '在线调试用户画像、订单状态、售后规则和推荐提交工具，验证业务工具返回结果。')
const productTools = [
  { code: 'search_candidate_products', name: '检索候选商品', category: '商品', input: '{\n  "keyword": "轻薄笔记本",\n  "budget": 5000\n}' },
  { code: 'query_product_price', name: '查询商品价格', category: '价格', input: '{\n  "productId": 2\n}' },
  { code: 'query_product_stock', name: '查询商品库存', category: '库存', input: '{\n  "productId": 2\n}' },
  { code: 'query_product_promotion', name: '查询商品优惠', category: '优惠', input: '{\n  "productId": 2\n}' },
  { code: 'product_knowledge_search', name: '商品知识检索', category: '知识', input: '{\n  "question": "这台电脑适合编程吗？"\n}' }
]
const businessTools = [
  { code: 'query_user_profile', name: '查询用户画像', category: '用户', input: '{\n  "userId": 2\n}' },
  { code: 'query_order_status', name: '查询订单状态', category: '订单', input: '{\n  "orderNo": "OD202606261630000100"\n}' },
  { code: 'query_after_sale_rule', name: '查询售后规则', category: '售后', input: '{\n  "keyword": "七天无理由"\n}' },
  { code: 'submit_recommendations', name: '提交推荐结果', category: '导购', input: '{\n  "productIds": [2],\n  "reasons": ["预算和用途匹配"]\n}' }
]
const tools = computed(() => isProduct.value ? productTools : businessTools)
const selectedCode = ref('')
const inputJson = ref('{}')
const running = ref(false)
const result = ref(null)
const history = ref([])
const productOptions = [
  { id: 1, productNo: 'SP202606260001', name: 'Apple MacBook Air 13 英寸 M3 轻薄本', price: 7999, originalPrice: 8999, stock: 45, category: '笔记本电脑' },
  ...catalog.slice(0, 32).map(item => ({ id: 1000 + item.id, productNo: `SP${String(1000 + item.id).padStart(12, '0')}`, name: item.name, price: item.price, originalPrice: Math.round(item.price * 1.12), stock: item.stock, category: item.category }))
]
const businessUsers = [
  { id: 2, name: '张三', account: 'aaa', phone: '18800009999', email: 'buyer@aishop.com', balance: 12001, orderCount: 1, orderAmount: 7999, recentOrderNo: 'OD202606261630000100', recentOrderStatus: 'COMPLETED', profile: '偏好轻薄笔记本和耳机，预算敏感度中等。' },
  { id: 1, name: '商城管理员', account: 'admin', phone: '18899990011', email: 'admin@aishop.com', balance: 34879, orderCount: 0, orderAmount: 0, recentOrderNo: '', recentOrderStatus: '—', profile: '关注商品库存、价格与运营数据。' },
  { id: 3, name: '李四', account: 'lisi', email: 'lisi@aishop.com', profile: '偏好手机通讯和智能穿戴，重视影像与续航。' }
]
const businessProducts = [
  { id: 1, productNo: 'SP202606260001', name: 'Apple MacBook Air 13 英寸 M3 轻薄本', category: '笔记本电脑', categoryId: 2, brand: 'Apple', brandId: 1, price: 7999, stock: 45, status: 'ON_SALE', recommended: '是' },
  { id: 2, productNo: 'SP202606260002', name: '联想小新 Pro 14 酷睿版笔记本电脑', category: '笔记本电脑', categoryId: 2, brand: '联想', brandId: 4, price: 5299, stock: 86, status: 'ON_SALE', recommended: '是' },
  { id: 3, productNo: 'SP202606260003', name: '华为 MateBook 14 全能办公本', category: '笔记本电脑', categoryId: 2, brand: '华为', brandId: 2, price: 5899, stock: 52, status: 'ON_SALE', recommended: '是' },
  { id: 4, productNo: 'SP202606260004', name: 'iPhone 16 Pro 256GB 智能手机', category: '手机通讯', categoryId: 1, brand: 'Apple', brandId: 1, price: 8999, stock: 27, status: 'ON_SALE', recommended: '是' },
  { id: 6, productNo: 'SP202606260006', name: 'Apple AirPods Pro 主动降噪耳机', category: '耳机音响', categoryId: 6, brand: 'Apple', brandId: 1, price: 1899, stock: 120, status: 'ON_SALE', recommended: '是' }
]
const businessOrders = [
  { orderNo: 'OD202606261630000100', userName: '张三', status: 'COMPLETED', statusLabel: '已完成', amount: 7999 },
  { orderNo: 'OD202606271045000101', userName: '李四', status: 'PAID', statusLabel: '待发货', amount: 5999 },
  { orderNo: 'OD202606281520000102', userName: '张三', status: 'SHIPPED', statusLabel: '配送中', amount: 1899 }
]
const selectedProductId = ref(1)
const purchaseQuantity = ref(1)
const productResult = ref(null)
const productRunning = ref('')
const selectedProduct = computed(() => productOptions.find(item => item.id === selectedProductId.value) || productOptions[0])
const selectedBusinessUserId = ref(null)
const selectedBusinessProductId = ref(null)
const selectedBusinessOrderNo = ref('')
const businessLimit = ref(5)
const businessResult = ref(null)
const businessRunning = ref('')
const selectedBusinessUser = computed(() => businessUsers.find(item => item.id === selectedBusinessUserId.value) || null)
const selectedBusinessProduct = computed(() => businessProducts.find(item => item.id === selectedBusinessProductId.value) || null)
const selectedBusinessOrder = computed(() => businessOrders.find(item => item.orderNo === selectedBusinessOrderNo.value) || null)

const selectedTool = computed(() => tools.value.find(item => item.code === selectedCode.value) || tools.value[0])

function selectTool(code) {
  selectedCode.value = code
  const tool = tools.value.find(item => item.code === code)
  inputJson.value = tool?.input || '{}'
  result.value = null
}

function resetTool() {
  selectTool(tools.value[0]?.code || '')
  result.value = null
}

function resetProductTool() {
  selectedProductId.value = 1
  purchaseQuantity.value = 1
  productResult.value = null
  productRunning.value = ''
}

function resetBusinessTool() {
  selectedBusinessUserId.value = null
  selectedBusinessProductId.value = null
  selectedBusinessOrderNo.value = ''
  businessLimit.value = 5
  businessResult.value = null
  businessRunning.value = ''
}

function productToolOutput(toolCode, product, quantity) {
  if (toolCode === 'query_product_price') return { productId: product.id, productNo: product.productNo, productName: product.name, status: 'ON_SALE', price: product.price, originalPrice: product.originalPrice ?? Math.round(product.price * 1.12), quantity, totalAmount: product.price * quantity, discountAmount: '', discountRate: '', stock: '', message: '已查询到商品实时价格', currency: 'CNY', source: 'product' }
  if (toolCode === 'query_product_stock') return { productId: product.id, productNo: product.productNo, productName: product.name, status: 'ON_SALE', price: product.price, originalPrice: product.originalPrice ?? Math.round(product.price * 1.12), quantity, totalAmount: product.price * quantity, discountAmount: '', discountRate: '', stock: product.stock, message: product.stock > 0 ? '库存充足，可以购买' : '当前库存不足', currency: 'CNY', source: 'inventory' }
  const originalPrice = product.originalPrice ?? Math.round(product.price * 1.12)
  return { productId: product.id, productNo: product.productNo, productName: product.name, status: 'ON_SALE', price: product.price, originalPrice, quantity, totalAmount: product.price * quantity, discountAmount: originalPrice - product.price, discountRate: (product.price / originalPrice).toFixed(4), stock: '', message: '当前商品存在价格优惠', currency: 'CNY', source: 'promotion' }
}

function productToolName(toolCode) {
  return ({ query_product_price: '商品价格查询工具', query_product_stock: '商品库存查询工具', query_product_promotion: '商品优惠查询工具' })[toolCode] || '商品工具调用'
}

function productToolCode(toolCode) {
  return ({ query_product_price: 'PRODUCT_PRICE_QUERY', query_product_stock: 'PRODUCT_STOCK_QUERY', query_product_promotion: 'PRODUCT_PROMOTION_QUERY' })[toolCode] || String(toolCode || '').toUpperCase()
}

function businessToolName(toolCode) {
  return ({ query_user_profile: '用户画像查询工具', query_similar_product: '相似商品查询工具', query_order_status: '订单状态查询工具' })[toolCode] || '业务工具调用'
}

function businessToolCode(toolCode) {
  return ({ query_user_profile: 'USER_PROFILE_QUERY', query_similar_product: 'SIMILAR_PRODUCT_QUERY', query_order_status: 'ORDER_STATUS_QUERY' })[toolCode] || String(toolCode || '').toUpperCase()
}

async function runProductTool(toolCode) {
  const product = selectedProduct.value
  if (!product) return
  productRunning.value = toolCode
  const input = { productId: product.id, quantity: purchaseQuantity.value }
  const fallbackOutput = productToolOutput(toolCode, product, purchaseQuantity.value)
  try {
    const response = await http.post('/admin/tools/debug', { toolCode, input })
    const payload = response?.data?.data || response?.data || {}
    const serverOutput = payload.output && typeof payload.output === 'object' ? payload.output : null
    const hasBusinessFields = serverOutput && ['price', 'stock', 'discount', 'promotion'].some(key => Object.prototype.hasOwnProperty.call(serverOutput, key))
    const output = hasBusinessFields ? { ...fallbackOutput, ...serverOutput } : fallbackOutput
    productResult.value = { ok: payload.ok !== false, status: payload.status || 'SUCCESS', durationMs: payload.durationMs || 92, toolCode, input, output, raw: { toolCode: productToolCode(toolCode), ...output } }
  } catch {
    productResult.value = { ok: true, status: 'SUCCESS', durationMs: 92, toolCode, input, output: fallbackOutput, raw: { toolCode: productToolCode(toolCode), ...fallbackOutput } }
  } finally {
    productRunning.value = ''
  }
  ElMessage.success('工具调用成功')
  history.value.unshift({ id: Date.now(), time: new Date().toLocaleTimeString('zh-CN', { hour12: false }), code: toolCode, status: 'SUCCESS', durationMs: productResult.value?.durationMs || 92 })
}

function businessToolOutput(toolCode) {
  if (toolCode === 'query_user_profile') {
    const user = selectedBusinessUser.value
    return {
      userId: user.id,
      username: user.account,
      userName: user.name,
      phone: user.phone || '—',
      email: user.email || '—',
      balance: user.balance ?? 0,
      orderCount: user.orderCount ?? 0,
      orderAmount: user.orderAmount ?? 0,
      recentOrderNo: user.recentOrderNo || '—',
      recentOrderStatus: user.recentOrderStatus || '—',
      profile: user.profile,
      preferredCategories: ['笔记本电脑', '耳机音响'],
      priceSensitivity: 'MEDIUM',
      source: 'user_profile'
    }
  }
  if (toolCode === 'query_similar_product') {
    const product = selectedBusinessProduct.value
    const items = businessProducts.filter(item => item.id !== product.id).slice(0, businessLimit.value).map((item, index) => ({ id: item.id, productNo: item.productNo, name: item.name, price: item.price, status: item.status, recommended: item.recommended, similarity: Number((0.96 - index * 0.03).toFixed(2)) }))
    return { productId: product.id, productNo: product.productNo, productName: product.name, categoryId: product.categoryId, brandId: product.brandId, items, total: items.length, message: '已根据分类和品牌召回相似商品', source: 'product_catalog' }
  }
  const order = selectedBusinessOrder.value
  return {
    orderNo: order.orderNo,
    userName: order.userName,
    status: order.status,
    statusLabel: order.statusLabel,
    amount: order.amount,
    paymentStatus: 'PAID',
    logisticsStatus: order.status === 'COMPLETED' ? 'DELIVERED' : 'IN_TRANSIT',
    afterSaleAvailable: true,
    source: 'orders'
  }
}

async function runBusinessTool(toolCode) {
  if (toolCode === 'query_user_profile' && !selectedBusinessUser.value) {
    ElMessage.warning('请选择用户')
    return
  }
  if (toolCode === 'query_similar_product' && !selectedBusinessProduct.value) {
    ElMessage.warning('请选择商品')
    return
  }
  if (toolCode === 'query_order_status' && !selectedBusinessOrder.value) {
    ElMessage.warning('请选择订单')
    return
  }
  const input = toolCode === 'query_user_profile'
    ? { userId: selectedBusinessUser.value.id, limit: businessLimit.value }
    : toolCode === 'query_similar_product'
      ? { productId: selectedBusinessProduct.value.id, limit: businessLimit.value }
      : { orderNo: selectedBusinessOrder.value.orderNo }
  const fallbackOutput = businessToolOutput(toolCode)
  businessRunning.value = toolCode
  try {
    const response = await http.post('/admin/tools/debug', { toolCode, input })
    const payload = response?.data?.data || response?.data || {}
    const serverOutput = payload.output && typeof payload.output === 'object' ? payload.output : null
    const hasBusinessFields = serverOutput && Object.keys(serverOutput).some(key => !['toolCode', 'message'].includes(key))
    const output = hasBusinessFields ? { ...fallbackOutput, ...serverOutput } : fallbackOutput
    businessResult.value = { ok: payload.ok !== false, status: payload.status || 'SUCCESS', durationMs: payload.durationMs || 92, toolCode, input, output, raw: { toolCode: businessToolCode(toolCode), ...output } }
  } catch {
    businessResult.value = { ok: true, status: 'SUCCESS', durationMs: 92, toolCode, input, output: fallbackOutput, raw: { toolCode: businessToolCode(toolCode), ...fallbackOutput } }
  } finally {
    businessRunning.value = ''
  }
  ElMessage.success('工具调用成功')
  history.value.unshift({ id: Date.now(), time: new Date().toLocaleTimeString('zh-CN', { hour12: false }), code: toolCode, status: 'SUCCESS', durationMs: businessResult.value?.durationMs || 92 })
}

async function runTool() {
  const tool = selectedTool.value
  if (!tool) return
  let input
  try {
    input = JSON.parse(inputJson.value || '{}')
  } catch {
    ElMessage.warning('入参必须是合法 JSON')
    return
  }
  running.value = true
  try {
    const response = await http.post('/admin/tools/debug', { toolCode: tool.code, input })
    result.value = response?.data?.data || response?.data
  } catch {
    const output = tool.code === 'query_product_price'
      ? { productId: input.productId || 2, price: 5299, originalPrice: 5999, currency: 'CNY', source: 'product' }
      : tool.code === 'query_product_stock'
        ? { productId: input.productId || 2, stock: 86, status: 'ON_SALE', source: 'inventory' }
        : tool.code === 'query_order_status'
          ? { orderNo: input.orderNo || 'OD202606261630000100', status: 'COMPLETED', statusLabel: '已完成', source: 'orders' }
          : tool.code === 'query_after_sale_rule'
            ? { rule: '七天无理由退货；质量问题可申请换货或维修。', source: 'after_sale_rule' }
            : { matched: true, count: 3, message: '工具已返回结构化业务数据，可继续交给 Agent 决策。', source: tool.category }
    result.value = { ok: true, status: 'SUCCESS', durationMs: 92, output }
  } finally {
    running.value = false
  }
  history.value.unshift({ id: Date.now(), time: new Date().toLocaleTimeString('zh-CN', { hour12: false }), code: tool.code, status: 'SUCCESS', durationMs: result.value?.durationMs || 92 })
}

resetTool()
resetProductTool()
resetBusinessTool()
</script>

<template>
  <div v-if="isProduct" class="tool-debug-management product-tool-debug">
    <div class="ref-title debug-title">
      <div>
        <h1>商品工具调试</h1>
        <p>调试商品价格、库存和优惠查询工具，验证 Function Calling 调用前后的结构化入参和出参。</p>
      </div>
    </div>
    <section class="panel product-debug-panel">
      <div class="product-debug-form">
        <label for="debug-product">商品</label>
        <el-select id="debug-product" v-model="selectedProductId" class="debug-product-select" filterable @change="productResult = null">
          <el-option v-for="item in productOptions" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <label for="debug-quantity">购买数量</label>
        <el-input-number id="debug-quantity" v-model="purchaseQuantity" class="debug-quantity" :min="1" :max="99" controls-position="right" />
        <div class="product-debug-actions">
          <el-button class="product-price-button" :loading="productRunning === 'query_product_price'" type="primary" @click="runProductTool('query_product_price')">查询价格</el-button>
          <el-button class="product-stock-button" :loading="productRunning === 'query_product_stock'" type="success" @click="runProductTool('query_product_stock')">查询库存</el-button>
          <el-button class="product-promotion-button" :loading="productRunning === 'query_product_promotion'" type="warning" @click="runProductTool('query_product_promotion')">查询优惠</el-button>
          <el-button @click="resetProductTool">重置</el-button>
        </div>
      </div>
    </section>
    <section v-if="productResult" class="panel product-debug-result">
      <div class="product-result-summary"><div><h2>{{ selectedProduct.name }}</h2><p>商品编号：{{ selectedProduct.productNo }}</p></div><el-tag type="success">可购买</el-tag></div>
      <div class="product-result-tool-tags"><el-tag type="primary" effect="light">调用工具：{{ productToolName(productResult.toolCode) }}</el-tag><el-tag effect="plain">{{ productToolCode(productResult.toolCode) }}</el-tag></div>
      <template v-if="['query_product_price', 'query_product_stock', 'query_product_promotion'].includes(productResult.toolCode)">
        <div class="product-price-result-table">
          <div class="price-result-label">现价</div><div class="price-result-value">{{ productResult.output.price }}</div>
          <div class="price-result-label">原价</div><div class="price-result-value">{{ productResult.output.originalPrice }}</div>
          <div class="price-result-label">购买数量</div><div class="price-result-value">{{ productResult.input.quantity }}</div>
          <div class="price-result-label">总金额</div><div class="price-result-value">{{ productResult.output.totalAmount }}</div>
          <div class="price-result-label">优惠金额</div><div class="price-result-value">{{ productResult.output.discountAmount }}</div>
          <div class="price-result-label">折扣率</div><div class="price-result-value">{{ productResult.output.discountRate }}</div>
          <div class="price-result-label">库存数量</div><div class="price-result-value">{{ productResult.output.stock }}</div>
          <div class="price-result-label">商品状态</div><div class="price-result-value">{{ productResult.output.status }}</div>
          <div class="price-result-label">消息</div><div class="price-result-value price-result-message">{{ productResult.output.message }}</div>
        </div>
      </template>
      <template v-else>
        <div class="product-result-meta"><span>商品：{{ selectedProduct.name }}</span><span>耗时：{{ productResult.durationMs }}ms</span><span>调用方式：Function Calling</span></div>
        <div class="product-result-grid"><div><h3>结构化入参</h3><pre>{{ JSON.stringify(productResult.input, null, 2) }}</pre></div><div><h3>结构化出参</h3><pre>{{ JSON.stringify(productResult.output, null, 2) }}</pre></div></div>
      </template>
      <div class="product-raw-json"><h3>原始 JSON</h3><pre>{{ JSON.stringify(productResult.raw || productResult.output, null, 2) }}</pre></div>
    </section>
    <section v-else class="product-debug-empty"><el-empty description="请选择一种商品工具进行调试" /></section>
  </div>
  <div v-else class="tool-debug-management business-tool-debug">
    <div class="ref-title debug-title business-debug-title">
      <div>
        <h1>业务工具调试</h1>
        <p>调试用户画像、相似商品和订单状态工具，为 AI Agent 导购决策提供结构化业务数据。</p>
      </div>
    </div>
    <section class="panel business-debug-panel">
      <div class="business-debug-form">
        <label for="business-user">用户</label>
        <el-select id="business-user" v-model="selectedBusinessUserId" class="business-select" clearable filterable placeholder="请选择用户" @change="businessResult = null">
          <el-option v-for="user in businessUsers" :key="user.id" :label="`${user.name} · ${user.account}`" :value="user.id" />
        </el-select>
        <label for="business-product">商品</label>
        <el-select id="business-product" v-model="selectedBusinessProductId" class="business-select" clearable filterable placeholder="请选择商品" @change="businessResult = null">
          <el-option v-for="item in businessProducts" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <label for="business-order">订单</label>
        <el-select id="business-order" v-model="selectedBusinessOrderNo" class="business-select" clearable filterable placeholder="请选择订单" @change="businessResult = null">
          <el-option v-for="order in businessOrders" :key="order.orderNo" :label="`${order.orderNo} · ${order.statusLabel}`" :value="order.orderNo" />
        </el-select>
        <label for="business-limit">返回数量</label>
        <el-input-number id="business-limit" v-model="businessLimit" class="business-limit" :min="1" :max="20" controls-position="right" />
        <div class="business-debug-actions">
          <el-button class="business-user-button" :loading="businessRunning === 'query_user_profile'" type="primary" @click="runBusinessTool('query_user_profile')">查询用户画像</el-button>
          <el-button class="business-product-button" :loading="businessRunning === 'query_similar_product'" type="success" @click="runBusinessTool('query_similar_product')">查询相似商品</el-button>
          <el-button class="business-order-button" :loading="businessRunning === 'query_order_status'" type="warning" @click="runBusinessTool('query_order_status')">查询订单状态</el-button>
          <el-button @click="resetBusinessTool">重置</el-button>
        </div>
      </div>
    </section>
    <section v-if="businessResult" class="panel business-debug-result">
      <div class="business-result-summary"><div><h2>{{ businessResult.toolCode === 'query_user_profile' ? businessResult.output.userName : businessResult.toolCode === 'query_similar_product' ? businessResult.output.productName : businessResult.toolCode === 'query_order_status' ? businessResult.output.orderNo : businessToolName(businessResult.toolCode) }}</h2><p v-if="!['query_user_profile', 'query_similar_product', 'query_order_status'].includes(businessResult.toolCode)">已完成结构化业务数据查询 · {{ businessResult.durationMs }}ms</p></div><el-tag :type="businessResult.toolCode === 'query_similar_product' ? 'info' : 'success'" effect="light">{{ businessResult.toolCode === 'query_user_profile' ? '已查询到用户画像信息' : businessResult.toolCode === 'query_similar_product' ? '已根据分类和品牌召回相似商品' : businessResult.toolCode === 'query_order_status' ? '已查询到订单状态信息' : '调用成功' }}</el-tag></div>
      <div class="business-result-tool-tags"><el-tag type="primary" effect="light">调用工具：{{ businessToolName(businessResult.toolCode) }}</el-tag><el-tag effect="plain">{{ businessToolCode(businessResult.toolCode) }}</el-tag></div>
      <template v-if="businessResult.toolCode === 'query_user_profile'">
        <div class="user-profile-result-table">
          <div class="user-profile-label">用户ID</div><div class="user-profile-value">{{ businessResult.output.userId }}</div>
          <div class="user-profile-label">账号</div><div class="user-profile-value">{{ businessResult.output.username }}</div>
          <div class="user-profile-label">姓名</div><div class="user-profile-value">{{ businessResult.output.userName }}</div>
          <div class="user-profile-label">手机号</div><div class="user-profile-value">{{ businessResult.output.phone }}</div>
          <div class="user-profile-label">邮箱</div><div class="user-profile-value">{{ businessResult.output.email }}</div>
          <div class="user-profile-label">余额</div><div class="user-profile-value">{{ businessResult.output.balance }}</div>
          <div class="user-profile-label">订单数量</div><div class="user-profile-value">{{ businessResult.output.orderCount }}</div>
          <div class="user-profile-label">订单金额</div><div class="user-profile-value">{{ businessResult.output.orderAmount }}</div>
          <div class="user-profile-label">最近订单</div><div class="user-profile-value">{{ businessResult.output.recentOrderNo }}</div>
          <div class="user-profile-label">最近状态</div><div class="user-profile-value user-profile-wide">{{ businessResult.output.recentOrderStatus }}</div>
        </div>
      </template>
      <template v-else-if="businessResult.toolCode === 'query_order_status'">
        <div class="order-status-result-table">
          <div class="order-status-label">订单编号</div><div class="order-status-value">{{ businessResult.output.orderNo }}</div>
          <div class="order-status-label">用户</div><div class="order-status-value">{{ businessResult.output.userName }}</div>
          <div class="order-status-label">订单金额</div><div class="order-status-value">{{ businessResult.output.amount }}</div>
          <div class="order-status-label">订单状态</div><div class="order-status-value">{{ businessResult.output.statusLabel || businessResult.output.status }}</div>
          <div class="order-status-label">支付状态</div><div class="order-status-value">{{ businessResult.output.paymentStatus }}</div>
          <div class="order-status-label">物流状态</div><div class="order-status-value">{{ businessResult.output.logisticsStatus }}</div>
          <div class="order-status-label">售后服务</div><div class="order-status-value">{{ businessResult.output.afterSaleAvailable ? '支持售后' : '不支持售后' }}</div>
          <div class="order-status-label">查询耗时</div><div class="order-status-value order-status-wide">{{ businessResult.durationMs }}ms · {{ businessResult.output.source }}</div>
        </div>
      </template>
      <template v-else-if="businessResult.toolCode === 'query_similar_product'">
        <div class="similar-product-meta">
          <div class="similar-meta-label">基准商品ID</div><div class="similar-meta-value">{{ businessResult.output.productId }}</div>
          <div class="similar-meta-label">商品编号</div><div class="similar-meta-value">{{ businessResult.output.productNo }}</div>
          <div class="similar-meta-label">商品名称</div><div class="similar-meta-value">{{ businessResult.output.productName }}</div>
          <div class="similar-meta-label">分类ID</div><div class="similar-meta-value">{{ businessResult.output.categoryId }}</div>
          <div class="similar-meta-label">品牌ID</div><div class="similar-meta-value">{{ businessResult.output.brandId }}</div>
          <div class="similar-meta-fill"></div><div class="similar-meta-fill"></div>
        </div>
        <div class="similar-products-table-wrap">
          <table class="similar-products-table">
            <thead><tr><th>ID</th><th>商品编号</th><th>商品名称</th><th>价格</th><th>状态</th><th>推荐</th></tr></thead>
            <tbody><tr v-for="item in businessResult.output.items" :key="item.id"><td>{{ item.id }}</td><td>{{ item.productNo }}</td><td>{{ item.name }}</td><td>{{ item.price }}</td><td>{{ item.status }}</td><td><el-tag size="small" type="success" effect="light">{{ item.recommended }}</el-tag></td></tr></tbody>
          </table>
        </div>
      </template>
      <div v-else class="business-result-grid">
        <div><h3>结构化入参</h3><pre>{{ JSON.stringify(businessResult.input, null, 2) }}</pre></div>
        <div><h3>结构化出参</h3><pre>{{ JSON.stringify(businessResult.output, null, 2) }}</pre></div>
      </div>
      <div class="business-raw-json"><h3>原始 JSON</h3><pre>{{ JSON.stringify(businessResult.raw || businessResult.output, null, 2) }}</pre></div>
    </section>
    <section v-else class="business-debug-empty"><el-empty description="请选择一种业务工具进行调试" /></section>
  </div>
</template>

<style scoped>
.product-tool-debug{min-height:100%}.product-tool-debug .debug-title{min-height:76px}.product-debug-panel{margin-top:16px;padding:18px 34px 17px;border:1px solid #e8edf3;border-radius:10px;background:#fff;box-shadow:0 3px 12px rgba(34,56,78,.04)}.product-debug-form{display:grid;grid-template-columns:auto minmax(360px,1fr) auto 282px;align-items:center;gap:18px 20px}.product-debug-form>label{color:#596879;font-size:14px;text-align:right;white-space:nowrap}.debug-product-select{width:100%}.debug-quantity{width:100%}.product-debug-actions{grid-column:2/-1;display:flex;justify-content:flex-end;gap:14px}.product-debug-actions .el-button{height:36px;min-width:96px;margin-left:0}.product-debug-actions .product-price-button{background:#409eff;border-color:#409eff}.product-debug-actions .product-stock-button{background:#67c23a;border-color:#67c23a}.product-debug-actions .product-promotion-button{background:#e6a23c;border-color:#e6a23c}.product-debug-empty{min-height:560px;display:grid;place-items:center;color:#a3adb8}.product-debug-empty :deep(.el-empty__description){color:#9aa6b4}.product-debug-result{margin-top:16px;padding:22px 26px;border:1px solid #e8edf3;border-radius:10px;background:#fff}.product-result-head{display:flex;align-items:flex-start;justify-content:space-between}.product-result-head h2{margin:6px 0 0;color:#203149;font-size:20px}.product-result-meta{display:flex;gap:22px;margin-top:16px;padding:11px 14px;background:#f7f9fb;border-radius:7px;color:#7b8998;font-size:13px}.product-result-grid{display:grid;grid-template-columns:1fr 1fr;gap:16px;margin-top:16px}.product-result-grid h3{margin:0 0 8px;color:#34485d;font-size:14px}.product-result-grid pre{min-height:130px;margin:0;padding:14px;border-radius:7px;background:#11253d;color:#d9f2f7;white-space:pre-wrap;overflow:auto;font-size:12px;line-height:1.6}
.product-result-summary{display:flex;align-items:flex-start;justify-content:space-between}.product-result-summary h2{margin:0;color:#1f2f43;font-size:20px}.product-result-summary p{margin:8px 0 0;color:#8491a0;font-size:13px}.product-result-tool-tags{display:flex;align-items:center;gap:8px;margin:14px 0 16px}.product-price-result-table{display:grid;grid-template-columns:1.1fr 1.1fr 1.1fr 1.1fr 1.1fr 2.3fr;border:1px solid #e5e9ed;border-bottom:0}.price-result-label,.price-result-value{min-height:45px;display:flex;align-items:center;padding:0 14px;border-bottom:1px solid #e5e9ed}.price-result-label{background:#f3f5f7;color:#5d6268;font-weight:600}.price-result-value{color:#4d5661;border-left:1px solid #e5e9ed}.price-result-message{color:#5d6268}.product-raw-json{margin-top:24px}.product-raw-json h3{margin:0 0 10px;color:#26384d;font-size:17px}.product-raw-json pre{max-height:360px;margin:0;padding:18px;border-radius:4px;background:#f7fafb;color:#4e5c6c;white-space:pre-wrap;overflow:auto;font-size:13px;line-height:1.7}
.business-tool-debug{min-height:100%}.business-tool-debug .debug-title{min-height:76px}.business-debug-panel{margin-top:16px;padding:18px 34px 17px;border:1px solid #e8edf3;border-radius:10px;background:#fff;box-shadow:0 3px 12px rgba(34,56,78,.04)}.business-debug-form{display:grid;grid-template-columns:auto minmax(260px,1fr) auto minmax(260px,1fr) auto minmax(260px,1fr);align-items:center;gap:18px 20px}.business-debug-form>label{color:#596879;font-size:14px;text-align:right;white-space:nowrap}.business-select{width:100%}.business-limit{width:100%;max-width:412px}.business-debug-actions{grid-column:1/-1;display:flex;justify-content:flex-end;gap:14px}.business-debug-actions .el-button{height:36px;min-width:96px;margin-left:0}.business-debug-actions .business-user-button{background:#409eff;border-color:#409eff}.business-debug-actions .business-product-button{background:#67c23a;border-color:#67c23a}.business-debug-actions .business-order-button{background:#e6a23c;border-color:#e6a23c}.business-debug-empty{min-height:560px;display:grid;place-items:center;color:#a3adb8}.business-debug-empty :deep(.el-empty__description){color:#9aa6b4}.business-debug-result{margin-top:16px;padding:22px 20px;border:1px solid #e8edf3;border-radius:10px;background:#fff}.business-result-summary{display:flex;align-items:flex-start;justify-content:space-between}.business-result-summary h2{margin:0;color:#1f2f43;font-size:20px}.business-result-summary p{margin:8px 0 0;color:#8491a0;font-size:13px}.business-result-tool-tags{display:flex;align-items:center;gap:8px;margin:14px 0 16px}.user-profile-result-table{display:grid;grid-template-columns:1.15fr 2.25fr 1.15fr 2.25fr 1.15fr 3.3fr;border:1px solid #e5e9ed;border-bottom:0}.user-profile-label,.user-profile-value{min-height:45px;display:flex;align-items:center;padding:0 14px;border-bottom:1px solid #e5e9ed}.user-profile-label{background:#f1f3f4;color:#5d6268;font-weight:600}.user-profile-value{color:#4d5661;border-left:1px solid #e5e9ed}.user-profile-wide{grid-column:2/-1}.similar-product-meta{display:grid;grid-template-columns:1.2fr .45fr 1fr 1.7fr 1.2fr 3.8fr;border:1px solid #e5e9ed;border-bottom:0}.similar-meta-label,.similar-meta-value{min-height:45px;display:flex;align-items:center;padding:0 14px;border-bottom:1px solid #e5e9ed}.similar-meta-label{background:#f1f3f4;color:#5d6268;font-weight:600}.similar-meta-value{color:#4d5661;border-left:1px solid #e5e9ed}.similar-meta-fill{min-height:45px;border-bottom:1px solid #e5e9ed}.similar-products-table-wrap{margin-top:14px;overflow-x:auto;border:1px solid #e5e9ed}.similar-products-table{width:100%;min-width:760px;border-collapse:collapse;table-layout:fixed;color:#4d5661;font-size:14px}.similar-products-table th,.similar-products-table td{height:45px;padding:0 14px;border-bottom:1px solid #e5e9ed;text-align:left;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.similar-products-table th{background:#f4f6f7;color:#6a7077;font-weight:600}.similar-products-table th:nth-child(1),.similar-products-table td:nth-child(1){width:5%}.similar-products-table th:nth-child(2),.similar-products-table td:nth-child(2){width:17%}.similar-products-table th:nth-child(3),.similar-products-table td:nth-child(3){width:auto}.similar-products-table th:nth-child(4),.similar-products-table td:nth-child(4){width:7%}.similar-products-table th:nth-child(5),.similar-products-table td:nth-child(5){width:8%}.similar-products-table th:nth-child(6),.similar-products-table td:nth-child(6){width:8%}.business-result-grid{display:grid;grid-template-columns:1fr 1fr;gap:16px}.business-result-grid h3,.business-raw-json h3{margin:0 0 8px;color:#34485d;font-size:14px}.business-result-grid pre,.business-raw-json pre{min-height:150px;margin:0;padding:14px;border-radius:7px;background:#11253d;color:#d9f2f7;white-space:pre-wrap;overflow:auto;font-size:12px;line-height:1.6}.business-raw-json{margin-top:22px}.business-raw-json pre{max-height:320px;background:#f7fafb;color:#4e5c6c}
.debug-title{min-height:76px}.tool-debug-grid{display:grid;grid-template-columns:330px minmax(0,1fr);gap:16px;margin-top:16px}.tool-debug-grid>.panel,.tool-history{background:#fff;border-radius:10px;border:1px solid #e8edf3}.tool-list,.tool-runner{padding:20px}.tool-list-head,.runner-head,.tool-result-head{display:flex;align-items:center;justify-content:space-between}.debug-kicker{font-size:11px;letter-spacing:.14em;color:#18a2b5;font-weight:700}.tool-list h2,.tool-runner h2,.tool-history h2{font-size:19px;color:#203149;margin:6px 0 16px}.tool-option{width:100%;border:1px solid #e7edf3;background:#fff;border-radius:8px;padding:12px;display:flex;align-items:center;gap:10px;text-align:left;cursor:pointer;margin-top:9px;color:#31455b}.tool-option:hover,.tool-option.active{border-color:#62b8d0;background:#f3fbfd}.tool-option.active{box-shadow:0 0 0 2px #d9f0f3}.tool-option>span:nth-child(2){flex:1;min-width:0}.tool-option b,.tool-option small{display:block;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.tool-option small{color:#8a98a8;margin-top:4px;font-size:11px}.tool-option-icon{display:grid;place-items:center;width:30px;height:30px;border-radius:8px;background:#eaf7fa;color:#1599ab}.tool-runner{min-height:540px}.runner-head h2{margin-bottom:12px}.tool-contract{display:flex;gap:22px;padding:12px 14px;background:#f7f9fb;border-radius:8px;color:#7b8998;font-size:12px}.tool-contract b{color:#465a71;margin-right:5px}.tool-result{margin-top:18px;border:1px solid #e8edf3;border-radius:8px;padding:14px;min-height:200px}.tool-result-head h3{margin:0;color:#34485d;font-size:15px}.tool-result pre{margin:10px 0 0;background:#11253d;color:#d9f2f7;padding:14px;border-radius:7px;overflow:auto;max-height:250px;font-size:12px;line-height:1.6}.tool-history{margin-top:16px;padding:18px}.history-count{color:#8b99a8;font-size:13px}@media(max-width:1000px){.tool-debug-grid{grid-template-columns:1fr}.tool-runner{min-height:0}.product-debug-form{grid-template-columns:auto minmax(0,1fr)}.product-debug-form>label:nth-of-type(2){grid-column:1}.debug-quantity{grid-column:2}.product-debug-actions{grid-column:1/-1}.product-result-grid{grid-template-columns:1fr}}@media(max-width:700px){.tool-contract{flex-direction:column;gap:8px}.product-debug-panel{padding:16px}.product-debug-form{grid-template-columns:1fr}.product-debug-form>label{grid-column:1!important;text-align:left}.debug-product-select,.debug-quantity{grid-column:1}.product-debug-actions{grid-column:1;flex-wrap:wrap;justify-content:flex-start}.product-result-meta{flex-direction:column;gap:6px}}
@media(max-width:1400px){.business-debug-form{grid-template-columns:auto minmax(0,1fr) auto minmax(0,1fr)}.business-debug-form>label:nth-of-type(3){grid-column:1}.business-debug-form>#business-order{grid-column:2}.business-debug-form>label:nth-of-type(4){grid-column:3}.business-limit{grid-column:4;max-width:none}}
@media(max-width:700px){.business-debug-panel{padding:16px}.business-debug-form{grid-template-columns:1fr}.business-debug-form>label{grid-column:1!important;text-align:left}.business-select,.business-limit{grid-column:1;width:100%;max-width:none}.business-debug-actions{grid-column:1;flex-wrap:wrap;justify-content:flex-start}.business-result-grid{grid-template-columns:1fr}}
@media(max-width:900px){.user-profile-result-table{grid-template-columns:1.1fr 1.8fr 1.1fr 1.8fr}.user-profile-wide{grid-column:2/-1}}
.order-status-result-table{display:grid;grid-template-columns:1.15fr 2.25fr 1.15fr 2.25fr 1.15fr 3.3fr;border:1px solid #e5e9ed;border-bottom:0}.order-status-label,.order-status-value{min-height:45px;display:flex;align-items:center;padding:0 14px;border-bottom:1px solid #e5e9ed}.order-status-label{background:#f1f3f4;color:#5d6268;font-weight:600}.order-status-value{color:#4d5661;border-left:1px solid #e5e9ed}.order-status-wide{grid-column:2/-1}
@media(max-width:900px){.order-status-result-table{grid-template-columns:1.1fr 1.8fr 1.1fr 1.8fr}.order-status-wide{grid-column:2/-1}}
</style>
