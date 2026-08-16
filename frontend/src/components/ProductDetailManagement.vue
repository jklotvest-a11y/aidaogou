<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { catalog } from '../catalog'
import { catalogImageMap } from '../catalog-image-map'
import { http } from '../api'

const productLoading = ref(false)
const detailLoading = ref(false)
const detailSaving = ref(false)
const parameterSaving = ref(false)
const productKeyword = ref('')
const productRows = ref([])
const selectedId = ref(null)
const editor = ref(null)
const params = ref([])
const selectedParams = ref([])
const parameterDialogOpen = ref(false)
const parameterEditor = ref({ id: null, groupName: '基础信息', name: '', value: '', core: true, sortOrder: 1 })

function demoProduct (item, index) {
  const coverUrl = catalogImageMap[item.id] || item.cover
  return {
    id: item.id,
    productNo: `SP20260626${String(item.id).padStart(4, '0')}`,
    name: item.name,
    category: item.category,
    brand: item.brand,
    price: Number(item.price),
    stock: Number(item.stock || 0),
    status: true,
    coverUrl,
    specs: item.specs,
    description: item.desc || `${item.name}，${item.specs}，适合日常学习、办公和数字生活使用。`,
    sellingPoints: item.specs,
    packageInfo: '主机、说明书、电源适配器、保修卡，具体以实际发货清单为准。',
    afterSale: '支持 7 天无理由退换；质量问题按品牌官方政策享受保修服务。',
    aiSummary: `${item.specs}，适合${item.category}场景，库存充足。`,
    updatedAt: `2026-06-26 12:${String(5 + (index % 50)).padStart(2, '0')}:00`
  }
}

const demoProducts = catalog.map(demoProduct)

const filteredProducts = computed(() => {
  const keyword = productKeyword.value.trim().toLowerCase()
  if (!keyword) return productRows.value
  return productRows.value.filter(row => [row.name, row.productNo, row.brand, row.category].some(value => String(value || '').toLowerCase().includes(keyword)))
})

function readStoredProducts () {
  try {
    const stored = JSON.parse(localStorage.getItem('aidaogou_admin_products') || 'null')
    return Array.isArray(stored) && stored.length ? stored : [...demoProducts]
  } catch (_) {
    return [...demoProducts]
  }
}

function saveStoredProducts () {
  localStorage.setItem('aidaogou_admin_products', JSON.stringify(productRows.value))
}

function isBackendUnavailable (error) {
  const status = error?.response?.status
  return !error?.response || [404, 500, 502, 503, 504].includes(status) || error?.code === 'ERR_NETWORK'
}

function defaultParams (row) {
  const specs = String(row.specs || '').trim()
  const category = String(row.category || '')
  const firstSpec = specs.split(/[·；;]/)[0] || '核心规格见商品详情'
  const size = /笔记本|平板/.test(category) ? '13 英寸' : /手机/.test(category) ? '6.7 英寸' : '标准规格'
  const processor = /手机/.test(category) ? firstSpec : specs || '以商品详情页为准'
  return [
    { id: `demo-${row.id}-1`, groupName: '基础信息', name: /笔记本|平板/.test(category) ? '屏幕尺寸' : '商品类型', value: size, core: true, sortOrder: 1 },
    { id: `demo-${row.id}-2`, groupName: '性能参数', name: /手机|笔记本|平板/.test(category) ? '核心规格' : '产品参数', value: processor, core: true, sortOrder: 2 },
    { id: `demo-${row.id}-3`, groupName: '使用场景', name: '适用人群', value: /健身/.test(category) ? '运动爱好者、家庭训练人群' : '学生、办公人群、轻度创作者', core: true, sortOrder: 3 },
    { id: `demo-${row.id}-4`, groupName: '服务保障', name: '质保政策', value: '按品牌官方政策执行', core: false, sortOrder: 4 }
  ]
}

function fallbackDetail (row) {
  const item = row || demoProducts[0]
  return {
    id: item.id,
    productNo: item.productNo || `SP20260626${String(item.id).padStart(4, '0')}`,
    name: item.name,
    category: item.category,
    brand: item.brand,
    status: item.status !== false,
    coverUrl: item.coverUrl || item.cover || '',
    description: item.description || `${item.name}，${item.specs || ''}，适合日常学习、办公和数字生活使用。`,
    packageInfo: item.packageInfo || '主机、说明书、电源适配器、保修卡，具体以实际发货清单为准。',
    afterSale: item.afterSale || '支持 7 天无理由退换；质量问题按品牌官方政策享受保修服务。',
    aiSummary: item.aiSummary || item.sellingPoints || `${item.specs || ''}，适合${item.category || '日常'}场景，库存充足。`
  }
}

async function loadProducts () {
  productLoading.value = true
  try {
    const response = await http.get('/admin/products')
    productRows.value = Array.isArray(response.data?.data) ? response.data.data : readStoredProducts()
  } catch (_) {
    productRows.value = readStoredProducts()
  } finally {
    productLoading.value = false
  }
  if (!selectedId.value && productRows.value.length) await selectProduct(productRows.value[0])
}

async function selectProduct (row) {
  if (!row) return
  selectedId.value = row.id
  detailLoading.value = true
  editor.value = fallbackDetail(row)
  params.value = defaultParams(row)
  selectedParams.value = []
  try {
    const response = await http.get(`/admin/product-details/${row.id}`)
    if (response.data?.data) {
      const detail = response.data.data
      editor.value = { ...fallbackDetail(row), ...detail }
      params.value = Array.isArray(detail.params) && detail.params.length ? detail.params : defaultParams(row)
    }
  } catch (_) {
    // 本地演示数据继续可编辑。
  } finally {
    detailLoading.value = false
  }
}

function updateLocalProduct () {
  const index = productRows.value.findIndex(row => Number(row.id) === Number(selectedId.value))
  if (index < 0 || !editor.value) return
  productRows.value[index] = { ...productRows.value[index], ...editor.value, params: [...params.value] }
  saveStoredProducts()
}

async function saveDetail () {
  if (!editor.value) return
  detailSaving.value = true
  const payload = { ...editor.value, params: params.value.map(({ id, ...param }) => ({ ...param, id: typeof id === 'number' ? id : undefined })) }
  try {
    const response = await http.put(`/admin/product-details/${editor.value.id}`, payload)
    if (response.data?.data) {
      editor.value = { ...editor.value, ...response.data.data }
      if (Array.isArray(response.data.data.params)) params.value = response.data.data.params
    }
    ElMessage.success('商品详情已保存到数据库')
  } catch (error) {
    if (!isBackendUnavailable(error)) {
      ElMessage.error(error.response?.data?.message || '详情保存失败')
    } else {
      updateLocalProduct()
      ElMessage.warning('后端未连接，已保存到本地演示数据；启动 MySQL 后再次保存即可入库')
    }
  } finally {
    detailSaving.value = false
  }
}

function openParameterEditor (row) {
  parameterEditor.value = row ? { ...row } : { id: null, groupName: '基础信息', name: '', value: '', core: true, sortOrder: params.value.length + 1 }
  parameterDialogOpen.value = true
}

async function saveParameter () {
  if (!parameterEditor.value.groupName.trim()) return ElMessage.warning('请输入参数分组')
  if (!parameterEditor.value.name.trim()) return ElMessage.warning('请输入参数名称')
  if (!parameterEditor.value.value.trim()) return ElMessage.warning('请输入参数值')
  parameterSaving.value = true
  const payload = { ...parameterEditor.value, sortOrder: Number(parameterEditor.value.sortOrder || 0), core: Boolean(parameterEditor.value.core) }
  try {
    const url = payload.id ? `/admin/product-details/${selectedId.value}/params/${payload.id}` : `/admin/product-details/${selectedId.value}/params`
    const response = payload.id ? await http.put(url, payload) : await http.post(url, payload)
    const saved = response.data?.data
    if (!saved) throw new Error('invalid response')
    const index = params.value.findIndex(item => String(item.id) === String(saved.id))
    if (index >= 0) params.value[index] = saved
    else params.value.push(saved)
    parameterDialogOpen.value = false
    ElMessage.success('商品参数已保存到数据库')
  } catch (error) {
    if (!isBackendUnavailable(error)) {
      ElMessage.error(error.response?.data?.message || '参数保存失败')
    } else {
      const local = { ...payload, id: payload.id || `local-${Date.now()}` }
      const index = params.value.findIndex(item => String(item.id) === String(local.id))
      if (index >= 0) params.value[index] = local
      else params.value.push(local)
      updateLocalProduct()
      parameterDialogOpen.value = false
      ElMessage.warning('后端未连接，参数已保存在本地演示数据')
    }
  } finally {
    parameterSaving.value = false
  }
}

async function removeParameter (row) {
  try {
    await ElMessageBox.confirm(`确定删除参数“${row.name}”吗？`, '删除参数', { type: 'warning', confirmButtonText: '确定删除', cancelButtonText: '取消' })
    await http.delete(`/admin/product-details/${selectedId.value}/params/${row.id}`)
    params.value = params.value.filter(item => String(item.id) !== String(row.id))
    ElMessage.success('参数已删除')
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    if (isBackendUnavailable(error)) {
      params.value = params.value.filter(item => String(item.id) !== String(row.id))
      updateLocalProduct()
      ElMessage.warning('后端未连接，已从本地演示数据删除参数')
    } else ElMessage.error(error.response?.data?.message || '参数删除失败')
  }
}

async function removeSelectedParameters () {
  if (!selectedParams.value.length) return ElMessage.warning('请先选择参数')
  try {
    await ElMessageBox.confirm(`确定删除选中的 ${selectedParams.value.length} 条参数吗？`, '批量删除参数', { type: 'warning', confirmButtonText: '确定删除', cancelButtonText: '取消' })
    for (const row of selectedParams.value) await http.delete(`/admin/product-details/${selectedId.value}/params/${row.id}`)
    const ids = new Set(selectedParams.value.map(row => String(row.id)))
    params.value = params.value.filter(row => !ids.has(String(row.id)))
    selectedParams.value = []
    ElMessage.success('选中参数已删除')
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    if (isBackendUnavailable(error)) {
      const ids = new Set(selectedParams.value.map(row => String(row.id)))
      params.value = params.value.filter(row => !ids.has(String(row.id)))
      selectedParams.value = []
      updateLocalProduct()
      ElMessage.warning('后端未连接，已从本地演示数据删除参数')
    } else ElMessage.error(error.response?.data?.message || '批量删除失败')
  }
}

function formatMoney (value) {
  return Number(value || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

onMounted(loadProducts)
</script>

<template>
  <div class="product-detail-management">
    <div class="ref-title product-detail-title">
      <div>
        <h1>商品详情与参数</h1>
        <p>维护商品详情、包装信息、AI 摘要和结构化参数，为前台详情页和 RAG 商品知识库提供资料。</p>
      </div>
      <el-button type="primary" :loading="detailSaving" :disabled="!editor" @click="saveDetail">保存详情</el-button>
    </div>

    <div class="product-detail-layout">
      <aside class="panel product-picker">
        <div class="product-picker-heading"><b>选择商品</b><span>{{ filteredProducts.length }} 件</span></div>
        <el-input v-model="productKeyword" clearable placeholder="搜索商品名称" />
        <div class="product-picker-list" v-loading="productLoading">
          <button v-for="row in filteredProducts" :key="row.id" type="button" :class="['product-picker-item', { active: Number(row.id) === Number(selectedId) }]" @click="selectProduct(row)">
            <img :src="row.coverUrl || row.cover || '/assets/ai-shopping-hero.png'" :alt="row.name" />
            <span class="product-picker-copy"><strong>{{ row.name }}</strong><small>{{ row.category }} · {{ row.brand }}</small><em>¥{{ formatMoney(row.price) }}</em></span>
          </button>
          <el-empty v-if="!productLoading && !filteredProducts.length" description="未找到商品" :image-size="64" />
        </div>
      </aside>

      <main v-if="editor" class="product-detail-main" v-loading="detailLoading">
        <section class="panel detail-editor-card">
          <header class="detail-editor-heading">
            <div><h2>{{ editor.name }}</h2><p>{{ editor.productNo }} · {{ editor.category }} · {{ editor.brand }}</p></div>
            <el-tag type="success">{{ editor.status === false ? '下架' : '上架' }}</el-tag>
          </header>
          <el-form :model="editor" label-position="left" label-width="74px" class="detail-editor-form">
            <el-form-item label="商品详情"><el-input v-model="editor.description" type="textarea" :rows="4" maxlength="2000" show-word-limit placeholder="填写商品完整详情、核心卖点和适用场景" /></el-form-item>
            <el-form-item label="包装清单"><el-input v-model="editor.packageInfo" type="textarea" :rows="2" maxlength="1000" placeholder="例如：主机、说明书、电源适配器、保修卡" /></el-form-item>
            <el-form-item label="售后说明"><el-input v-model="editor.afterSale" type="textarea" :rows="2" maxlength="1000" placeholder="填写退换货、质保和售后服务说明" /></el-form-item>
            <el-form-item label="AI摘要"><el-input v-model="editor.aiSummary" type="textarea" :rows="2" maxlength="500" show-word-limit placeholder="给 AI 导购使用的简短商品摘要" /></el-form-item>
          </el-form>
        </section>

        <section class="panel parameter-card">
          <header class="parameter-heading"><div><h2>商品参数</h2><p>把商品规格拆成结构化参数，后续可用于筛选、对比和 Function Calling 查询。</p></div><el-button type="primary" @click="openParameterEditor()">新增参数</el-button></header>
          <el-table :data="params" row-key="id" @selection-change="selectedParams = $event">
            <el-table-column type="selection" width="44" />
            <el-table-column label="参数分组" min-width="118" prop="groupName" />
            <el-table-column label="参数名称" min-width="132" prop="name" />
            <el-table-column label="参数值" min-width="230" show-overflow-tooltip prop="value" />
            <el-table-column label="核心参数" width="100"><template #default="scope"><el-tag :type="scope.row.core ? 'warning' : 'info'">{{ scope.row.core ? '核心' : '普通' }}</el-tag></template></el-table-column>
            <el-table-column label="排序" width="70" prop="sortOrder" />
            <el-table-column label="操作" width="112" fixed="right"><template #default="scope"><el-button circle type="primary" @click="openParameterEditor(scope.row)">✎</el-button><el-button circle type="danger" @click="removeParameter(scope.row)">×</el-button></template></el-table-column>
          </el-table>
          <div class="parameter-footer"><el-button type="danger" plain :disabled="!selectedParams.length" @click="removeSelectedParameters">批量删除</el-button><span>共 {{ params.length }} 个参数</span></div>
        </section>
      </main>
      <el-empty v-else class="product-detail-empty" description="请选择商品查看详情" />
    </div>

    <el-dialog v-model="parameterDialogOpen" :title="parameterEditor.id ? '编辑参数' : '新增参数'" width="560px" destroy-on-close>
      <el-form :model="parameterEditor" label-position="top">
        <div class="parameter-form-grid">
          <el-form-item label="参数分组" required><el-input v-model="parameterEditor.groupName" placeholder="例如：基础信息" /></el-form-item>
          <el-form-item label="参数名称" required><el-input v-model="parameterEditor.name" placeholder="例如：屏幕尺寸" /></el-form-item>
        </div>
        <el-form-item label="参数值" required><el-input v-model="parameterEditor.value" type="textarea" :rows="3" placeholder="例如：13 英寸 Liquid Retina 显示屏" /></el-form-item>
        <div class="parameter-form-grid">
          <el-form-item label="是否核心参数"><el-switch v-model="parameterEditor.core" active-text="核心" inactive-text="普通" /></el-form-item>
          <el-form-item label="排序"><el-input-number v-model="parameterEditor.sortOrder" :min="0" :max="999" /></el-form-item>
        </div>
      </el-form>
      <template #footer><el-button @click="parameterDialogOpen = false">取消</el-button><el-button type="primary" :loading="parameterSaving" @click="saveParameter">保存参数</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>
.product-detail-management{min-width:0}.product-detail-title{min-height:88px}.product-detail-layout{display:grid;grid-template-columns:260px minmax(0,1fr);gap:14px;margin-top:16px;align-items:stretch}.product-picker{padding:13px;min-height:0;display:flex;flex-direction:column}.product-picker-heading{display:flex;align-items:center;justify-content:space-between;margin:0 2px 12px;color:#2d4055}.product-picker-heading span{font-size:12px;color:#a1adba}.product-picker-list{flex:1 1 0;min-height:0;height:0;overflow:auto;margin-top:11px;padding-right:2px}.product-picker-item{display:flex;align-items:center;width:100%;padding:7px 6px;border:1px solid #e8edf2;background:#fff;border-radius:6px;text-align:left;cursor:pointer;margin-bottom:7px;transition:border-color .15s,background .15s}.product-picker-item:hover{border-color:#9fc8f2}.product-picker-item.active{border-color:#4a9cf3;background:#eff6ff;box-shadow:0 0 0 1px #4a9cf3 inset}.product-picker-item img{width:42px;height:42px;flex:0 0 42px;object-fit:cover;border-radius:6px;background:#eef4f8}.product-picker-copy{display:flex;flex-direction:column;min-width:0;padding-left:8px;line-height:1.35}.product-picker-copy strong{overflow:hidden;text-overflow:ellipsis;white-space:nowrap;color:#26384e;font-size:12px}.product-picker-copy small{overflow:hidden;text-overflow:ellipsis;white-space:nowrap;color:#7b8b9d;font-size:10px;margin-top:2px}.product-picker-copy em{font-style:normal;color:#168b83;font-size:11px;font-weight:700;margin-top:2px}.product-detail-main{display:flex;flex-direction:column;gap:14px;min-width:0}.detail-editor-card,.parameter-card{padding:15px 17px}.detail-editor-heading,.parameter-heading{display:flex;align-items:flex-start;justify-content:space-between;gap:16px;border-bottom:1px solid #eef2f5;padding:1px 0 12px;margin-bottom:14px}.detail-editor-heading h2,.parameter-heading h2{margin:0;color:#24364c;font-size:16px}.detail-editor-heading p{margin:6px 0 0;color:#8a98a8;font-size:11px}.detail-editor-form{padding:0 3px}.detail-editor-form :deep(.el-form-item){margin-bottom:10px}.detail-editor-form :deep(.el-form-item__label){color:#5e6e80;font-size:12px;padding-right:14px}.detail-editor-form :deep(.el-textarea__inner){line-height:1.55;resize:vertical}.parameter-heading{margin-bottom:0}.parameter-heading p{margin:6px 0 0;color:#8a98a8;font-size:11px}.parameter-card :deep(.el-table){margin-top:8px}.parameter-card :deep(.el-table th.el-table__cell){background:#f8fafc;color:#788798;font-weight:600}.parameter-card :deep(.el-table .cell){font-size:12px}.parameter-card :deep(.el-button.is-circle){width:28px;height:28px;padding:0;margin-right:3px}.parameter-footer{display:flex;align-items:center;justify-content:space-between;padding-top:12px;color:#8a98a8;font-size:12px}.parameter-form-grid{display:grid;grid-template-columns:1fr 1fr;gap:0 18px}.parameter-form-grid .el-input-number{width:100%}.product-detail-empty{min-height:400px;background:#fff;border:1px solid #e9eef3;border-radius:10px}@media(max-width:1050px){.product-detail-layout{grid-template-columns:230px minmax(0,1fr)}.product-picker-list{min-height:0}}@media(max-width:800px){.product-detail-layout{grid-template-columns:1fr}.product-picker{min-height:0;height:auto}.product-picker-list{height:230px;min-height:0;flex:none}.parameter-form-grid{grid-template-columns:1fr}.product-detail-title{align-items:flex-start}.detail-editor-heading,.parameter-heading{align-items:flex-start;flex-direction:column}.parameter-heading .el-button{align-self:flex-end}}
</style>
