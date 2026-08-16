<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { http } from '../api'
import { catalog } from '../catalog'
import { catalogImageMap } from '../catalog-image-map'
const rows = ref([])
const selectedRows = ref([])
const loading = ref(false)
const saving = ref(false)
const editorOpen = ref(false)
const detailOpen = ref(false)
const importOpen = ref(false)
const importMode = ref('selected')
const importProductId = ref(null)
const importing = ref(false)
const productOptions = ref([...catalog])
const detailRow = ref(null)
const filters = ref({ productName: '', title: '', knowledgeType: '', sourceType: '', status: '' })
const editor = ref(emptyEditor())
const page = ref(1)
const pageSize = ref(10)

const importProducts = computed(() => productOptions.value.map((item, index) => ({
  ...item,
  productNo: item.productNo || `SP20260626${String(item.id).padStart(4, '0')}`,
  coverUrl: item.coverUrl || catalogImageMap[item.id] || item.cover,
  sortOrder: item.sortOrder || index + 1
})))

function emptyEditor () {
  return { id: null, productId: 21, productName: 'Vue 3 前端开发实战指南', productNo: 'SP202606260020', coverUrl: '/assets/products/product-021.jpg', knowledgeType: '卖点说明', title: '', sourceType: '用户上传', status: true, sortOrder: 1, fileName: '', sourceUrl: '', content: '' }
}

const visibleRows = computed(() => {
  const value = filters.value
  return rows.value.filter(row => {
    const productMatch = !value.productName || `${row.productName} ${row.productNo}`.toLowerCase().includes(value.productName.trim().toLowerCase())
    const titleMatch = !value.title || `${row.title} ${row.fileName}`.toLowerCase().includes(value.title.trim().toLowerCase())
    const typeMatch = !value.knowledgeType || row.knowledgeType === value.knowledgeType
    const sourceMatch = !value.sourceType || row.sourceType === value.sourceType
    const statusMatch = !value.status || String(Boolean(row.status)) === value.status
    return productMatch && titleMatch && typeMatch && sourceMatch && statusMatch
  })
})

// 一页按商品分页，而不是把同一商品的详情、包装、售后和参数拆到不同页。
// 这样商品知识库仍可查看每条资料，同时避免 140 个商品一次性挤满页面。
const productGroups = computed(() => {
  const groups = new Map()
  visibleRows.value.forEach(row => {
    const key = String(row.productId ?? row.productNo ?? row.productName ?? row.id)
    if (!groups.has(key)) {
      groups.set(key, {
        key,
        productId: row.productId,
        productNo: row.productNo,
        productName: row.productName,
        rows: []
      })
    }
    groups.get(key).rows.push(row)
  })
  return [...groups.values()]
})

const pagedRows = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return productGroups.value.slice(start, start + pageSize.value).flatMap(group => group.rows)
})

watch(filters, () => {
  page.value = 1
}, { deep: true })

watch(() => productGroups.value.length, () => {
  const totalPages = Math.max(1, Math.ceil(productGroups.value.length / pageSize.value))
  if (page.value > totalPages) page.value = totalPages
})

function readLocalRows () {
  try {
    const stored = JSON.parse(localStorage.getItem('aidaogou_knowledge_documents') || 'null')
    return Array.isArray(stored) ? stored : []
  } catch (_) {
    return []
  }
}

function saveLocalRows () {
  localStorage.setItem('aidaogou_knowledge_documents', JSON.stringify(rows.value))
}

function readLocalProducts () {
  try {
    const stored = JSON.parse(localStorage.getItem('aidaogou_admin_products') || 'null')
    return Array.isArray(stored) && stored.length ? stored : null
  } catch (_) {
    return null
  }
}

async function loadImportProducts () {
  try {
    const response = await http.get('/admin/products', { timeout: 1800 })
    if (Array.isArray(response.data?.data) && response.data.data.length) {
      productOptions.value = response.data.data
      return
    }
  } catch (_) {
    // Local product management data keeps the import dialog useful in demo mode.
  }
  productOptions.value = readLocalProducts() || [...catalog]
}

function normalize (row) {
  return {
    ...row,
    coverUrl: row.coverUrl || row.cover_url || catalogImageMap[row.productId] || '',
    productName: row.productName || row.product_name || '未关联商品',
    productNo: row.productNo || row.product_no || '',
    knowledgeType: row.knowledgeType || row.knowledge_type || '卖点说明',
    sourceType: row.sourceType || row.source_type || '用户上传',
    status: row.status === false || row.status === 0 || row.status === '0' ? false : true,
    sortOrder: Number(row.sortOrder || row.sort_order || 0),
    updatedAt: row.updatedAt || row.updated_at || '—'
  }
}

async function loadRows ({ notifyOnError = false } = {}) {
  page.value = 1
  loading.value = true
  try {
    const response = await http.get('/admin/knowledge-documents', { params: filters.value, timeout: 1800 })
    if (!Array.isArray(response.data?.data)) throw new Error('invalid response')
    rows.value = response.data.data.map(normalize)
  } catch (_) {
    // 商品知识库已经切换为真实后端数据。读取失败时不要回填旧演示资料，
    // 否则会让管理员误以为资料已成功入库。
    rows.value = []
    if (notifyOnError) ElMessage.error('无法读取商品知识库，请确认后端服务和登录状态后重试')
  } finally {
    loading.value = false
  }
}

function resetFilters () {
  filters.value = { productName: '', title: '', knowledgeType: '', sourceType: '', status: '' }
  loadRows()
}

function openEditor (row) {
  editor.value = row ? { ...row } : { ...emptyEditor(), sortOrder: rows.value.length + 1 }
  editorOpen.value = true
}

async function handleFileChange (file) {
  const raw = file?.raw
  if (!raw) return
  editor.value.fileName = raw.name
  editor.value.sourceType = '用户上传'
  if (!editor.value.title) editor.value.title = raw.name.replace(/\.[^.]+$/, '')
  try {
    editor.value.content = await raw.text()
    ElMessage.success(`已读取 ${raw.name}，保存后可进行切片`)
  } catch (_) {
    ElMessage.warning('文件内容读取失败，请粘贴资料正文后再保存')
  }
}

async function saveDocument () {
  if (!editor.value.title.trim()) return ElMessage.warning('请输入资料标题')
  if (!editor.value.content.trim()) return ElMessage.warning('请上传文件或填写资料正文')
  saving.value = true
  const payload = { ...editor.value, sortOrder: Number(editor.value.sortOrder || 0), status: Boolean(editor.value.status) }
  try {
    const response = editor.value.id
      ? await http.put(`/admin/knowledge-documents/${editor.value.id}`, payload)
      : await http.post('/admin/knowledge-documents', payload)
    const saved = response.data?.data
    if (!saved) throw new Error('invalid response')
    const index = rows.value.findIndex(row => row.id === saved.id)
    if (index >= 0) rows.value[index] = normalize(saved)
    else rows.value.unshift(normalize(saved))
    editorOpen.value = false
    ElMessage.success('知识资料已保存到数据库')
    await loadRows()
  } catch (error) {
    const unavailable = !error.response || [404, 500, 502, 503, 504].includes(error.response.status) || error.code === 'ERR_NETWORK'
    if (!unavailable) ElMessage.error(error.response?.data?.message || '保存失败')
    else {
      const local = normalize({ ...payload, id: payload.id || Date.now(), updatedAt: new Date().toLocaleString('zh-CN', { hour12: false }).replaceAll('/', '-') })
      const index = rows.value.findIndex(row => row.id === local.id)
      if (index >= 0) rows.value[index] = local
      else rows.value.unshift(local)
      saveLocalRows()
      editorOpen.value = false
      ElMessage.warning('后端未连接，已保存到本地演示数据；启动 MySQL 后再次保存即可入库')
    }
  } finally {
    saving.value = false
  }
}

function viewDetail (row) {
  detailRow.value = row
  detailOpen.value = true
}

async function removeDocument (row) {
  try {
    await ElMessageBox.confirm(`确定删除知识资料“${row.title}”吗？`, '删除资料', { type: 'warning', confirmButtonText: '确定删除', cancelButtonText: '取消' })
    await http.delete(`/admin/knowledge-documents/${row.id}`, { timeout: 1800 })
    rows.value = rows.value.filter(item => item.id !== row.id)
    ElMessage.success('知识资料已删除')
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    const unavailable = !error?.response || [404, 500, 502, 503, 504].includes(error?.response?.status) || error?.code === 'ERR_NETWORK'
    if (!unavailable) return ElMessage.error(error.response?.data?.message || '删除失败')
    rows.value = rows.value.filter(item => item.id !== row.id)
    saveLocalRows()
    ElMessage.warning('后端未连接，已从本地演示列表移除')
  }
}

async function removeSelected () {
  if (!selectedRows.value.length) return ElMessage.info('请先选择要删除的资料')
  await Promise.all(selectedRows.value.map(row => removeDocument(row)))
  selectedRows.value = []
}

function openImportDialog () {
  importMode.value = 'selected'
  // 按参考稿先显示“请选择商品”，避免打开弹窗就默认导入第一件商品。
  importProductId.value = null
  importOpen.value = true
}

function productDocuments (product) {
  const description = product.description || product.desc || `${product.name}，${product.specs || '核心参数以商品详情页为准'}，适合${product.category || '日常'}使用。`
  const specs = product.specs || '核心参数以商品详情页为准。'
  const packageInfo = product.packageInfo || '主机、说明书、电源适配器、保修卡，具体以实际发货清单为准。'
  const afterSale = product.afterSale || '支持 7 天无理由退换；质量问题按品牌官方政策享受保修服务。'
  const aiSummary = product.aiSummary || product.sellingPoints || `${specs}，适合${product.category || '日常'}场景，库存充足。`
  const base = {
    productId: product.id,
    productNo: product.productNo,
    productName: product.name,
    coverUrl: product.coverUrl,
    sourceType: '商品详情',
    status: true,
    sortOrder: Number(product.sortOrder || 1) * 10
  }
  return {
    ...base,
    knowledgeType: '商品综合资料',
    title: `${product.name} 商品知识`,
    fileName: `product-${product.id}-knowledge.md`,
    content: `商品名称：${product.name}\n商品编号：${product.productNo || '—'}\n品牌：${product.brand || '—'}\n商品类别：${product.category || '—'}\n\n【商品介绍】\n${description}\n\n【核心卖点】\n${product.sellingPoints || specs}\n\n【规格参数】\n${specs}\n\n【包装清单】\n${packageInfo}\n\n【售后说明】\n${afterSale}\n\n【导购摘要】\n${aiSummary}\n\n【资料状态】\n当前为商城商品目录整理的基础资料，待补充品牌官方或商家提供的真实文件后复核更新。`
  }
}

function mergeImportedDocuments (documents) {
  documents.map(normalize).forEach((document) => {
    const index = rows.value.findIndex(row => String(row.productId || '') === String(document.productId || '') && row.title === document.title)
    if (index >= 0) rows.value[index] = document
    else rows.value.unshift(document)
  })
  saveLocalRows()
}

async function confirmImport () {
  const selectedProducts = importMode.value === 'all'
    ? importProducts.value
    : importProducts.value.filter(product => String(product.id) === String(importProductId.value))
  if (!selectedProducts.length) return ElMessage.warning('请选择要导入的商品')
  importing.value = true
  const payload = { mode: importMode.value, all: importMode.value === 'all', productIds: selectedProducts.map(product => product.id) }
  try {
    const response = await http.post('/admin/knowledge-documents/import-product-details', payload, { timeout: 15000 })
    const data = response.data?.data
    const documents = Array.isArray(data?.documents) ? data.documents : (data?.id ? [data] : [])
    if (!data || (!Array.isArray(data?.documents) && !data?.id)) throw new Error('invalid response')
    // 接口会跳过已存在的商品资料；documents 为空是合法的幂等结果，
    // 重新从服务端读取列表，避免前一次加载碰到服务重启时页面保持为空。
    await loadRows({ notifyOnError: true })
    importOpen.value = false
    const importedCount = Number(data.importedCount ?? documents.length)
    const skippedCount = Number(data.skippedCount || 0)
    ElMessage.success(importedCount
      ? `已导入 ${importedCount} 条商品综合知识资料${skippedCount ? `，跳过 ${skippedCount} 条已存在资料` : ''}`
      : '所选商品的综合知识资料已存在，无需重复导入')
  } catch (error) {
    const message = error.response?.data?.message || (error.code === 'ECONNABORTED'
      ? '导入请求超时，请确认后端服务正常后重试'
      : error.message || '导入失败')
    ElMessage.error(message)
  } finally {
    importing.value = false
  }
}

onMounted(async () => {
  await loadImportProducts()
  await loadRows()
})
</script>

<template>
  <section class="knowledge-page">
    <div class="ref-title knowledge-title">
      <div>
        <h1>商品知识库</h1>
        <p>每个商品维护一条综合资料，包含卖点、参数、包装与售后信息；当前目录资料待真实文件补充后复核。</p>
      </div>
      <div class="knowledge-title-actions">
        <el-button @click="openImportDialog">从商品详情导入</el-button>
        <el-button type="primary" @click="openEditor()">新增资料</el-button>
      </div>
    </div>

    <div class="ref-filter knowledge-filter">
      <el-input v-model="filters.productName" clearable placeholder="请输入商品名称" @keyup.enter="loadRows" />
      <el-input v-model="filters.title" clearable placeholder="请输入资料标题" @keyup.enter="loadRows" />
      <el-select v-model="filters.knowledgeType" clearable placeholder="知识类型" @change="loadRows">
        <el-option label="全部类型" value="" /><el-option label="商品综合资料" value="商品综合资料" /><el-option label="卖点说明" value="卖点说明" /><el-option label="参数资料" value="参数资料" /><el-option label="FAQ" value="FAQ" /><el-option label="售后规则" value="售后规则" />
      </el-select>
      <el-select v-model="filters.sourceType" clearable placeholder="来源类型" @change="loadRows">
        <el-option label="全部来源" value="" /><el-option label="用户上传" value="用户上传" /><el-option label="商品详情" value="商品详情" /><el-option label="售后规则" value="售后规则" /><el-option label="评价摘要" value="评价摘要" />
      </el-select>
      <el-select v-model="filters.status" clearable placeholder="启用状态" @change="loadRows">
        <el-option label="全部状态" value="" /><el-option label="启用" value="true" /><el-option label="停用" value="false" />
      </el-select>
      <el-button type="primary" plain @click="loadRows">查询</el-button>
      <el-button @click="resetFilters">重置</el-button>
      <el-button type="danger" plain @click="removeSelected">批量删除</el-button>
    </div>

    <div class="panel ref-table knowledge-table">
      <el-table :data="pagedRows" v-loading="loading" row-key="id" @selection-change="selectedRows = $event">
        <el-table-column type="selection" width="54" />
        <el-table-column label="商品" min-width="270">
          <template #default="scope">
            <div class="knowledge-product">
              <img :src="scope.row.coverUrl || '/assets/ai-shopping-hero.png'" :alt="scope.row.productName" />
              <div><b>{{ scope.row.productName }}</b><small>{{ scope.row.productNo }}</small></div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="知识类型" width="120"><template #default="scope"><el-tag type="primary" effect="light">{{ scope.row.knowledgeType }}</el-tag></template></el-table-column>
        <el-table-column label="资料标题" min-width="280" show-overflow-tooltip prop="title" />
        <el-table-column label="来源" width="130" prop="sourceType" />
        <el-table-column label="状态" width="90"><template #default="scope"><el-tag :type="scope.row.status ? 'success' : 'info'">{{ scope.row.status ? '启用' : '停用' }}</el-tag></template></el-table-column>
        <el-table-column label="排序" width="76" prop="sortOrder" />
        <el-table-column label="更新时间" width="180" prop="updatedAt" />
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="scope"><el-button size="small" type="primary" plain @click="openEditor(scope.row)">编辑</el-button><el-button size="small" text type="primary" @click="viewDetail(scope.row)">详情</el-button><el-button size="small" type="danger" plain @click="removeDocument(scope.row)">删除</el-button></template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && !visibleRows.length" description="暂无知识资料" />
      <div v-if="productGroups.length" class="knowledge-pagination">
        <span>共 {{ productGroups.length }} 个商品 · {{ visibleRows.length }} 条资料</span>
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="pageSize"
          :page-sizes="[10, 20, 40]"
          :total="productGroups.length"
          layout="total, sizes, prev, pager, next, jumper"
          background
          small
          @size-change="page = 1"
        />
      </div>
    </div>

    <el-dialog v-model="importOpen" class="knowledge-import-dialog" title="从商品详情导入资料" width="630px" destroy-on-close>
      <p class="knowledge-import-copy">系统会将商品详情、包装清单、售后说明和规格参数汇总为一条商品知识。确认真实资料后，再依次做“生成切片”和“生成向量”。</p>
      <el-radio-group v-model="importMode" class="knowledge-import-radio">
        <el-radio value="selected">导入指定商品</el-radio>
        <el-radio value="all">一键导入全部商品</el-radio>
      </el-radio-group>
      <el-select v-if="importMode === 'selected'" v-model="importProductId" class="knowledge-import-select" popper-class="knowledge-import-popper" filterable placeholder="请选择商品">
        <el-option v-for="product in importProducts" :key="product.id" :label="product.name" :value="product.id">
          <div class="knowledge-import-option"><span>{{ product.name }}</span></div>
        </el-option>
      </el-select>
      <div v-else class="knowledge-import-all-hint">将从当前商品目录导入 {{ importProducts.length }} 件商品，每件生成 1 条商品综合知识资料。</div>
      <template #footer><el-button @click="importOpen = false">取消</el-button><el-button type="primary" :loading="importing" @click="confirmImport">确认导入</el-button></template>
    </el-dialog>

    <el-dialog v-model="editorOpen" :title="editor.id ? '编辑知识资料' : '新增知识资料'" width="760px" destroy-on-close>
      <el-form :model="editor" label-position="top">
        <div class="knowledge-form-grid">
          <el-form-item label="商品名称"><el-input v-model="editor.productName" placeholder="可关联商品名称" /></el-form-item>
          <el-form-item label="商品编号"><el-input v-model="editor.productNo" placeholder="例如：SP202606260020" /></el-form-item>
          <el-form-item label="资料标题" required><el-input v-model="editor.title" placeholder="例如：商品参数与使用说明" /></el-form-item>
          <el-form-item label="知识类型" required><el-select v-model="editor.knowledgeType"><el-option label="商品综合资料" value="商品综合资料" /><el-option label="卖点说明" value="卖点说明" /><el-option label="参数资料" value="参数资料" /><el-option label="FAQ" value="FAQ" /><el-option label="售后规则" value="售后规则" /></el-select></el-form-item>
          <el-form-item label="来源类型"><el-select v-model="editor.sourceType"><el-option label="用户上传" value="用户上传" /><el-option label="商品详情" value="商品详情" /><el-option label="售后规则" value="售后规则" /><el-option label="评价摘要" value="评价摘要" /></el-select></el-form-item>
          <el-form-item label="排序"><el-input-number v-model="editor.sortOrder" :min="0" :max="999" /></el-form-item>
        </div>
        <el-form-item label="原始文件"><el-upload :auto-upload="false" :show-file-list="false" :on-change="handleFileChange" accept=".md,.txt,.pdf,.docx"><el-button>选择 Markdown / TXT / PDF / DOCX</el-button></el-upload><span v-if="editor.fileName" class="knowledge-file-name">{{ editor.fileName }}</span></el-form-item>
        <el-form-item label="资料来源 URL"><el-input v-model="editor.sourceUrl" placeholder="可选，建议填写官方文档地址" /></el-form-item>
        <el-form-item label="资料正文" required><el-input v-model="editor.content" type="textarea" :rows="7" maxlength="10000" show-word-limit placeholder="上传文件后可继续编辑；正文将用于后续切片与 Embedding。" /></el-form-item>
        <el-form-item label="状态"><el-switch v-model="editor.status" active-text="启用" inactive-text="停用" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="editorOpen = false">取消</el-button><el-button type="primary" :loading="saving" @click="saveDocument">保存资料</el-button></template>
    </el-dialog>

    <el-dialog v-model="detailOpen" title="知识资料详情" width="760px" destroy-on-close>
      <template v-if="detailRow"><div class="knowledge-detail-meta"><span>{{ detailRow.productName }}</span><el-tag>{{ detailRow.knowledgeType }}</el-tag><el-tag type="success">{{ detailRow.status ? '启用' : '停用' }}</el-tag></div><h3>{{ detailRow.title }}</h3><p class="knowledge-detail-source">来源：{{ detailRow.sourceType }} · {{ detailRow.fileName || '手工录入' }}<a v-if="detailRow.sourceUrl" :href="detailRow.sourceUrl" target="_blank" rel="noreferrer">查看来源</a></p><pre class="knowledge-content-preview">{{ detailRow.content }}</pre></template>
    </el-dialog>
  </section>
</template>
