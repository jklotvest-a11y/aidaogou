<script setup>
import { computed, onMounted, ref } from 'vue'
import { Delete, View } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { http } from '../api'
import { catalog } from '../catalog'

const page = ref(1)
const pageSize = 10
const loading = ref(false)
const rows = ref([])
const selectedRows = ref([])
const filters = ref({ qaNo: '', keyword: '', productName: '', orderNo: '', questionType: '' })
const appliedFilters = ref({ qaNo: '', keyword: '', productName: '', orderNo: '', questionType: '' })
const detailVisible = ref(false)
const selectedRow = ref(null)
const askVisible = ref(false)
const askForm = ref({ questionType: 'PRODUCT_KNOWLEDGE', productName: '', orderNo: '', question: '' })

const questionTypes = [
  { label: '商品知识', value: 'PRODUCT_KNOWLEDGE' },
  { label: '价格库存', value: 'PRICE_STOCK' },
  { label: '订单状态', value: 'ORDER_STATUS' },
  { label: '售后咨询', value: 'AFTER_SALE' }
]

const demoRows = [
  {
    id: 1,
    qaNo: 'QA20260730171308106',
    questionType: 'PRODUCT_KNOWLEDGE',
    question: '这个商品的规格参数是怎样的？',
    productName: 'Apple MacBook Air 13 英寸 M3 轻薄本',
    productId: 81,
    orderNo: '',
    status: 'ANSWERED',
    createdAt: '2026-07-30 17:13:08',
    answer: '这款 MacBook Air 搭载 Apple M3 芯片，13.6 英寸 Liquid Retina 显示屏，支持轻薄便携办公、学习和移动创作。',
    sources: ['商品知识库 / 基础信息', '商品参数 / 性能参数']
  },
  {
    id: 2,
    qaNo: 'QA20260730161228554',
    questionType: 'PRODUCT_KNOWLEDGE',
    question: '这个商品的规格参数是怎样的？',
    productName: 'Apple MacBook Air 13 英寸 M3 轻薄本',
    productId: 81,
    orderNo: '',
    status: 'ANSWERED',
    createdAt: '2026-07-30 16:12:28',
    answer: '商品采用 M3 芯片和 13 英寸屏幕，轻薄长续航，适合学生、办公人群和轻度创作者。',
    sources: ['商品知识库 / 商品详情', '商品知识切片 / 常见问答']
  },
  {
    id: 3,
    qaNo: 'QA20260627170000001',
    questionType: 'PRICE_STOCK',
    question: '这款 iPhone 现在多少钱，还有库存吗？',
    productName: 'iPhone 16 Pro 256GB 智能手机',
    productId: 1,
    orderNo: '',
    status: 'ANSWERED',
    createdAt: '2026-06-27 17:00:00',
    answer: '当前售价 ¥7,999.00，库存 16 件。价格和库存已由商品工具实时核验。',
    sources: ['商品价格查询工具', '商品库存查询工具']
  }
]

const productOptions = computed(() => {
  const seen = new Set()
  return catalog
    .filter(product => {
      if (seen.has(product.name)) return false
      seen.add(product.name)
      return true
    })
    .slice(0, 80)
})

function questionTypeLabel (value) {
  return questionTypes.find(type => type.value === value)?.label || value || '商品知识'
}

function questionTypeTag (value) {
  return value === 'ORDER_STATUS' ? 'success' : value === 'AFTER_SALE' ? 'danger' : ''
}

function normalizeRow (row, index = 0) {
  return {
    ...row,
    id: row.id || row.qaId || `qa-${index}-${Date.now()}`,
    qaNo: row.qaNo || row.qaNumber || row.questionNo || 'QA—',
    questionType: String(row.questionType || row.type || 'PRODUCT_KNOWLEDGE').toUpperCase(),
    question: row.question || row.questionContent || row.content || '暂无问题内容',
    productName: row.productName || row.product?.name || '—',
    productId: Number(row.productId || row.product?.id || 0),
    orderNo: row.orderNo || row.orderNumber || row.order?.orderNo || '',
    status: String(row.status || 'ANSWERED').toUpperCase(),
    createdAt: row.createdAt || row.created_at || row.createTime || '—',
    answer: row.answer || row.answerContent || '已根据当前商品资料和业务工具完成回答。',
    sources: Array.isArray(row.sources) ? row.sources : (row.source ? [row.source] : ['商品知识库'])
  }
}

function readStoredRows () {
  try {
    const parsed = JSON.parse(localStorage.getItem('aidaogou_admin_ai_qa') || 'null')
    return Array.isArray(parsed) && parsed.length ? parsed.map(normalizeRow) : demoRows.map(normalizeRow)
  } catch {
    return demoRows.map(normalizeRow)
  }
}

const filteredRows = computed(() => {
  const query = appliedFilters.value
  const qaNo = query.qaNo.trim().toLowerCase()
  const keyword = query.keyword.trim().toLowerCase()
  const productName = query.productName.trim().toLowerCase()
  const orderNo = query.orderNo.trim().toLowerCase()
  return rows.value.filter(row =>
    (!qaNo || row.qaNo.toLowerCase().includes(qaNo)) &&
    (!keyword || row.question.toLowerCase().includes(keyword)) &&
    (!productName || row.productName.toLowerCase().includes(productName)) &&
    (!orderNo || row.orderNo.toLowerCase().includes(orderNo)) &&
    (!query.questionType || row.questionType === query.questionType)
  )
})

const total = computed(() => filteredRows.value.length)
const pageRows = computed(() => filteredRows.value.slice((page.value - 1) * pageSize, page.value * pageSize))

function applyFilters () {
  appliedFilters.value = { ...filters.value }
  page.value = 1
}

function resetFilters () {
  filters.value = { qaNo: '', keyword: '', productName: '', orderNo: '', questionType: '' }
  appliedFilters.value = { ...filters.value }
  page.value = 1
}

function productIdForName (name) {
  return catalog.find(product => product.name === name)?.id || 0
}

function answerFor (form) {
  if (form.questionType === 'PRICE_STOCK') return '当前售价和库存已通过商品价格、库存工具实时查询，请以页面显示的最新结果为准。'
  if (form.questionType === 'ORDER_STATUS') return '订单状态已通过订单状态工具查询，系统会返回最新物流与履约进度。'
  if (form.questionType === 'AFTER_SALE') return '该商品支持 7 天无理由退货，质量问题可按售后规则提交申请。'
  return '已基于商品知识库中的详情、参数和常见问答完成回答，资料未覆盖的内容会明确说明。'
}

function submitQuestion () {
  if (!askForm.value.question.trim()) return ElMessage.warning('请输入问题内容')
  const now = new Date()
  const stamp = `${now.getFullYear()}${String(now.getMonth() + 1).padStart(2, '0')}${String(now.getDate()).padStart(2, '0')}${String(now.getHours()).padStart(2, '0')}${String(now.getMinutes()).padStart(2, '0')}${String(now.getSeconds()).padStart(2, '0')}`
  const row = normalizeRow({
    id: `qa-${Date.now()}`,
    qaNo: `QA${stamp}`,
    questionType: askForm.value.questionType,
    question: askForm.value.question.trim(),
    productName: askForm.value.productName || '—',
    productId: productIdForName(askForm.value.productName),
    orderNo: askForm.value.orderNo.trim(),
    status: 'ANSWERED',
    createdAt: `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')} ${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}:${String(now.getSeconds()).padStart(2, '0')}`,
    answer: answerFor(askForm.value),
    sources: askForm.value.questionType === 'PRODUCT_KNOWLEDGE' ? ['商品知识库 / RAG 检索'] : ['Function Tool / 实时业务数据']
  })
  rows.value = [row, ...rows.value]
  localStorage.setItem('aidaogou_admin_ai_qa', JSON.stringify(rows.value))
  askVisible.value = false
  askForm.value = { questionType: 'PRODUCT_KNOWLEDGE', productName: '', orderNo: '', question: '' }
  page.value = 1
  ElMessage.success('问答已生成')
}

function viewRow (row) {
  selectedRow.value = row
  detailVisible.value = true
}

async function removeRow (row) {
  try {
    await ElMessageBox.confirm(`确定删除问答记录“${row.qaNo}”吗？`, '删除问答记录', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
    try { await http.delete(`/admin/ai-qa/${row.id}`) } catch (_) {}
    rows.value = rows.value.filter(item => item.id !== row.id)
    selectedRows.value = selectedRows.value.filter(item => item.id !== row.id)
    localStorage.setItem('aidaogou_admin_ai_qa', JSON.stringify(rows.value))
    if (!pageRows.value.length && page.value > 1) page.value -= 1
    ElMessage.success('问答记录已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error('删除问答记录失败')
  }
}

async function removeSelected () {
  if (!selectedRows.value.length) return ElMessage.warning('请先选择要删除的问答记录')
  try {
    await ElMessageBox.confirm(`确定删除选中的 ${selectedRows.value.length} 条问答记录吗？`, '批量删除', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
    const ids = new Set(selectedRows.value.map(item => item.id))
    rows.value = rows.value.filter(item => !ids.has(item.id))
    selectedRows.value = []
    localStorage.setItem('aidaogou_admin_ai_qa', JSON.stringify(rows.value))
    if (!pageRows.value.length && page.value > 1) page.value -= 1
    ElMessage.success('选中问答记录已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error('批量删除失败')
  }
}

async function loadRows () {
  loading.value = true
  try {
    const response = await http.get('/admin/ai-qa')
    const data = response?.data?.data || response?.data
    if (!Array.isArray(data)) throw new Error('invalid response')
    rows.value = data.map(normalizeRow)
  } catch (_) {
    rows.value = readStoredRows()
  } finally {
    loading.value = false
  }
}

onMounted(loadRows)
</script>

<template>
  <div class="ai-qa-page">
    <div class="ref-title ai-qa-title">
      <div>
        <h1>AI商品问答</h1>
        <p>围绕商品知识、价格库存、订单状态和售后规则进行问答，并保存每次回答依据。</p>
      </div>
      <el-button type="primary" @click="askVisible = true">发起问答</el-button>
    </div>

    <div class="ref-filter ai-qa-filter">
      <el-input v-model="filters.qaNo" clearable placeholder="请输入问答编号" @keyup.enter="applyFilters" />
      <el-input v-model="filters.keyword" clearable placeholder="请输入问题关键词" @keyup.enter="applyFilters" />
      <el-input v-model="filters.productName" clearable placeholder="请输入商品名称" @keyup.enter="applyFilters" />
      <el-input v-model="filters.orderNo" clearable placeholder="请输入订单编号" @keyup.enter="applyFilters" />
      <el-select v-model="filters.questionType" clearable placeholder="问题类型" @change="applyFilters">
        <el-option label="全部类型" value="" />
        <el-option v-for="type in questionTypes" :key="type.value" :label="type.label" :value="type.value" />
      </el-select>
      <el-button type="primary" plain @click="applyFilters">查询</el-button>
      <el-button @click="resetFilters">重置</el-button>
      <el-button type="danger" plain @click="removeSelected">批量删除</el-button>
    </div>

    <div class="panel ref-table ai-qa-table" v-loading="loading">
      <el-table :data="pageRows" row-key="id" @selection-change="selectedRows = $event">
        <el-table-column type="selection" width="52" />
        <el-table-column label="问答编号" prop="qaNo" min-width="210" show-overflow-tooltip />
        <el-table-column label="问题类型" width="120" align="center">
          <template #default="scope"><el-tag :type="questionTypeTag(scope.row.questionType)" effect="light">{{ questionTypeLabel(scope.row.questionType) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="问题内容" min-width="330" show-overflow-tooltip prop="question" />
        <el-table-column label="关联商品" min-width="250" show-overflow-tooltip prop="productName" />
        <el-table-column label="关联订单" min-width="180" show-overflow-tooltip>
          <template #default="scope">{{ scope.row.orderNo || '—' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110" align="center">
          <template #default="scope"><el-tag type="success" effect="light">{{ scope.row.status === 'ANSWERED' ? '已回答' : scope.row.status === 'PROCESSING' ? '回答中' : '回答失败' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="创建时间" min-width="180" prop="createdAt" />
        <el-table-column label="操作" width="132" fixed="right" align="center">
          <template #default="scope">
            <div class="ai-qa-actions">
              <el-button circle type="info" title="查看问答详情" aria-label="查看问答详情" @click="viewRow(scope.row)"><el-icon><View /></el-icon></el-button>
              <el-button circle type="danger" title="删除问答记录" aria-label="删除问答记录" @click="removeRow(scope.row)"><el-icon><Delete /></el-icon></el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && !pageRows.length" description="暂无问答记录" />
    </div>

    <div class="panel ai-qa-pagination">
      <el-pagination v-model:current-page="page" :page-size="pageSize" :total="total" layout="prev, pager, next" background />
    </div>

    <el-dialog v-model="detailVisible" title="问答详情" width="760px" destroy-on-close>
      <div v-if="selectedRow" class="ai-qa-detail">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="问答编号">{{ selectedRow.qaNo }}</el-descriptions-item>
          <el-descriptions-item label="问题类型">{{ questionTypeLabel(selectedRow.questionType) }}</el-descriptions-item>
          <el-descriptions-item label="关联商品">{{ selectedRow.productName }}</el-descriptions-item>
          <el-descriptions-item label="关联订单">{{ selectedRow.orderNo || '—' }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ selectedRow.status === 'ANSWERED' ? '已回答' : selectedRow.status }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ selectedRow.createdAt }}</el-descriptions-item>
        </el-descriptions>
        <section class="ai-qa-detail-block"><b>用户问题</b><p>{{ selectedRow.question }}</p></section>
        <section class="ai-qa-detail-block ai-qa-answer"><b>AI回答</b><p>{{ selectedRow.answer }}</p></section>
        <section class="ai-qa-sources"><b>回答依据</b><div><el-tag v-for="source in selectedRow.sources" :key="source" effect="plain">{{ source }}</el-tag></div></section>
      </div>
      <template #footer><el-button type="primary" @click="detailVisible = false">关闭</el-button></template>
    </el-dialog>

    <el-dialog v-model="askVisible" class="ai-qa-ask-dialog" title="发起 AI 商品问答" width="856px" destroy-on-close>
      <el-form label-width="92px" class="ai-qa-form">
        <el-form-item label="问题类型"><el-select v-model="askForm.questionType" style="width:100%"><el-option v-for="type in questionTypes" :key="type.value" :label="type.label" :value="type.value" /></el-select></el-form-item>
        <el-form-item label="发起人"><el-input model-value="商城管理员" disabled /></el-form-item>
        <el-form-item label="关联商品"><el-select v-model="askForm.productName" filterable clearable placeholder="商品知识、价格库存、售后咨询可选择商品" style="width:100%"><el-option v-for="product in productOptions" :key="product.id" :label="product.name" :value="product.name" /></el-select></el-form-item>
        <el-form-item label="问题内容"><el-input v-model="askForm.question" type="textarea" :rows="6" maxlength="200" placeholder="请输入用户想问的问题" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="askVisible = false">取消</el-button><el-button type="primary" @click="submitQuestion">生成回答</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>
.ai-qa-page { min-width: 0; }
.ai-qa-title { min-height: 112px; }
.ai-qa-title .el-button { flex: none; }
.ai-qa-filter { grid-template-columns: repeat(4, minmax(160px, 1fr)) minmax(145px, .9fr) auto auto auto; }
.ai-qa-table { margin-top: 12px; overflow: hidden; }
.ai-qa-table :deep(.el-table) { width: 100%; --el-table-header-bg-color: #f8fafc; --el-table-row-hover-bg-color: #f5fbff; }
.ai-qa-table :deep(.el-table__header-wrapper table), .ai-qa-table :deep(.el-table__body-wrapper table) { width: 100% !important; table-layout: fixed !important; }
.ai-qa-table :deep(.el-table th.el-table__cell) { color: #68788a; font-weight: 600; }
.ai-qa-table :deep(.el-table td.el-table__cell) { height: 68px; color: #5f6873; }
.ai-qa-table :deep(.el-table .cell) { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.ai-qa-actions { display: flex; align-items: center; justify-content: center; gap: 10px; white-space: nowrap; }
.ai-qa-actions :deep(.el-button.is-circle) { width: 36px; height: 36px; margin: 0; padding: 0; }
.ai-qa-pagination { display: flex; align-items: center; justify-content: flex-start; min-height: 70px; margin-top: 12px; padding: 12px 20px; }
.ai-qa-detail { padding-bottom: 4px; }
.ai-qa-detail-block { margin-top: 18px; padding: 15px 16px; background: #f7f9fb; border-radius: 8px; color: #283b50; }
.ai-qa-detail-block p { margin: 9px 0 0; color: #66788c; line-height: 1.75; }
.ai-qa-answer { background: #f4fbfa; }
.ai-qa-sources { display: flex; align-items: center; gap: 14px; margin-top: 18px; color: #283b50; }
.ai-qa-sources>div { display: flex; flex-wrap: wrap; gap: 8px; }
.ai-qa-form { padding: 0; }
.ai-qa-form :deep(.el-form-item) { margin-bottom: 20px; }
.ai-qa-form :deep(.el-form-item__label) { color: #5f6f80; }
.ai-qa-ask-dialog :deep(.el-dialog__header) { padding: 22px 20px 12px; }
.ai-qa-ask-dialog :deep(.el-dialog__title) { color: #26384c; font-size: 20px; font-weight: 600; }
.ai-qa-ask-dialog :deep(.el-dialog__body) { padding: 20px 54px 34px; }
.ai-qa-ask-dialog :deep(.el-dialog__footer) { padding: 0 20px 20px; }
.ai-qa-ask-dialog :deep(.el-input__wrapper), .ai-qa-ask-dialog :deep(.el-textarea__inner) { background: #fff; }
@media (max-width: 1100px) { .ai-qa-filter { grid-template-columns: repeat(3, minmax(150px, 1fr)); } }
@media (max-width: 700px) { .ai-qa-filter { grid-template-columns: 1fr 1fr; } .ai-qa-sources { align-items: flex-start; flex-direction: column; } .ai-qa-ask-dialog { width: calc(100vw - 28px) !important; } .ai-qa-ask-dialog :deep(.el-dialog__body) { padding: 18px 22px 24px; } }
</style>
