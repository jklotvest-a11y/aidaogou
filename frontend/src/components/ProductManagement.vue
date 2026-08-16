<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { catalog } from '../catalog'
import { catalogImageMap } from '../catalog-image-map'
import { http } from '../api'

const categoryOptions = ref([...new Set(catalog.map(item => item.category))])
const brandOptions = ref([...new Set(catalog.map(item => item.brand))].sort((a, b) => a.localeCompare(b, 'zh-CN')))
const categoryOrder = { '笔记本电脑': 0, '手机通讯': 1, '耳机音响': 2, '健身装备': 3, '个护清洁': 4, '清洁电器': 5, '智能穿戴': 6 }

function demoProduct (item, index) {
  return {
    id: item.id,
    productNo: `SP20260626${String(item.id).padStart(4, '0')}`,
    name: item.name,
    category: item.category,
    brand: item.brand,
    price: Number(item.price),
    originalPrice: Math.round(Number(item.price) * 1.12 * 100) / 100,
    stock: Number(item.stock || 0),
    recommend: Number(item.rating || 0) >= 4.7,
    status: true,
    sortOrder: item.id,
    coverUrl: catalogImageMap[item.id] || item.cover,
    specs: item.specs,
    description: item.desc,
    sellingPoints: item.specs,
    tags: item.tag,
    galleryUrls: [catalogImageMap[item.id] || item.cover].filter(Boolean),
    sourcePlatform: item.sourcePlatform,
    updatedAt: `2026-06-26 12:${String(5 + (index % 50)).padStart(2, '0')}:00`
  }
}

const demoProducts = catalog.map(demoProduct)
const productRows = ref([])
const productLoading = ref(false)
const productSaving = ref(false)
const productEditorOpen = ref(false)
const selectedRows = ref([])
const loadSequence = ref(0)
const page = ref(1)
const pageSize = 10
const filters = ref({ keyword: '', productNo: '', category: '', brand: '', status: '' })
const editor = ref({ id: null, productNo: '', name: '', category: categoryOptions.value[0] || '', brand: brandOptions.value[0] || '', price: 0, originalPrice: 0, stock: 0, recommend: false, status: true, sortOrder: 1, coverUrl: '', galleryUrls: [], sellingPoints: '', tags: '', specs: '', description: '' })
const coverFileInput = ref(null)
const galleryFileInput = ref(null)

const sortedRows = computed(() => [...productRows.value].sort((a, b) => Number(a.sortOrder || 0) - Number(b.sortOrder || 0) || Number(a.id || 0) - Number(b.id || 0)))
const total = computed(() => sortedRows.value.length)
const pagedRows = computed(() => sortedRows.value.slice((page.value - 1) * pageSize, page.value * pageSize))

function readDemoProducts () {
  try {
    const stored = JSON.parse(localStorage.getItem('aidaogou_admin_products') || 'null')
    return Array.isArray(stored) && stored.length ? stored : [...demoProducts]
  } catch (_) {
    return [...demoProducts]
  }
}

function saveDemoProducts () {
  localStorage.setItem('aidaogou_admin_products', JSON.stringify(productRows.value))
}

function readStoredList (key) {
  try {
    const value = JSON.parse(localStorage.getItem(key) || 'null')
    return Array.isArray(value) ? value : []
  } catch (_) {
    return []
  }
}

function mergeOptionNames (current, names) {
  const merged = new Set(current)
  names.forEach(name => {
    const value = String(name || '').trim()
    if (value) merged.add(value)
  })
  return [...merged].sort((a, b) => a.localeCompare(b, 'zh-CN'))
}

async function loadCatalogOptions () {
  const storedCategories = readStoredList('aidaogou_admin_categories').map(item => item.name)
  const storedBrands = readStoredList('aidaogou_admin_brands').map(item => item.name)
  categoryOptions.value = mergeOptionNames(categoryOptions.value, storedCategories)
  brandOptions.value = mergeOptionNames(brandOptions.value, storedBrands)
  const [categoryResult, brandResult] = await Promise.allSettled([
    http.get('/admin/categories'),
    http.get('/admin/brands')
  ])
  if (categoryResult.status === 'fulfilled' && Array.isArray(categoryResult.value.data?.data)) {
    categoryOptions.value = mergeOptionNames(categoryOptions.value, categoryResult.value.data.data.map(item => item.name))
  }
  if (brandResult.status === 'fulfilled' && Array.isArray(brandResult.value.data?.data)) {
    brandOptions.value = mergeOptionNames(brandOptions.value, brandResult.value.data.data.map(item => item.name))
  }
}

function saveStoredReference (key, value, type) {
  const records = readStoredList(key)
  if (records.some(item => String(item.name || '').trim() === value)) return
  records.push({ id: Date.now() + Math.random(), name: value, icon: type === 'category' ? '▦' : undefined, logoUrl: type === 'brand' ? '' : undefined, officialUrl: type === 'brand' ? '' : undefined, sortOrder: records.length + 1, status: true, description: '由商品新增自动同步', updatedAt: new Date().toLocaleString('zh-CN', { hour12: false }).replaceAll('/', '-') })
  localStorage.setItem(key, JSON.stringify(records))
}

async function ensureCategoryReference (name) {
  const value = String(name || '').trim()
  if (!value || categoryOptions.value.includes(value)) return
  try {
    await http.post('/admin/categories', { name: value, icon: '▦', sortOrder: categoryOptions.value.length + 1, status: true, description: '由商品新增自动创建' })
  } catch (_) {
    // Continue with local demo persistence when the backend is unavailable.
  }
  saveStoredReference('aidaogou_admin_categories', value, 'category')
  categoryOptions.value = mergeOptionNames(categoryOptions.value, [value])
  window.dispatchEvent(new CustomEvent('aidaogou:catalog-options-updated'))
}

async function ensureBrandReference (name) {
  const value = String(name || '').trim()
  if (!value || brandOptions.value.includes(value)) return
  try {
    await http.post('/admin/brands', { name: value, sortOrder: brandOptions.value.length + 1, status: true, description: '由商品新增自动创建' })
  } catch (_) {
    // Continue with local demo persistence when the backend is unavailable.
  }
  saveStoredReference('aidaogou_admin_brands', value, 'brand')
  brandOptions.value = mergeOptionNames(brandOptions.value, [value])
  window.dispatchEvent(new CustomEvent('aidaogou:catalog-options-updated'))
}

function readFileAsDataUrl (file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => resolve(String(reader.result || ''))
    reader.onerror = reject
    reader.readAsDataURL(file)
  })
}

async function onCoverFileChange (event) {
  const file = event.target.files?.[0]
  if (!file) return
  try {
    editor.value.coverUrl = await readFileAsDataUrl(file)
    if (!editor.value.galleryUrls.length) editor.value.galleryUrls = [editor.value.coverUrl]
  } catch (_) {
    ElMessage.error('封面读取失败，请重试')
  } finally {
    event.target.value = ''
  }
}

async function onGalleryFileChange (event) {
  const files = [...(event.target.files || [])]
  if (!files.length) return
  try {
    const urls = await Promise.all(files.map(readFileAsDataUrl))
    editor.value.galleryUrls = [...(editor.value.galleryUrls || []), ...urls].filter(Boolean).slice(0, 8)
  } catch (_) {
    ElMessage.error('相册图片读取失败，请重试')
  } finally {
    event.target.value = ''
  }
}

function chooseCover () {
  coverFileInput.value?.click()
}

function chooseGallery () {
  galleryFileInput.value?.click()
}

function removeGalleryImage (index) {
  editor.value.galleryUrls = (editor.value.galleryUrls || []).filter((_, imageIndex) => imageIndex !== index)
  if (editor.value.coverUrl && !editor.value.galleryUrls.includes(editor.value.coverUrl)) editor.value.coverUrl = editor.value.galleryUrls[0] || ''
}

function fallbackProducts (filterSnapshot = filters.value) {
  const f = filterSnapshot
  productRows.value = readDemoProducts().filter(row => {
    const keywordMatch = !f.keyword || [row.name, row.brand, row.category].some(value => String(value || '').includes(f.keyword.trim()))
    const numberMatch = !f.productNo || String(row.productNo || '').includes(f.productNo.trim())
    const categoryMatch = !f.category || row.category === f.category
    const brandMatch = !f.brand || row.brand === f.brand
    const statusMatch = !f.status || String(row.status ? 1 : 0) === f.status
    return keywordMatch && numberMatch && categoryMatch && brandMatch && statusMatch
  }).sort((a, b) => (categoryOrder[a.category] ?? 99) - (categoryOrder[b.category] ?? 99) || Number(a.sortOrder || 0) - Number(b.sortOrder || 0))
}

async function loadProducts () {
  const sequence = ++loadSequence.value
  const filterSnapshot = { ...filters.value }
  productLoading.value = true
  page.value = 1
  try {
    const response = await http.get('/admin/products', { params: filterSnapshot })
    if (sequence !== loadSequence.value) return
    if (!Array.isArray(response.data?.data)) throw new Error('invalid response')
    productRows.value = response.data.data
  } catch (_) {
    if (sequence === loadSequence.value) fallbackProducts(filterSnapshot)
  } finally {
    if (sequence === loadSequence.value) productLoading.value = false
  }
}

function resetFilters () {
  filters.value = { keyword: '', productNo: '', category: '', brand: '', status: '' }
  loadProducts()
}

function onPageChange (value) {
  page.value = value
}

function openEditor (row) {
  editor.value = row ? { ...row, galleryUrls: Array.isArray(row.galleryUrls) ? [...row.galleryUrls] : (row.coverUrl ? [row.coverUrl] : []), sellingPoints: row.sellingPoints || '', tags: row.tags || '' } : {
    id: null,
    productNo: '',
    name: '',
    category: categoryOptions.value[0] || '',
    brand: brandOptions.value[0] || '',
    price: 0,
    originalPrice: 0,
    stock: 0,
    recommend: false,
    status: true,
    sortOrder: productRows.value.length + 1,
    coverUrl: '',
    galleryUrls: [],
    sellingPoints: '',
    tags: '',
    specs: '',
    description: ''
  }
  productEditorOpen.value = true
}

function productPayload () {
  return {
    ...editor.value,
    galleryUrls: Array.isArray(editor.value.galleryUrls) ? editor.value.galleryUrls.filter(Boolean).slice(0, 8) : [],
    price: Number(editor.value.price || 0),
    originalPrice: Number(editor.value.originalPrice || 0),
    stock: Number(editor.value.stock || 0),
    sortOrder: Number(editor.value.sortOrder || 0),
    recommend: Boolean(editor.value.recommend),
    status: Boolean(editor.value.status)
  }
}

async function saveProduct () {
  if (!editor.value.name.trim()) return ElMessage.warning('请输入商品名称')
  if (!editor.value.brand) return ElMessage.warning('请选择商品品牌')
  if (!editor.value.category) return ElMessage.warning('请选择商品分类')
  if (Number(editor.value.price || 0) <= 0) return ElMessage.warning('售价必须大于 0')
  productSaving.value = true
  const payload = productPayload()
  try {
    await ensureCategoryReference(payload.category)
    await ensureBrandReference(payload.brand)
    const response = editor.value.id ? await http.put(`/admin/products/${editor.value.id}`, payload) : await http.post('/admin/products', payload)
    const saved = response.data?.data
    if (!saved) throw new Error('invalid response')
    const index = productRows.value.findIndex(row => row.id === saved.id)
    if (index >= 0) productRows.value[index] = saved
    else productRows.value.push(saved)
    productEditorOpen.value = false
    ElMessage.success('商品已保存到数据库')
    await loadProducts()
  } catch (error) {
    const status = error.response?.status
    const backendUnavailable = !error.response || [404, 500, 502, 503, 504].includes(status) || error.code === 'ERR_NETWORK'
    if (!backendUnavailable) {
      ElMessage.error(error.response?.data?.message || '保存失败')
    } else {
      const local = { ...payload, id: payload.id || Date.now(), productNo: payload.productNo || `SP${Date.now()}`, updatedAt: new Date().toLocaleString('zh-CN', { hour12: false }).replaceAll('/', '-') }
      const index = productRows.value.findIndex(row => row.id === local.id)
      if (index >= 0) productRows.value[index] = local
      else productRows.value.push(local)
      saveDemoProducts()
      productEditorOpen.value = false
      ElMessage.warning('后端未连接，已保存到本地演示数据；启动 MySQL 后再次保存即可入库')
    }
  } finally {
    productSaving.value = false
  }
}

async function removeProduct (row) {
  try {
    await ElMessageBox.confirm(`确定下架商品“${row.name}”吗？`, '下架商品', { type: 'warning', confirmButtonText: '确定下架', cancelButtonText: '取消' })
    await http.delete(`/admin/products/${row.id}`)
    ElMessage.success('商品已下架')
    await loadProducts()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    const status = error?.response?.status
    const backendUnavailable = !error?.response || [404, 500, 502, 503, 504].includes(status) || error?.code === 'ERR_NETWORK'
    if (backendUnavailable) {
      const target = productRows.value.find(item => item.id === row.id)
      if (target) target.status = false
      saveDemoProducts()
      ElMessage.warning('后端未连接，已在本地演示数据中下架')
    } else ElMessage.error(error.response?.data?.message || '下架失败')
  }
}

async function removeSelected () {
  if (!selectedRows.value.length) return ElMessage.warning('请先选择商品')
  try {
    await ElMessageBox.confirm(`确定下架选中的 ${selectedRows.value.length} 件商品吗？`, '批量下架', { type: 'warning', confirmButtonText: '确定下架', cancelButtonText: '取消' })
    await Promise.all(selectedRows.value.map(row => http.delete(`/admin/products/${row.id}`)))
    ElMessage.success('选中商品已下架')
    selectedRows.value = []
    await loadProducts()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    const status = error?.response?.status
    const backendUnavailable = !error?.response || [404, 500, 502, 503, 504].includes(status) || error?.code === 'ERR_NETWORK'
    if (backendUnavailable) {
      const ids = new Set(selectedRows.value.map(row => row.id))
      productRows.value.forEach(row => { if (ids.has(row.id)) row.status = false })
      selectedRows.value = []
      saveDemoProducts()
      ElMessage.warning('后端未连接，已在本地演示数据中批量下架')
    } else ElMessage.error(error.response?.data?.message || '批量下架失败')
  }
}

function formatMoney (value) {
  return Number(value || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function refreshOptionsFromStorage () {
  categoryOptions.value = mergeOptionNames(categoryOptions.value, readStoredList('aidaogou_admin_categories').map(item => item.name))
  brandOptions.value = mergeOptionNames(brandOptions.value, readStoredList('aidaogou_admin_brands').map(item => item.name))
}

onMounted(() => {
  loadCatalogOptions()
  loadProducts()
  window.addEventListener('aidaogou:catalog-options-updated', refreshOptionsFromStorage)
})
onBeforeUnmount(() => window.removeEventListener('aidaogou:catalog-options-updated', refreshOptionsFromStorage))
</script>

<template>
  <div class="ref-title product-title">
    <div>
      <h1>商品管理</h1>
      <p>维护商城商品基础信息、封面图片、相册图片、价格、分类和品牌。</p>
    </div>
    <el-button type="primary" @click="openEditor()">新增商品</el-button>
  </div>

  <div class="ref-filter product-filter">
    <el-input v-model="filters.keyword" clearable placeholder="请输入商品名称" @keyup.enter="loadProducts" />
    <el-input v-model="filters.productNo" clearable placeholder="请输入商品编号" @keyup.enter="loadProducts" />
    <el-select v-model="filters.category" clearable placeholder="商品分类" @change="loadProducts"><el-option label="全部分类" value="" /><el-option v-for="item in categoryOptions" :key="item" :label="item" :value="item" /></el-select>
    <el-select v-model="filters.brand" clearable placeholder="商品品牌" @change="loadProducts"><el-option label="全部品牌" value="" /><el-option v-for="item in brandOptions" :key="item" :label="item" :value="item" /></el-select>
    <el-select v-model="filters.status" clearable placeholder="商品状态" @change="loadProducts"><el-option label="全部状态" value="" /><el-option label="上架" value="1" /><el-option label="下架" value="0" /></el-select>
    <el-button type="primary" plain @click="loadProducts">查询</el-button>
    <el-button @click="resetFilters">重置</el-button>
    <el-button type="danger" plain @click="removeSelected">批量下架</el-button>
  </div>

  <div class="panel ref-table product-admin-table">
    <el-table :data="pagedRows" v-loading="productLoading" row-key="id" class="product-table" @selection-change="selectedRows = $event">
      <el-table-column type="selection" width="32" />
      <el-table-column label="封面" width="58" align="center"><template #default="scope"><img v-if="scope.row.coverUrl" class="product-cover" :src="scope.row.coverUrl" :alt="scope.row.name" loading="lazy" /><span v-else class="product-cover product-cover-fallback">商品</span></template></el-table-column>
      <el-table-column label="商品编号" min-width="100" prop="productNo" />
      <el-table-column label="商品名称" min-width="140" show-overflow-tooltip prop="name" />
      <el-table-column label="分类" min-width="72" show-overflow-tooltip prop="category" />
      <el-table-column label="品牌" min-width="60" show-overflow-tooltip prop="brand" />
      <el-table-column label="售价" min-width="74" align="right"><template #default="scope"><b class="price-green">¥{{ formatMoney(scope.row.price) }}</b></template></el-table-column>
      <el-table-column label="原价" min-width="74" align="right"><template #default="scope"><span class="original-price">¥{{ formatMoney(scope.row.originalPrice) }}</span></template></el-table-column>
      <el-table-column label="库存" min-width="56" align="center"><template #default="scope"><el-tag type="success">{{ scope.row.stock }}</el-tag></template></el-table-column>
      <el-table-column label="推荐" min-width="64" align="center"><template #default="scope"><el-tag :type="scope.row.recommend ? 'warning' : 'info'">{{ scope.row.recommend ? '推荐' : '普通' }}</el-tag></template></el-table-column>
      <el-table-column label="状态" min-width="64" align="center"><template #default="scope"><el-tag :type="scope.row.status === false ? 'info' : 'success'">{{ scope.row.status === false ? '下架' : '上架' }}</el-tag></template></el-table-column>
      <el-table-column label="排序" min-width="56" align="center" prop="sortOrder" />
      <el-table-column label="操作" width="104" fixed="right" align="center"><template #default="scope"><el-button circle type="primary" @click="openEditor(scope.row)">✎</el-button><el-button circle type="danger" @click="removeProduct(scope.row)">×</el-button></template></el-table-column>
    </el-table>
    <el-empty v-if="!productLoading && !productRows.length" description="暂无商品" />
    <div class="product-pagination"><span>共 {{ total }} 件商品</span><el-pagination v-model:current-page="page" :page-size="pageSize" layout="prev, pager, next" :total="total" @current-change="onPageChange" /></div>
  </div>

  <el-dialog v-model="productEditorOpen" class="product-editor-dialog" :title="editor.id ? '商品信息' : '新增商品'" width="780px" destroy-on-close>
    <el-form :model="editor" label-position="top" class="product-editor-form">
      <div class="product-editor-grid">
        <el-form-item label="商品名称" required><el-input v-model="editor.name" placeholder="例如：Apple MacBook Air 13 英寸 M3 轻薄本" /></el-form-item>
        <el-form-item label="商品编号"><el-input v-model="editor.productNo" placeholder="留空自动生成" /></el-form-item>
        <el-form-item label="商品分类" required><el-select v-model="editor.category" filterable allow-create default-first-option :reserve-keyword="false" placeholder="选择或输入新分类"><el-option v-for="item in categoryOptions" :key="item" :label="item" :value="item" /></el-select></el-form-item>
        <el-form-item label="商品品牌" required><el-select v-model="editor.brand" filterable allow-create default-first-option :reserve-keyword="false" placeholder="选择或输入新品牌"><el-option v-for="item in brandOptions" :key="item" :label="item" :value="item" /></el-select></el-form-item>
      </div>

      <div class="product-number-grid">
        <el-form-item label="售价" required><el-input-number v-model="editor.price" :min="0" :precision="2" :step="100" /></el-form-item>
        <el-form-item label="原价"><el-input-number v-model="editor.originalPrice" :min="0" :precision="2" :step="100" /></el-form-item>
        <el-form-item label="库存"><el-input-number v-model="editor.stock" :min="0" :max="999999" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="editor.sortOrder" :min="0" :max="99999" /></el-form-item>
      </div>

      <div class="product-switch-grid">
        <el-form-item label="商品状态"><el-radio-group v-model="editor.status"><el-radio-button :value="true">上架</el-radio-button><el-radio-button :value="false">下架</el-radio-button></el-radio-group></el-form-item>
        <el-form-item label="首页推荐"><el-radio-group v-model="editor.recommend"><el-radio-button :value="true">推荐</el-radio-button><el-radio-button :value="false">普通</el-radio-button></el-radio-group></el-form-item>
      </div>

      <div class="product-media-grid">
        <section class="product-media-card">
          <div class="product-media-label">商品封面</div>
          <div class="product-cover-editor">
            <div class="product-cover-preview"><img v-if="editor.coverUrl" :src="editor.coverUrl" alt="商品封面" /><span v-else>暂无封面</span></div>
            <el-button type="primary" size="small" @click="chooseCover">重新上传</el-button>
          </div>
          <el-input v-model="editor.coverUrl" class="product-image-url" size="small" placeholder="输入图片地址（可选）" />
        </section>
        <section class="product-media-card product-gallery-card">
          <div class="product-media-label">商品相册 <small>最多 8 张</small></div>
          <div class="product-gallery-editor">
            <div v-for="(url, index) in editor.galleryUrls" :key="`${url}-${index}`" class="product-gallery-thumb"><img :src="url" alt="商品相册" /><button type="button" @click="removeGalleryImage(index)">×</button></div>
            <el-button class="product-gallery-add" type="primary" plain @click="chooseGallery">上传相册图片</el-button>
          </div>
          <p class="product-media-hint">支持 JPG、PNG、WEBP；本地演示会即时预览。</p>
        </section>
      </div>

      <el-form-item label="商品卖点"><el-input v-model="editor.sellingPoints" type="textarea" :rows="2" maxlength="500" show-word-limit placeholder="例如：M3 芯片、轻薄长续航，适合学习办公和移动创作" /></el-form-item>
      <el-form-item label="商品标签"><el-input v-model="editor.tags" maxlength="500" placeholder="例如：轻薄本,办公,学生党,高性能" /></el-form-item>
      <el-form-item label="规格参数"><el-input v-model="editor.specs" type="textarea" :rows="3" placeholder="例如：M3 芯片 · 16GB · 512GB SSD" /></el-form-item>
      <el-form-item label="商品描述"><el-input v-model="editor.description" type="textarea" :rows="4" placeholder="补充商品详情、适用场景和售后说明" /></el-form-item>
      <input ref="coverFileInput" class="product-file-input" type="file" accept="image/*" @change="onCoverFileChange" />
      <input ref="galleryFileInput" class="product-file-input" type="file" accept="image/*" multiple @change="onGalleryFileChange" />
    </el-form>
    <template #footer><el-button @click="productEditorOpen = false">取消</el-button><el-button type="primary" :loading="productSaving" @click="saveProduct">保存商品</el-button></template>
  </el-dialog>
</template>

<style scoped>
.product-editor-dialog :deep(.el-dialog){max-width:calc(100vw - 32px);border-radius:10px}.product-editor-dialog :deep(.el-dialog__body){max-height:72vh;overflow:auto;padding:18px 24px 8px}.product-editor-form .el-form-item{margin-bottom:16px}.product-editor-grid{display:grid;grid-template-columns:minmax(0,1fr) minmax(0,1fr);gap:0 22px}.product-number-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:0 14px}.product-switch-grid{display:grid;grid-template-columns:1fr 1fr;gap:0 22px}.product-number-grid .el-input-number{width:100%}.product-editor-grid .el-select{width:100%}.product-switch-grid .el-radio-group{display:flex}.product-switch-grid .el-radio-button{flex:0 0 auto}.product-media-grid{display:grid;grid-template-columns:1fr 1.55fr;gap:18px;margin:2px 0 4px}.product-media-card{min-width:0}.product-media-label{margin-bottom:8px;color:#34475d;font-size:13px;font-weight:600}.product-media-label small{margin-left:6px;color:#a3afbd;font-weight:400}.product-cover-editor{display:flex;align-items:center;gap:12px;min-height:82px}.product-cover-preview{width:82px;height:82px;border:1px solid #e3eaf2;border-radius:8px;background:#f6f9fc;display:flex;align-items:center;justify-content:center;overflow:hidden;color:#a8b5c2;font-size:12px}.product-cover-preview img{width:100%;height:100%;object-fit:cover}.product-image-url{margin-top:8px}.product-gallery-editor{display:flex;align-items:center;gap:10px;min-height:82px;flex-wrap:wrap}.product-gallery-thumb{position:relative;width:82px;height:82px;border:1px solid #e3eaf2;border-radius:8px;overflow:hidden;background:#f6f9fc}.product-gallery-thumb img{width:100%;height:100%;object-fit:cover}.product-gallery-thumb button{position:absolute;right:3px;top:3px;width:19px;height:19px;padding:0;border:0;border-radius:50%;background:rgba(20,36,55,.68);color:#fff;line-height:19px;cursor:pointer}.product-gallery-add{height:34px}.product-media-hint{margin:7px 0 0;color:#a3afbd;font-size:12px}.product-file-input{display:none}
.product-admin-table .el-table td:nth-child(3) .cell,.product-admin-table .el-table td:nth-child(6) .cell,.product-admin-table .el-table td:nth-child(7) .cell,.product-admin-table .el-table td:nth-child(8) .cell{white-space:nowrap}.product-admin-table .price-green{font-size:12px;white-space:nowrap}.product-admin-table .original-price{font-size:11px;white-space:nowrap}
.product-title{min-height:88px}.product-filter{grid-template-columns:minmax(150px,1.35fr) minmax(130px,1fr) repeat(3,minmax(110px,1fr)) auto auto auto}.product-admin-table{overflow:hidden}.product-admin-table .el-table{--el-table-header-bg-color:#f8fafc;--el-table-row-hover-bg-color:#f5fbff}.product-admin-table .el-table th.el-table__cell{font-weight:600;color:#68788a}.product-cover{display:block;width:52px;height:52px;border-radius:8px;object-fit:cover;background:#eef6ff}.product-cover-fallback{display:flex;align-items:center;justify-content:center;color:#3e92e5;font-weight:700;font-size:12px}.original-price{color:#929eaa;text-decoration:line-through}.product-admin-table .el-button.is-circle{width:30px;height:30px;padding:0;margin-right:4px}.product-pagination{display:flex;align-items:center;justify-content:space-between;padding:14px 4px 2px;color:#8a98a8;font-size:13px}.product-form-grid{display:grid;grid-template-columns:1fr 1fr;column-gap:18px}.product-form-grid .el-input-number,.product-form-grid .el-select{width:100%}@media(max-width:1400px){.product-admin-table .el-table__header-wrapper table,.product-admin-table .el-table__body-wrapper table{width:100%!important;min-width:0!important;table-layout:fixed!important}.product-admin-table .el-table col:nth-child(1){width:36px!important}.product-admin-table .el-table col:nth-child(2){width:58px!important}.product-admin-table .el-table col:nth-child(3){width:100px!important}.product-admin-table .el-table col:nth-child(4){width:140px!important}.product-admin-table .el-table col:nth-child(5){width:75px!important}.product-admin-table .el-table col:nth-child(6){width:55px!important}.product-admin-table .el-table col:nth-child(7),.product-admin-table .el-table col:nth-child(8){width:68px!important}.product-admin-table .el-table col:nth-child(9){width:52px!important}.product-admin-table .el-table col:nth-child(10),.product-admin-table .el-table col:nth-child(11){width:58px!important}.product-admin-table .el-table col:nth-child(12){width:40px!important}.product-admin-table .el-table col:nth-child(13){width:84px!important}.product-admin-table .el-table .cell{padding-left:4px;padding-right:4px;font-size:12px}.product-cover{width:42px;height:42px}.product-admin-table .el-button.is-circle{width:25px;height:25px;margin-right:2px;font-size:12px}}@media(max-width:1200px){.product-filter{grid-template-columns:1fr 1fr 1fr}.product-admin-table{overflow-x:auto}.product-pagination{min-width:980px}}@media(max-width:900px){.product-filter{grid-template-columns:1fr 1fr}.product-form-grid{grid-template-columns:1fr}.product-pagination{min-width:0;display:block}.product-pagination .el-pagination{margin-top:8px}}@media(max-width:700px){.product-editor-grid,.product-switch-grid,.product-media-grid{grid-template-columns:1fr}.product-number-grid{grid-template-columns:1fr 1fr}.product-editor-dialog :deep(.el-dialog__body){padding:16px}.product-cover-editor{justify-content:flex-start}}
/* 商品表格使用弹性列占满内容区；小屏再通过横向滚动保留字段完整性。 */
.product-admin-table{overflow-x:auto}
.product-admin-table :deep(.product-table){width:100%;min-width:0;table-layout:auto}
.product-admin-table :deep(.product-table .el-table__header-wrapper table),.product-admin-table :deep(.product-table .el-table__body-wrapper table){width:100%!important}
.product-admin-table :deep(.product-table th .cell){white-space:nowrap}
.product-admin-table :deep(.product-table td:nth-child(3) .cell),.product-admin-table :deep(.product-table td:nth-child(5) .cell),.product-admin-table :deep(.product-table td:nth-child(6) .cell){white-space:nowrap}
.product-admin-table :deep(.product-table .cell){padding-left:10px;padding-right:10px}
@media(max-width:1400px){.product-admin-table :deep(.product-table){min-width:954px!important;table-layout:auto!important}.product-admin-table :deep(.product-table col:nth-child(1)){width:32px!important}.product-admin-table :deep(.product-table col:nth-child(2)){width:58px!important}.product-admin-table :deep(.product-table col:nth-child(3)){width:100px!important}.product-admin-table :deep(.product-table col:nth-child(4)){width:140px!important}.product-admin-table :deep(.product-table col:nth-child(5)){width:72px!important}.product-admin-table :deep(.product-table col:nth-child(6)){width:60px!important}.product-admin-table :deep(.product-table col:nth-child(7)),.product-admin-table :deep(.product-table col:nth-child(8)){width:74px!important}.product-admin-table :deep(.product-table col:nth-child(9)){width:56px!important}.product-admin-table :deep(.product-table col:nth-child(10)),.product-admin-table :deep(.product-table col:nth-child(11)){width:64px!important}.product-admin-table :deep(.product-table col:nth-child(12)){width:56px!important}.product-admin-table :deep(.product-table col:nth-child(13)){width:104px!important}}
</style>
