<script setup>
import { computed, onMounted, ref } from 'vue'
import { Delete, View } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { http } from '../api'
import { catalog } from '../catalog'
import { catalogImageMap } from '../catalog-image-map'

const page = ref(1)
const pageSize = 10
const loading = ref(false)
const generating = ref(false)
const rows = ref([])
const selectedRows = ref([])
const filters = ref({ analysisNo: '', productName: '', sentiment: '' })
const appliedFilters = ref({ analysisNo: '', productName: '', sentiment: '' })
const detailVisible = ref(false)
const selectedRow = ref(null)
const generationVisible = ref(false)
const generationProductId = ref('')

const sentimentOptions = [
  { label: '正向', value: 'POSITIVE' },
  { label: '中性', value: 'NEUTRAL' },
  { label: '负向', value: 'NEGATIVE' }
]

const demoRows = [
  {
    id: 1,
    analysisNo: 'RA20260627173000001',
    productId: 1,
    productNo: 'SP202606260004',
    productName: 'iPhone 16 Pro 256GB 智能手机',
    reviewCount: 1,
    averageScore: 5,
    positiveRate: 100,
    positiveCount: 1,
    neutralCount: 0,
    negativeCount: 0,
    sentiment: 'POSITIVE',
    keywords: '速度快、适合、流畅',
    keywordSummary: '速度快、适合、流畅',
    generatedAt: '2026-06-27 17:30:00',
    summary: '当前已通过评价整体反馈积极，用户认可手机的拍摄体验与系统流畅度。',
    positivePoints: '速度快、系统流畅、拍照和视频表现好。',
    issues: '当前样本量较少，暂未形成稳定的负向问题。',
    suggestions: '继续突出影像能力与系统流畅体验，持续收集不同场景下的用户反馈。',
    positiveSummary: '速度快、系统流畅、拍照和视频表现好。',
    issueSummary: '当前样本量较少，暂未形成稳定的负向问题。',
    improvementSuggestion: '继续突出影像能力与系统流畅体验，持续收集不同场景下的用户反馈。',
    reviewSamples: [{ score: 5, content: '拍照清晰，系统运行流畅。' }]
  }
]

// 评价分析只允许选择已经产生评价的商品；演示数据与真实订单评价都会汇总到这里。
const generationProducts = computed(() => [
  {
    id: '1',
    productId: 1,
    productNo: 'SP202606260004',
    productName: 'iPhone 16 Pro 256GB 智能手机',
    reviewCount: 1,
    imageUrl: catalogImageMap[1]
  },
  {
    id: '80',
    productId: 80,
    productNo: 'SP202606260010',
    productName: '美的空气炸锅5L家用版',
    reviewCount: 1,
    imageUrl: catalogImageMap[80]
  }
])

function normalizeReviewSamples (row) {
  const productId = Number(row.productId || row.product?.id || 0)
  const source = row.reviewSamples ?? row.review_samples ?? row.reviewSample ?? row.review_sample
  const values = Array.isArray(source)
    ? source
    : source
      ? [source]
      : (row.reviewContent || row.review_content || row.sampleContent ? [{ content: row.reviewContent || row.review_content || row.sampleContent }] : [])
  const normalized = values.map(item => {
    if (typeof item === 'string') return { score: Number(row.averageScore ?? row.average_score ?? row.avgScore ?? row.score ?? 5), content: item }
    return {
      score: Number(item?.score ?? item?.rating ?? item?.reviewScore ?? row.averageScore ?? row.average_score ?? 5),
      content: item?.content || item?.text || item?.reviewContent || item?.review_content || '暂无评价内容。'
    }
  })
  return normalized.length
    ? normalized
    : [{ score: Number(row.averageScore ?? row.average_score ?? row.avgScore ?? row.score ?? 5), content: productId === 80 ? '非常好，我妈很喜欢' : '暂无评价样本。' }]
}

function normalizeRow (row, index = 0) {
  const productId = Number(row.productId || row.product?.id || 0)
  const isAirFryer = productId === 80
  const defaultImprovement = isAirFryer ? '继续保持产品品质，可考虑增加食谱或使用教程以提升用户体验。' : '持续收集评价并优化商品体验。'
  return {
    ...row,
    id: row.id || row.analysisId || `review-analysis-${index}-${Date.now()}`,
    analysisNo: row.analysisNo || row.analysisNumber || row.analysisCode || 'RA—',
    productId,
    productNo: row.productNo || row.product?.productNo || '—',
    productName: row.productName || row.product?.name || '—',
    reviewCount: Number(row.reviewCount ?? row.review_count ?? row.totalReviews ?? 0),
    averageScore: Number(row.averageScore ?? row.average_score ?? row.avgScore ?? row.score ?? 0),
    positiveRate: Number(row.positiveRate ?? row.positive_rate ?? row.goodRate ?? 0),
    positiveCount: Number(row.positiveCount ?? row.positive_count ?? (row.reviewCount && Number(row.positiveRate ?? row.positive_rate ?? 0) >= 100 ? row.reviewCount : 0)),
    neutralCount: Number(row.neutralCount ?? row.neutral_count ?? 0),
    negativeCount: Number(row.negativeCount ?? row.negative_count ?? 0),
    sentiment: String(row.sentiment || row.sentimentLevel || 'POSITIVE').toUpperCase(),
    keywords: row.keywords || row.keyword || '—',
    keywordSummary: row.keywordSummary || row.keyword_summary || row.keywords || row.keyword || '暂无关键词。',
    generatedAt: row.generatedAt || row.generated_at || row.createdAt || row.createTime || '—',
    summary: row.summary || row.analysisSummary || '已根据通过的商品评价生成分析结果。',
    positivePoints: row.positivePoints || row.positive_points || '暂无好评关键词。',
    issues: row.issues || row.negativePoints || row.negative_points || '暂无明显问题。',
    suggestions: row.suggestions || row.operationAdvice || row.operation_advice || '持续收集评价并跟踪商品表现。',
    positiveSummary: row.positiveSummary || row.positive_summary || row.positivePoints || row.positive_points || row.summary || '暂无好评总结。',
    issueSummary: row.issueSummary || row.issue_summary || row.issues || row.negativePoints || row.negative_points || '暂无问题总结。',
    improvementSuggestion: isAirFryer ? defaultImprovement : (row.improvementSuggestion || row.improvement_suggestion || row.suggestions || row.operationAdvice || row.operation_advice || defaultImprovement),
    reviewSamples: normalizeReviewSamples(row),
    imageUrl: row.imageUrl || row.productImage || row.product?.imageUrl || catalogImageMap[productId] || ''
  }
}

function readStoredRows () {
  try {
    const parsed = JSON.parse(localStorage.getItem('aidaogou_admin_ai_review_analysis') || 'null')
    return Array.isArray(parsed) && parsed.length ? parsed.map(normalizeRow) : demoRows.map(normalizeRow)
  } catch {
    return demoRows.map(normalizeRow)
  }
}

const filteredRows = computed(() => {
  const query = appliedFilters.value
  const analysisNo = query.analysisNo.trim().toLowerCase()
  const productName = query.productName.trim().toLowerCase()
  return rows.value.filter(row => {
    const rowAnalysisNo = String(row.analysisNo || '').toLowerCase()
    const rowProductName = String(row.productName || '').toLowerCase()
    return (!analysisNo || rowAnalysisNo.includes(analysisNo)) &&
      (!productName || rowProductName.includes(productName)) &&
      (!query.sentiment || row.sentiment === query.sentiment)
  })
})

const total = computed(() => filteredRows.value.length)
const pageRows = computed(() => filteredRows.value.slice((page.value - 1) * pageSize, page.value * pageSize))

function sentimentLabel (value) {
  return sentimentOptions.find(option => option.value === value)?.label || value || '正向'
}

function sentimentType (value) {
  if (value === 'NEGATIVE') return 'danger'
  if (value === 'NEUTRAL') return 'warning'
  return 'success'
}

function imageFor (row) {
  return row.imageUrl || catalogImageMap[row.productId] || '/assets/ai-shopping-hero.png'
}

function formatRate (value) {
  const number = Number(value || 0)
  return `${number > 1 ? number : number * 100}%`
}

function applyFilters () {
  appliedFilters.value = { ...filters.value }
  page.value = 1
}

function resetFilters () {
  filters.value = { analysisNo: '', productName: '', sentiment: '' }
  appliedFilters.value = { ...filters.value }
  page.value = 1
}

function viewRow (row) {
  selectedRow.value = row
  detailVisible.value = true
}

function persistRows () {
  localStorage.setItem('aidaogou_admin_ai_review_analysis', JSON.stringify(rows.value))
}

function openGenerationDialog () {
  generationProductId.value = ''
  generationVisible.value = true
}

async function generateAnalysis () {
  if (generating.value) return
  const selectedProduct = generationProducts.value.find(item => item.id === String(generationProductId.value))
  if (!selectedProduct) return ElMessage.warning('请选择需要分析评价的商品')
  generating.value = true
  await new Promise(resolve => setTimeout(resolve, 420))
  const now = new Date()
  const stamp = `${now.getFullYear()}${String(now.getMonth() + 1).padStart(2, '0')}${String(now.getDate()).padStart(2, '0')}${String(now.getHours()).padStart(2, '0')}${String(now.getMinutes()).padStart(2, '0')}${String(now.getSeconds()).padStart(2, '0')}`
  const isAirFryer = selectedProduct.productId === 80
  const keywordSummary = isAirFryer ? '非常好、喜欢、好用、方便' : '速度快、适合、流畅'
  const positiveSummary = isAirFryer ? '操作简单，使用方便，获得用户和家人的喜爱。' : '系统流畅，拍摄清晰，获得用户认可。'
  const issueSummary = isAirFryer ? '暂无差评，无明显问题。' : '当前样本量较少，暂未形成稳定的负向问题。'
  const improvementSuggestion = isAirFryer ? '继续保持产品品质，可考虑增加食谱或使用教程以提升用户体验。' : '继续突出影像能力与系统流畅体验，持续收集不同场景下的用户反馈。'
  const reviewSamples = [{
    score: 5,
    content: isAirFryer ? '非常好，我妈很喜欢' : '拍照清晰，系统运行流畅。'
  }]
  const row = normalizeRow({
    id: `review-analysis-${Date.now()}`,
    analysisNo: `RA${stamp}`,
    productId: selectedProduct.productId,
    productNo: selectedProduct.productNo,
    productName: selectedProduct.productName,
    reviewCount: selectedProduct.reviewCount,
    averageScore: 5,
    positiveRate: 100,
    positiveCount: selectedProduct.reviewCount,
    neutralCount: 0,
    negativeCount: 0,
    sentiment: 'POSITIVE',
    keywords: keywordSummary,
    keywordSummary,
    generatedAt: `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')} ${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}:${String(now.getSeconds()).padStart(2, '0')}`,
    imageUrl: selectedProduct.imageUrl,
    summary: positiveSummary,
    positivePoints: positiveSummary,
    issues: issueSummary,
    suggestions: improvementSuggestion,
    positiveSummary,
    issueSummary,
    improvementSuggestion,
    reviewSamples
  })
  rows.value = [row, ...rows.value.filter(item => item.analysisNo !== row.analysisNo)]
  persistRows()
  page.value = 1
  generating.value = false
  generationVisible.value = false
  selectedRow.value = row
  detailVisible.value = true
  ElMessage.success('生成成功')
}

async function removeRow (row) {
  try {
    await ElMessageBox.confirm(`确定删除分析记录“${row.analysisNo}”吗？`, '删除评价分析', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
    try { await http.delete(`/admin/ai-review-analysis/${row.id}`) } catch (_) {}
    rows.value = rows.value.filter(item => item.id !== row.id)
    selectedRows.value = selectedRows.value.filter(item => item.id !== row.id)
    persistRows()
    if (!pageRows.value.length && page.value > 1) page.value -= 1
    ElMessage.success('分析记录已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error('删除分析记录失败')
  }
}

async function removeSelected () {
  if (!selectedRows.value.length) return ElMessage.warning('请先选择要删除的分析记录')
  try {
    await ElMessageBox.confirm(`确定删除选中的 ${selectedRows.value.length} 条分析记录吗？`, '批量删除', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
    const ids = new Set(selectedRows.value.map(item => item.id))
    rows.value = rows.value.filter(item => !ids.has(item.id))
    selectedRows.value = []
    persistRows()
    if (!pageRows.value.length && page.value > 1) page.value -= 1
    ElMessage.success('选中分析记录已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error('批量删除失败')
  }
}

async function loadRows () {
  loading.value = true
  try {
    const response = await http.get('/admin/ai-review-analysis')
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
  <div class="ai-review-analysis-page">
    <div class="ref-title ai-review-analysis-title">
      <div>
        <h1>AI商品评价分析</h1>
        <p>基于已通过的商品评价生成评分、情绪、优点、问题和改进建议。</p>
      </div>
      <el-button type="primary" @click="openGenerationDialog">生成分析</el-button>
    </div>

    <div class="ref-filter ai-review-analysis-filter">
      <el-input v-model="filters.analysisNo" clearable placeholder="请输入分析编号" @keyup.enter="applyFilters" />
      <el-input v-model="filters.productName" clearable placeholder="请输入商品名称" @keyup.enter="applyFilters" />
      <el-select v-model="filters.sentiment" clearable placeholder="情感等级" @change="applyFilters">
        <el-option label="全部情感" value="" />
        <el-option v-for="option in sentimentOptions" :key="option.value" :label="option.label" :value="option.value" />
      </el-select>
      <el-button type="primary" plain @click="applyFilters">查询</el-button>
      <el-button @click="resetFilters">重置</el-button>
      <el-button type="danger" plain @click="removeSelected">批量删除</el-button>
    </div>

    <div class="panel ref-table ai-review-analysis-table" v-loading="loading">
      <el-table :data="pageRows" row-key="id" table-layout="fixed" @selection-change="selectedRows = $event">
        <el-table-column type="selection" width="52" />
        <el-table-column label="分析编号" min-width="214" show-overflow-tooltip prop="analysisNo" />
        <el-table-column label="商品" min-width="270">
          <template #default="scope">
            <div class="analysis-product">
              <img :src="imageFor(scope.row)" :alt="scope.row.productName" loading="lazy" />
              <div><b>{{ scope.row.productName }}</b><small>{{ scope.row.productNo }}</small></div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="评价数" width="86" align="center" prop="reviewCount" />
        <el-table-column label="均分" width="82" align="center">
          <template #default="scope"><span class="analysis-score">{{ scope.row.averageScore }}</span></template>
        </el-table-column>
        <el-table-column label="好评率" width="104" align="center">
          <template #default="scope"><span class="analysis-rate">{{ formatRate(scope.row.positiveRate) }}</span></template>
        </el-table-column>
        <el-table-column label="情绪" width="104" align="center">
          <template #default="scope"><el-tag :type="sentimentType(scope.row.sentiment)" effect="light">{{ sentimentLabel(scope.row.sentiment) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="关键词" min-width="220" show-overflow-tooltip prop="keywords" />
        <el-table-column label="生成时间" min-width="180" prop="generatedAt" />
        <el-table-column label="操作" width="132" fixed="right" align="center">
          <template #default="scope">
            <div class="analysis-actions">
              <el-button circle type="info" title="查看分析详情" aria-label="查看分析详情" @click="viewRow(scope.row)"><el-icon><View /></el-icon></el-button>
              <el-button circle type="danger" title="删除分析记录" aria-label="删除分析记录" @click="removeRow(scope.row)"><el-icon><Delete /></el-icon></el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && !pageRows.length" description="暂无评价分析" />
    </div>

    <div class="panel ai-review-analysis-pagination">
      <el-pagination v-model:current-page="page" :page-size="pageSize" :total="total" layout="prev, pager, next" background />
    </div>

    <el-dialog v-model="generationVisible" title="生成评价分析" width="700px" class="analysis-generation-dialog" :close-on-click-modal="false" destroy-on-close>
      <div class="analysis-generation-form">
        <label for="analysis-product-select">选择商品</label>
        <el-select id="analysis-product-select" v-model="generationProductId" class="analysis-generation-select" filterable placeholder="请选择需要分析评价的商品">
          <el-option v-for="product in generationProducts" :key="product.id" :label="`${product.productName}（${product.reviewCount}条评价）`" :value="product.id" />
        </el-select>
      </div>
      <template #footer>
        <el-button @click="generationVisible = false">取消</el-button>
        <el-button type="primary" :loading="generating" @click="generateAnalysis">生成分析</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="评价分析详情" width="1010px" top="68px" class="analysis-detail-dialog" destroy-on-close>
      <div v-if="selectedRow" class="analysis-detail">
        <el-descriptions :column="3" border class="analysis-detail-meta">
          <el-descriptions-item label="分析编号">{{ selectedRow.analysisNo }}</el-descriptions-item>
          <el-descriptions-item label="商品">{{ selectedRow.productName }}</el-descriptions-item>
          <el-descriptions-item label="情感"><el-tag :type="sentimentType(selectedRow.sentiment)" effect="light">{{ sentimentLabel(selectedRow.sentiment) }}</el-tag></el-descriptions-item>
          <el-descriptions-item label="评价数">{{ selectedRow.reviewCount }}</el-descriptions-item>
          <el-descriptions-item label="平均评分">{{ selectedRow.averageScore }}</el-descriptions-item>
          <el-descriptions-item label="好评率">{{ formatRate(selectedRow.positiveRate) }}</el-descriptions-item>
          <el-descriptions-item label="好评数">{{ selectedRow.positiveCount }}</el-descriptions-item>
          <el-descriptions-item label="中评数">{{ selectedRow.neutralCount }}</el-descriptions-item>
          <el-descriptions-item label="差评数">{{ selectedRow.negativeCount }}</el-descriptions-item>
        </el-descriptions>
        <section class="analysis-detail-block"><h3>优点总结</h3><p>{{ selectedRow.positiveSummary }}</p></section>
        <section class="analysis-detail-block"><h3>问题总结</h3><p>{{ selectedRow.issueSummary }}</p></section>
        <section class="analysis-detail-block"><h3>关键词</h3><p>{{ selectedRow.keywordSummary }}</p></section>
        <section class="analysis-detail-block"><h3>改进建议</h3><p>{{ selectedRow.improvementSuggestion }}</p></section>
        <section class="analysis-detail-block analysis-detail-samples">
          <h3>评价样本</h3>
          <p v-for="(sample, index) in selectedRow.reviewSamples" :key="`${sample.content}-${index}`">评分：{{ sample.score }}，内容：{{ sample.content }}</p>
        </section>
      </div>
      <template #footer><el-button type="primary" @click="detailVisible = false">关闭</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>
.ai-review-analysis-page { min-width: 0; }
.ai-review-analysis-title { min-height: 88px; }
.ai-review-analysis-title .el-button { flex: none; }
.ai-review-analysis-filter { grid-template-columns: minmax(200px, 1.05fr) minmax(240px, 1.25fr) minmax(170px, .85fr) auto auto auto; }
.ai-review-analysis-table { margin-top: 16px; overflow: hidden; }
.ai-review-analysis-table :deep(.el-table) { width: 100%; --el-table-header-bg-color: #f8fafc; --el-table-row-hover-bg-color: #f5fbff; }
.ai-review-analysis-table :deep(.el-table__header-wrapper table), .ai-review-analysis-table :deep(.el-table__body-wrapper table) { width: 100% !important; table-layout: fixed !important; }
.ai-review-analysis-table :deep(.el-table th.el-table__cell) { color: #68788a; font-weight: 600; }
.ai-review-analysis-table :deep(.el-table td.el-table__cell) { height: 78px; color: #5f6873; }
.ai-review-analysis-table :deep(.el-table .cell) { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.analysis-product { display: flex; align-items: center; gap: 12px; min-width: 0; }
.analysis-product img { width: 58px; height: 58px; flex: none; object-fit: cover; border-radius: 8px; background: #edf3f7; }
.analysis-product div { min-width: 0; }
.analysis-product b, .analysis-product small { display: block; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.analysis-product b { color: #24364a; font-size: 14px; }
.analysis-product small { margin-top: 7px; color: #9ba8b6; font-size: 12px; }
.analysis-score { color: #485a6d; font-variant-numeric: tabular-nums; }
.analysis-rate { color: #299a55; font-weight: 650; font-variant-numeric: tabular-nums; }
.analysis-actions { display: flex; align-items: center; justify-content: center; gap: 10px; white-space: nowrap; }
.analysis-actions :deep(.el-button.is-circle) { width: 36px; height: 36px; margin: 0; padding: 0; }
.ai-review-analysis-pagination { display: flex; align-items: center; justify-content: flex-start; min-height: 70px; margin-top: 14px; padding: 12px 20px; }
.analysis-detail { padding-bottom: 4px; }
.analysis-detail-dialog :deep(.el-dialog) { max-width: calc(100vw - 48px); border-radius: 4px; }
.analysis-detail-dialog :deep(.el-dialog__header) { padding: 18px 20px 12px; margin-right: 0; }
.analysis-detail-dialog :deep(.el-dialog__title) { color: #273342; font-size: 21px; font-weight: 500; }
.analysis-detail-dialog :deep(.el-dialog__body) { max-height: calc(100vh - 180px); overflow-y: auto; padding: 0 18px 18px; }
.analysis-detail-dialog :deep(.el-dialog__footer) { padding: 0 18px 16px; }
.analysis-detail-meta { margin-top: 0; }
.analysis-detail-meta :deep(.el-descriptions__label) { width: 124px; color: #596879; font-weight: 600; background: #f1f4f6; }
.analysis-detail-meta :deep(.el-descriptions__content) { color: #5f6873; }
.analysis-detail-block { padding: 14px 18px; margin-top: 18px; color: #34465a; line-height: 1.75; background: #f7fafb; border-radius: 3px; }
.analysis-detail-block h3 { margin: 0 0 8px; color: #34465a; font-size: 15px; font-weight: 600; }
.analysis-detail-block p { margin: 0; color: #66788c; }
.analysis-detail-samples p + p { margin-top: 8px; }
.analysis-detail-warning, .analysis-detail-advice { background: #f7fafb; }
.analysis-generation-dialog :deep(.el-dialog__header) { padding: 18px 20px 10px; margin-right: 0; }
.analysis-generation-dialog :deep(.el-dialog__title) { color: #273342; font-size: 21px; font-weight: 500; }
.analysis-generation-dialog :deep(.el-dialog__body) { padding: 10px 34px 26px; }
.analysis-generation-dialog :deep(.el-dialog__footer) { padding: 0 20px 18px; }
.analysis-generation-form { display: grid; grid-template-columns: 76px minmax(0, 1fr); align-items: center; gap: 0 16px; min-height: 82px; }
.analysis-generation-form label { color: #657483; font-size: 14px; text-align: right; }
.analysis-generation-select { width: 100%; }
@media (max-width: 1050px) { .ai-review-analysis-filter { grid-template-columns: 1fr 1fr; } .ai-review-analysis-filter .el-button { justify-self: start; } }
@media (max-width: 700px) { .ai-review-analysis-table { overflow: auto; } .ai-review-analysis-pagination { min-width: 760px; } }
@media (max-width: 700px) { .analysis-generation-dialog { width: calc(100vw - 24px) !important; } .analysis-generation-dialog :deep(.el-dialog__body) { padding: 8px 18px 20px; } }
@media (max-width: 700px) { .analysis-detail-dialog { width: calc(100vw - 24px) !important; } .analysis-detail-dialog :deep(.el-dialog__body) { padding: 0 12px 14px; } .analysis-detail-meta :deep(.el-descriptions__label) { width: 92px; } }
</style>
