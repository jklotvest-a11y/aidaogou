import axios from 'axios'
import { catalog } from './catalog'
import { catalogImageMap } from './catalog-image-map'

export const http = axios.create({ baseURL: import.meta.env.VITE_API_BASE_URL || '/api', timeout: 15000 })
http.interceptors.request.use((config) => { const token = localStorage.getItem('aidaogou_token'); if (token) config.headers.Authorization = `Bearer ${token}`; return config })

// 管理端接口被拒绝时，不要让各页面静默渲染成“空数据”。最常见的原因是
// 浏览器保留了已过期的 JWT，或先前演示模式留下了 demo-token；清理后回到登录页，
// 重新登录即可拿到数据库中的真实数据。
let redirectingToLogin = false
http.interceptors.response.use(
  response => response,
  (error) => {
    const status = error.response?.status
    const requestUrl = String(error.config?.url || '')
    const isExpiredAdminSession = localStorage.getItem('aidaogou_role') === 'ADMIN' &&
      requestUrl.includes('/admin/') && [401, 403].includes(status)
    if (isExpiredAdminSession && !redirectingToLogin && !location.pathname.startsWith('/login')) {
      redirectingToLogin = true
      localStorage.removeItem('aidaogou_token')
      localStorage.removeItem('aidaogou_role')
      location.assign('/login?reason=session-expired')
    }
    return Promise.reject(error)
  }
)

async function unwrap (request) {
  const { data } = await request
  if (!data || data.code !== 0) throw new Error(data?.message || '请求失败')
  return data.data
}

export const shopApi = {
  products: (params = {}) => unwrap(http.get('/products', { params })),
  product: (id) => unwrap(http.get(`/products/${id}`)),
  guide: (need, budget) => unwrap(http.post('/ai/guide', { need, budget })),
  answer: (question, productId) => unwrap(http.post('/ai/questions', { type: 'knowledge', question, productId })),
  favorites: () => unwrap(http.get('/favorites')),
  toggleFavorite: (id) => unwrap(http.post(`/favorites/${id}/toggle`)),
  cart: () => unwrap(http.get('/cart')),
  addCart: (id, quantity = 1) => unwrap(http.post(`/cart/${id}`, { quantity })),
  updateCart: (id, quantity, selected = true) => unwrap(http.put(`/cart/${id}`, { quantity, selected })),
  removeCart: (id) => unwrap(http.delete(`/cart/${id}`)),
  wallet: () => unwrap(http.get('/wallet')),
  recharge: (amount) => unwrap(http.post('/wallet/recharges/test', { amount })),
  checkout: (productIds, address) => unwrap(http.post('/orders/checkout', { productIds, ...address })),
  orders: () => unwrap(http.get('/orders')),
  review: (orderItemId, form) => unwrap(http.post(`/orders/items/${orderItemId}/reviews`, { score: form.rating, content: form.content, images: form.images })),
  profile: () => unwrap(http.get('/account/profile')),
  updateProfile: (profile) => unwrap(http.put('/account/profile', profile)),
  addresses: () => unwrap(http.get('/account/addresses')),
  saveAddress: (address) => unwrap(address.id ? http.put(`/account/addresses/${address.id}`, address) : http.post('/account/addresses', address)),
  deleteAddress: (id) => unwrap(http.delete(`/account/addresses/${id}`))
}

const products = catalog.map((product) => ({
  ...product,
  imageUrl: catalogImageMap[product.id] || product.cover,
  cover: catalogImageMap[product.id] || product.cover
}))
const delay = (value) => new Promise((resolve) => setTimeout(() => resolve(value), 280))
export const demoApi = {
  products: (filters = {}) => delay(products.filter(p => (!filters.keyword || p.name.includes(filters.keyword) || p.brand.includes(filters.keyword)) && (!filters.category || p.category === filters.category) && (!filters.brand || p.brand === filters.brand)).sort((a, b) => {
    const order = { '笔记本电脑': 0, '手机通讯': 1, '耳机音响': 2, '健身装备': 3, '个护清洁': 4, '清洁电器': 5, '智能穿戴': 6 }
    return (order[a.category] ?? 99) - (order[b.category] ?? 99) || a.id - b.id
  })),
  guide: async (need, budget) => delay({
    summary: `根据“${need || '高性价比 3C 产品'}”${budget ? `和 ${budget} 元预算` : ''}，已为你完成真实库存与价格核验。`,
    items: (() => {
      const text = need || ''
      const target = /笔记|电脑|办公|代码|编程|学习/.test(text) ? '笔记本电脑' : /耳机|音响|降噪|音乐/.test(text) ? '耳机音响' : /手机|通讯|拍照/.test(text) ? '手机通讯' : ''
      const pool = products.filter(p => (!target || p.category === target) && (!budget || p.price <= Number(budget)))
      return pool.sort((a, b) => b.rating - a.rating || a.price - b.price).slice(0, 3).map((p, i) => ({ ...p, reason: i === 0 ? '性能、预算与使用场景匹配度最高，现货充足。' : '作为相近需求的高性价比备选，参数覆盖核心诉求。' }))
    })(),
    steps: [{ name: '理解购买需求', status: 'success', duration: 182 }, { name: '检索商品知识库', status: 'success', duration: 341 }, { name: '核验实时价格与库存', status: 'success', duration: 96 }, { name: '生成可解释推荐', status: 'success', duration: 418 }]
  }),
  answer: (question) => delay({ answer: question.includes('售后') ? '该商品支持 7 天无理由退货；质量问题可在签收后 15 天内申请售后。' : '我已基于商品知识库和实时数据为你检索。当前推荐商品均有库存，详情页可查看完整参数。', source: '商品知识库 / 实时库存工具' })
}
