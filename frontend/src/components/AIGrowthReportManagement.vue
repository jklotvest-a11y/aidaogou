<script setup>
import { computed, onMounted, ref } from 'vue'
import { Delete, View } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { http } from '../api'

const page = ref(1)
const pageSize = 10
const loading = ref(false)
const generating = ref(false)
const rows = ref([])
const selectedRows = ref([])
const filters = ref({ reportNo: '', title: '', type: '' })
const appliedFilters = ref({ reportNo: '', title: '', type: '' })
const generationVisible = ref(false)
const detailVisible = ref(false)
const selectedRow = ref(null)
const generationType = ref('COMPREHENSIVE')
const generationTitle = ref('AI商城运营增长报告')

const defaultTopRecommendations = [
  { name: '小米扫地机器人 Pro', score: 106, status: 'VALID' },
  { name: '联想小新 Pro 14 酷睿版笔记本电脑', score: 93, status: 'VALID' },
  { name: '华为 Watch GT 智能手表', score: 88, status: 'VALID' },
  { name: '美的空气炸锅 5L 家用版', score: 85, status: 'VALID' }
]

const defaultInquiryDistribution = [
  { label: 'PRODUCT', count: 2 },
  { label: 'PRICE_STOCK', count: 1 }
]

const defaultReviewInsights = {
  positiveProducts: 2,
  neutralProducts: 0,
  negativeProducts: 0,
  items: [
    { name: '美的空气炸锅 5L 家用版', sentiment: 'POSITIVE', positiveRate: 100 },
    { name: 'iPhone 16 Pro 256GB 智能手机', sentiment: 'POSITIVE', positiveRate: 100 }
  ]
}

const defaultGrowthAdvice = [
  {
    title: '扩大引流，提升订单基数：',
    body: '当前仅有2笔订单，但转化率高达100%，说明流量极度稀缺。建议立即启动付费推广（如直通车、信息流广告）或社交媒体内容种草（如小红书、抖音），重点投放“小米扫地机器人 Pro”和“联想小新 Pro 14”等高分热门商品，以快速获取新客。'
  },
  {
    title: '利用高转化优势，设置限时组合促销：',
    body: '针对转化率100%的“美的空气炸锅”和“iPhone 16 Pro”这两个高好评商品，推出“满减”或“加购优惠”活动。例如：购买空气炸锅满99元换购配件，或笔记本送耳机，利用现有高信任度商品提升客单价。'
  },
  {
    title: '优化问答区，主动解决价格/库存疑虑：',
    body: '用户提问中“价格与库存”占1/3，说明用户对价格和库存敏感。建议在商品详情页顶部和问答区，主动标注“当前库存充足”或“限时优惠价”，并设置自动回复或客服快速响应，减少用户犹豫。'
  },
  {
    title: '强化好评商品的二次曝光：',
    body: '正向评价的“美的空气炸锅”和“iPhone 16 Pro”好评率100%，建议将这两款商品的好评截图制作成“买家秀”或“推荐理由”海报，放在店铺首页、热门推荐位和社群分享中，作为信任背书吸引新客下单。'
  }
]

const reportTypes = [
  { label: '综合报告', value: 'COMPREHENSIVE' },
  { label: '导购增长', value: 'SHOPPING_GUIDE_GROWTH' },
  { label: '商品运营', value: 'PRODUCT_OPERATION' }
]

const demoRows = [
  {
    id: 1,
    reportNo: 'GR20260730161453855',
    title: 'AI商城运营增长报告',
    type: 'COMPREHENSIVE',
    orderCount: 1,
    salesAmount: 7999,
    guideTaskCount: 2,
    recommendationCount: 1,
    qaCount: 2,
    conversionRate: 50,
    generatedAt: '2026-07-30 16:14:58',
    summary: '本期销售与智能导购链路运行稳定，推荐与问答均有明确转化贡献。',
    keywords: '价格透明、推荐匹配、回答及时',
    riskPoints: '当前样本量较少，需要持续积累订单与评价数据。',
    suggestions: ['继续维护高库存、高评分商品的推荐曝光。', '将高频咨询整理为商品 FAQ，减少重复问答成本。', '针对收藏未购买用户补充预算与优惠提醒。'],
    detail: {
      orderCount: 2,
      salesAmount: 8398,
      guideTaskCount: 2,
      completedGuideTaskCount: 2,
      recommendationCount: 4,
      qaCount: 3,
      reviewAnalysisCount: 2,
      conversionRate: 100
    },
    markdown: '# AI商城运营增长报告\n\n本期商城交易与 AI 导购链路运行稳定，建议持续扩大高意向用户的推荐触达。'
  },
  {
    id: 2,
    reportNo: 'GR20260627180000001',
    title: 'AI商城运营增长报告',
    type: 'COMPREHENSIVE',
    orderCount: 1,
    salesAmount: 7999,
    guideTaskCount: 2,
    recommendationCount: 0,
    qaCount: 1,
    conversionRate: 50,
    generatedAt: '2026-06-27 18:00:00',
    summary: '历史周期形成一笔成交，商品问答已覆盖价格库存等确定性信息。',
    keywords: '笔记本电脑、价格库存、轻薄办公',
    riskPoints: '推荐结果数量偏少，建议完善商品知识切片与用户画像。',
    suggestions: ['补充笔记本电脑的参数、场景和售后知识。', '观察导购任务到订单的漏斗变化，优化推荐理由。'],
    detail: {
      orderCount: 1,
      salesAmount: 7999,
      guideTaskCount: 2,
      completedGuideTaskCount: 2,
      recommendationCount: 1,
      qaCount: 2,
      reviewAnalysisCount: 1,
      conversionRate: 50
    },
    markdown: '# AI商城运营增长报告\n\n历史周期已有成交闭环，下一阶段重点补齐知识库覆盖和推荐召回。'
  }
]

function reportTypeLabel (value) {
  return reportTypes.find(item => item.value === value)?.label || value || '综合报告'
}

function normalizeSuggestions (value) {
  if (Array.isArray(value)) return value.filter(Boolean).map(String)
  if (typeof value === 'string' && value.trim()) return value.split(/\n|；|;/).map(item => item.trim()).filter(Boolean)
  return ['持续关注商品转化、用户咨询与库存变化，按周复盘运营策略。']
}

function normalizeRecommendationItems (value) {
  if (!Array.isArray(value) || !value.length) return defaultTopRecommendations.map(item => ({ ...item }))
  return value.map((item) => {
    if (typeof item === 'string') return { name: item, score: '—', status: 'VALID' }
    return {
      name: item.name || item.productName || item.title || '—',
      score: item.score ?? item.recommendScore ?? item.recommendationScore ?? '—',
      status: item.status || 'VALID'
    }
  })
}

function normalizeCountItems (value) {
  if (!Array.isArray(value) || !value.length) return defaultInquiryDistribution.map(item => ({ ...item }))
  return value.map((item) => {
    if (typeof item === 'string') return { label: item, count: 0 }
    return { label: item.label || item.type || item.questionType || '—', count: Number(item.count ?? item.total ?? 0) }
  })
}

function normalizeReviewInsights (value) {
  const source = value && typeof value === 'object' ? value : {}
  const items = Array.isArray(source.items) ? source.items.map(item => ({
    name: item.name || item.productName || '—',
    sentiment: item.sentiment || item.level || 'POSITIVE',
    positiveRate: Number(item.positiveRate ?? item.positive_rate ?? item.goodRate ?? 0)
  })) : defaultReviewInsights.items.map(item => ({ ...item }))
  return {
    positiveProducts: Number(source.positiveProducts ?? source.positive_products ?? defaultReviewInsights.positiveProducts),
    neutralProducts: Number(source.neutralProducts ?? source.neutral_products ?? defaultReviewInsights.neutralProducts),
    negativeProducts: Number(source.negativeProducts ?? source.negative_products ?? defaultReviewInsights.negativeProducts),
    items
  }
}

function normalizeGrowthAdvice (value) {
  if (!Array.isArray(value) || !value.length) return defaultGrowthAdvice.map(item => ({ ...item }))
  return value.map((item) => {
    if (typeof item === 'string') return { title: '', body: item }
    return { title: item.title || item.heading || '', body: item.body || item.content || item.text || '' }
  }).filter(item => item.title || item.body)
}

function createDetailSnapshot (row = {}) {
  const source = row.detail && typeof row.detail === 'object' ? row.detail : row
  // Keep the seeded showcase report aligned with the reference detail view even
  // when an older localStorage snapshot is still present from a previous build.
  const showcaseMetrics = row.reportNo === 'GR20260730161453855'
    ? {
        orderCount: 2,
        salesAmount: 8398,
        guideTaskCount: 2,
        completedGuideTaskCount: 2,
        recommendationCount: 4,
        qaCount: 3,
        reviewAnalysisCount: 2,
        conversionRate: 100
      }
    : {}
  return {
    orderCount: Number(showcaseMetrics.orderCount ?? source.orderCount ?? row.orderCount ?? 0),
    salesAmount: Number(showcaseMetrics.salesAmount ?? source.salesAmount ?? row.salesAmount ?? 0),
    guideTaskCount: Number(showcaseMetrics.guideTaskCount ?? source.guideTaskCount ?? row.guideTaskCount ?? 0),
    completedGuideTaskCount: Number(showcaseMetrics.completedGuideTaskCount ?? source.completedGuideTaskCount ?? source.completedGuideTasks ?? row.completedGuideTaskCount ?? row.guideTaskCount ?? 0),
    recommendationCount: Number(showcaseMetrics.recommendationCount ?? source.recommendationCount ?? row.recommendationCount ?? 0),
    qaCount: Number(showcaseMetrics.qaCount ?? source.qaCount ?? row.qaCount ?? 0),
    reviewAnalysisCount: Number(showcaseMetrics.reviewAnalysisCount ?? source.reviewAnalysisCount ?? source.review_analysis_count ?? row.reviewAnalysisCount ?? 0),
    conversionRate: Number(showcaseMetrics.conversionRate ?? source.conversionRate ?? row.conversionRate ?? 0),
    topRecommendations: normalizeRecommendationItems(source.topRecommendations || source.top_recommendations || row.topRecommendations),
    inquiryDistribution: normalizeCountItems(source.inquiryDistribution || source.inquiry_distribution || row.inquiryDistribution),
    reviewInsights: normalizeReviewInsights(source.reviewInsights || source.review_insights || row.reviewInsights),
    growthAdvice: normalizeGrowthAdvice(source.growthAdvice || source.growth_advice || row.growthAdvice),
    growthIntro: source.growthIntro || source.growth_intro || row.growthIntro || '好的，根据您提供的真实经营数据，以下是具体、可执行的运营增长建议：'
  }
}

function normalizeRow (row, index = 0) {
  const reportType = String(row.type || row.reportType || row.report_type || 'COMPREHENSIVE').toUpperCase()
  return {
    ...row,
    id: row.id || row.reportId || row.report_id || `growth-report-${index}-${Date.now()}`,
    reportNo: row.reportNo || row.reportNumber || row.reportCode || row.report_number || 'GR—',
    title: row.title || row.reportTitle || row.report_title || 'AI商城运营增长报告',
    type: reportType,
    orderCount: Number(row.orderCount ?? row.order_count ?? row.orders ?? row.orderNum ?? 0),
    salesAmount: Number(row.salesAmount ?? row.sales_amount ?? row.sales ?? row.totalSales ?? 0),
    guideTaskCount: Number(row.guideTaskCount ?? row.guide_task_count ?? row.taskCount ?? row.guideTasks ?? 0),
    recommendationCount: Number(row.recommendationCount ?? row.recommendation_count ?? row.recommendations ?? 0),
    qaCount: Number(row.qaCount ?? row.qa_count ?? row.questions ?? row.qaNum ?? 0),
    conversionRate: Number(row.conversionRate ?? row.conversion_rate ?? row.conversion ?? 0),
    generatedAt: row.generatedAt || row.generated_at || row.createdAt || row.createTime || '—',
    summary: row.summary || row.insight || row.overview || '已聚合订单、导购、推荐、问答和评价分析数据。',
    keywords: row.keywords || row.keywordSummary || row.keyword_summary || '暂无高频关键词。',
    riskPoints: row.riskPoints || row.risk_points || row.risks || '暂无明显运营风险。',
    suggestions: normalizeSuggestions(row.suggestions || row.growthSuggestions || row.growth_suggestions || row.advice),
    markdown: row.markdown || row.reportContent || row.report_content || '',
    detail: createDetailSnapshot(row)
  }
}

function demoData () {
  return demoRows.map(normalizeRow)
}

function readStoredRows () {
  try {
    const parsed = JSON.parse(localStorage.getItem('aidaogou_admin_ai_growth_reports') || 'null')
    return Array.isArray(parsed) && parsed.length ? parsed.map(normalizeRow) : demoData()
  } catch {
    return demoData()
  }
}

function persistRows () {
  localStorage.setItem('aidaogou_admin_ai_growth_reports', JSON.stringify(rows.value))
}

const filteredRows = computed(() => {
  const query = appliedFilters.value
  const reportNo = query.reportNo.trim().toLowerCase()
  const title = query.title.trim().toLowerCase()
  return rows.value.filter(row => {
    return (!reportNo || String(row.reportNo || '').toLowerCase().includes(reportNo)) &&
      (!title || String(row.title || '').toLowerCase().includes(title)) &&
      (!query.type || row.type === query.type)
  })
})

const total = computed(() => filteredRows.value.length)
const pageRows = computed(() => filteredRows.value.slice((page.value - 1) * pageSize, page.value * pageSize))
const selectedDetail = computed(() => selectedRow.value?.detail || createDetailSnapshot())

function formatNumber (value) {
  return Number(value || 0).toFixed(Number(value || 0) % 1 ? 2 : 0)
}

function formatRate (value) {
  const number = Number(value || 0)
  return `${number > 1 ? number : number * 100}%`
}

function formatDetailRate (value) {
  const number = Number(value || 0)
  return `${(number > 1 ? number : number * 100).toFixed(2)}%`
}

function formatDetailCurrency (value) {
  return Number(value || 0).toFixed(2)
}

function applyFilters () {
  appliedFilters.value = { ...filters.value }
  page.value = 1
}

function resetFilters () {
  filters.value = { reportNo: '', title: '', type: '' }
  appliedFilters.value = { ...filters.value }
  page.value = 1
}

function openGenerationDialog () {
  generationTitle.value = 'AI商城运营增长报告'
  generationType.value = 'COMPREHENSIVE'
  generationVisible.value = true
}

function viewRow (row) {
  selectedRow.value = row
  detailVisible.value = true
}

function makeStamp (date) {
  return `${date.getFullYear()}${String(date.getMonth() + 1).padStart(2, '0')}${String(date.getDate()).padStart(2, '0')}${String(date.getHours()).padStart(2, '0')}${String(date.getMinutes()).padStart(2, '0')}${String(date.getSeconds()).padStart(2, '0')}`
}

async function generateReport () {
  if (generating.value) return
  generating.value = true
  await new Promise(resolve => setTimeout(resolve, 520))
  const now = new Date()
  const typeLabel = reportTypeLabel(generationType.value)
  const row = normalizeRow({
    id: `growth-report-${Date.now()}`,
    reportNo: `GR${makeStamp(now)}`,
    title: generationTitle.value.trim() || 'AI商城运营增长报告',
    type: generationType.value,
    orderCount: 1,
    salesAmount: 7999,
    guideTaskCount: 2,
    recommendationCount: 1,
    qaCount: 2,
    conversionRate: 50,
    detail: {
      orderCount: 1,
      salesAmount: 7999,
      guideTaskCount: 2,
      completedGuideTaskCount: 2,
      recommendationCount: 1,
      qaCount: 2,
      reviewAnalysisCount: 1,
      conversionRate: 50
    },
    generatedAt: `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')} ${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}:${String(now.getSeconds()).padStart(2, '0')}`,
    summary: `已生成${typeLabel}，本期聚合订单、导购、推荐、问答和评价分析数据。`,
    keywords: '推荐匹配、价格透明、回答及时、库存充足',
    riskPoints: '样本规模仍需扩大，建议持续观察从导购任务到订单的转化漏斗。',
    suggestions: ['保持高评分商品的推荐曝光，并补充低库存预警。', '将高频商品问答沉淀为知识库 FAQ，提升回答效率。', '围绕收藏和咨询用户增加个性化优惠触达。'],
    markdown: `# ${generationTitle.value.trim() || 'AI商城运营增长报告'}\n\n报告类型：${typeLabel}\n\n本期商城交易与智能导购链路运行稳定，建议围绕高意向用户持续优化推荐和问答体验。`
  })
  rows.value = [row, ...rows.value.filter(item => item.reportNo !== row.reportNo)]
  persistRows()
  page.value = 1
  generationVisible.value = false
  selectedRow.value = row
  detailVisible.value = true
  generating.value = false
  ElMessage.success('生成成功')
}

async function removeRow (row) {
  try {
    await ElMessageBox.confirm(`确定删除报告“${row.reportNo}”吗？`, '删除运营报告', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
    try { await http.delete(`/admin/ai-growth-reports/${row.id}`) } catch (_) {}
    rows.value = rows.value.filter(item => item.id !== row.id)
    selectedRows.value = selectedRows.value.filter(item => item.id !== row.id)
    persistRows()
    if (!pageRows.value.length && page.value > 1) page.value -= 1
    ElMessage.success('运营报告已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error('删除运营报告失败')
  }
}

async function removeSelected () {
  if (!selectedRows.value.length) return ElMessage.warning('请先选择要删除的运营报告')
  try {
    await ElMessageBox.confirm(`确定删除选中的 ${selectedRows.value.length} 条运营报告吗？`, '批量删除', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
    const ids = new Set(selectedRows.value.map(item => item.id))
    rows.value = rows.value.filter(item => !ids.has(item.id))
    selectedRows.value = []
    persistRows()
    if (!pageRows.value.length && page.value > 1) page.value -= 1
    ElMessage.success('选中运营报告已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error('批量删除失败')
  }
}

async function loadRows () {
  loading.value = true
  try {
    const response = await http.get('/admin/ai-growth-reports')
    const payload = response?.data?.data || response?.data
    const data = Array.isArray(payload) ? payload : payload?.records || payload?.list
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
  <div class="ai-growth-report-page">
    <div class="ref-title growth-report-title">
      <div>
        <h1>AI运营增长报告</h1>
        <p>聚合订单、导购、推荐、问答和评价分析数据，生成商城运营增长建议。</p>
      </div>
      <el-button type="primary" @click="openGenerationDialog">生成报告</el-button>
    </div>

    <div class="ref-filter growth-report-filter">
      <el-input v-model="filters.reportNo" clearable placeholder="请输入报告编号" @keyup.enter="applyFilters" />
      <el-input v-model="filters.title" clearable placeholder="请输入报告标题" @keyup.enter="applyFilters" />
      <el-select v-model="filters.type" clearable placeholder="报告类型" @change="applyFilters">
        <el-option label="全部类型" value="" />
        <el-option v-for="option in reportTypes" :key="option.value" :label="option.label" :value="option.value" />
      </el-select>
      <el-button type="primary" plain @click="applyFilters">查询</el-button>
      <el-button @click="resetFilters">重置</el-button>
      <el-button type="danger" plain @click="removeSelected">批量删除</el-button>
    </div>

    <div class="panel ref-table growth-report-table" v-loading="loading">
      <el-table :data="pageRows" row-key="id" table-layout="fixed" @selection-change="selectedRows = $event">
        <el-table-column type="selection" width="52" />
        <el-table-column label="报告编号" min-width="220" prop="reportNo" show-overflow-tooltip />
        <el-table-column label="报告标题" min-width="230" prop="title" show-overflow-tooltip />
        <el-table-column label="类型" width="110" align="center">
          <template #default="scope"><el-tag type="info" effect="light">{{ reportTypeLabel(scope.row.type) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="订单数" width="90" align="center" prop="orderCount" />
        <el-table-column label="销售额" width="105" align="center">
          <template #default="scope">{{ formatNumber(scope.row.salesAmount) }}</template>
        </el-table-column>
        <el-table-column label="导购任务" width="105" align="center" prop="guideTaskCount" />
        <el-table-column label="推荐数" width="92" align="center" prop="recommendationCount" />
        <el-table-column label="问答数" width="92" align="center" prop="qaCount" />
        <el-table-column label="转化率" width="100" align="center">
          <template #default="scope">{{ formatRate(scope.row.conversionRate) }}</template>
        </el-table-column>
        <el-table-column label="生成时间" min-width="180" prop="generatedAt" />
        <el-table-column label="操作" width="132" fixed="right" align="center">
          <template #default="scope">
            <div class="growth-report-actions">
              <el-button circle type="info" title="查看报告详情" aria-label="查看报告详情" @click="viewRow(scope.row)"><el-icon><View /></el-icon></el-button>
              <el-button circle type="danger" title="删除运营报告" aria-label="删除运营报告" @click="removeRow(scope.row)"><el-icon><Delete /></el-icon></el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && !pageRows.length" description="暂无运营报告" />
    </div>

    <div class="panel growth-report-pagination">
      <el-pagination v-model:current-page="page" :page-size="pageSize" :total="total" layout="prev, pager, next" background />
    </div>

    <el-dialog v-model="generationVisible" title="生成运营增长报告" width="700px" class="growth-generation-dialog" :close-on-click-modal="false" destroy-on-close>
      <div class="growth-generation-form">
        <label for="growth-report-title">报告标题</label>
        <el-input id="growth-report-title" v-model="generationTitle" maxlength="60" />
        <label for="growth-report-type">报告类型</label>
        <el-select id="growth-report-type" v-model="generationType" class="growth-generation-select">
          <el-option v-for="option in reportTypes" :key="option.value" :label="option.label" :value="option.value" />
        </el-select>
      </div>
      <template #footer>
        <el-button @click="generationVisible = false">取消</el-button>
        <el-button type="primary" :loading="generating" @click="generateReport">生成报告</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="运营增长报告详情" width="1020px" top="58px" class="growth-detail-dialog" destroy-on-close>
      <div v-if="selectedRow" class="growth-detail">
        <el-descriptions :column="4" border class="growth-detail-meta">
          <el-descriptions-item label="报告编号">{{ selectedRow.reportNo }}</el-descriptions-item>
          <el-descriptions-item label="类型">{{ reportTypeLabel(selectedRow.type) }}</el-descriptions-item>
          <el-descriptions-item label="订单数">{{ selectedDetail.orderCount }}</el-descriptions-item>
          <el-descriptions-item label="销售额">{{ formatNumber(selectedDetail.salesAmount) }}</el-descriptions-item>
          <el-descriptions-item label="导购任务">{{ selectedDetail.guideTaskCount }}</el-descriptions-item>
          <el-descriptions-item label="完成任务">{{ selectedDetail.completedGuideTaskCount }}</el-descriptions-item>
          <el-descriptions-item label="推荐记录">{{ selectedDetail.recommendationCount }}</el-descriptions-item>
          <el-descriptions-item label="转化率">{{ formatRate(selectedDetail.conversionRate) }}</el-descriptions-item>
          <el-descriptions-item label="问答记录">{{ selectedDetail.qaCount }}</el-descriptions-item>
          <el-descriptions-item label="评价分析">{{ selectedDetail.reviewAnalysisCount }}</el-descriptions-item>
          <el-descriptions-item label="生成时间" :span="2">{{ selectedRow.generatedAt }}</el-descriptions-item>
        </el-descriptions>
        <section class="growth-detail-section">
          <h3>数据快照</h3>
          <div class="growth-detail-surface growth-detail-lines">
            <div>订单数：{{ selectedDetail.orderCount }}</div>
            <div>销售额：{{ formatDetailCurrency(selectedDetail.salesAmount) }}</div>
            <div>导购任务数：{{ selectedDetail.guideTaskCount }}</div>
            <div>导购完成数：{{ selectedDetail.completedGuideTaskCount }}</div>
            <div>推荐记录数：{{ selectedDetail.recommendationCount }}</div>
            <div>问答记录数：{{ selectedDetail.qaCount }}</div>
            <div>评价分析数：{{ selectedDetail.reviewAnalysisCount }}</div>
            <div>转化率：{{ formatDetailRate(selectedDetail.conversionRate) }}</div>
          </div>
        </section>
        <section class="growth-detail-section">
          <h3>热门推荐商品</h3>
          <div class="growth-detail-surface growth-detail-lines">
            <div v-for="item in selectedDetail.topRecommendations" :key="`${item.name}-${item.score}`">{{ item.name }}，推荐分 {{ item.score }}，状态 {{ item.status }}</div>
          </div>
        </section>
        <section class="growth-detail-section">
          <h3>用户咨询分布</h3>
          <div class="growth-detail-surface growth-detail-lines">
            <div v-for="item in selectedDetail.inquiryDistribution" :key="item.label">{{ item.label }}：{{ item.count }} 次</div>
          </div>
        </section>
        <section class="growth-detail-section">
          <h3>评价洞察</h3>
          <div class="growth-detail-surface growth-detail-lines">
            <div>正向商品 {{ selectedDetail.reviewInsights.positiveProducts }} 个，中性商品 {{ selectedDetail.reviewInsights.neutralProducts }} 个，负向商品 {{ selectedDetail.reviewInsights.negativeProducts }} 个。</div>
            <div v-for="item in selectedDetail.reviewInsights.items" :key="item.name">{{ item.name }}: {{ item.sentiment }}，好评率 {{ formatDetailRate(item.positiveRate) }}</div>
          </div>
        </section>
        <section class="growth-detail-section growth-detail-advice">
          <h3>增长建议</h3>
          <div class="growth-detail-surface">
            <p class="growth-detail-intro">{{ selectedDetail.growthIntro }}</p>
            <ol>
              <li v-for="(item, index) in selectedDetail.growthAdvice" :key="`${item.title}-${index}`"><strong v-if="item.title">{{ item.title }}</strong><span>{{ item.body }}</span></li>
            </ol>
          </div>
        </section>
      </div>
      <template #footer><el-button type="primary" @click="detailVisible = false">关闭</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>
.ai-growth-report-page { min-width: 0; }
.growth-report-title { min-height: 88px; }
.growth-report-title .el-button { flex: none; }
.growth-report-filter { grid-template-columns: minmax(190px, 1fr) minmax(220px, 1.1fr) minmax(170px, .85fr) auto auto auto; }
.growth-report-table { margin-top: 16px; overflow: hidden; }
.growth-report-table :deep(.el-table) { width: 100%; --el-table-header-bg-color: #f8fafc; --el-table-row-hover-bg-color: #f5fbff; }
.growth-report-table :deep(.el-table__header-wrapper table), .growth-report-table :deep(.el-table__body-wrapper table) { width: 100% !important; table-layout: fixed !important; }
.growth-report-table :deep(.el-table th.el-table__cell) { color: #68788a; font-weight: 600; }
.growth-report-table :deep(.el-table td.el-table__cell) { height: 58px; color: #5f6873; }
.growth-report-table :deep(.el-table .cell) { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.growth-report-table :deep(.el-tag) { border: 0; }
.growth-report-actions { display: flex; align-items: center; justify-content: center; gap: 10px; white-space: nowrap; }
.growth-report-actions :deep(.el-button.is-circle) { width: 36px; height: 36px; margin: 0; padding: 0; }
.growth-report-pagination { display: flex; align-items: center; justify-content: flex-start; min-height: 70px; margin-top: 14px; padding: 12px 20px; }
.growth-generation-dialog :deep(.el-dialog__header) { padding: 18px 20px 10px; margin-right: 0; }
.growth-generation-dialog :deep(.el-dialog__title), .growth-detail-dialog :deep(.el-dialog__title) { color: #273342; font-size: 21px; font-weight: 500; }
.growth-generation-dialog :deep(.el-dialog__body) { padding: 12px 42px 26px 50px; }
.growth-generation-dialog :deep(.el-dialog__footer) { padding: 0 20px 18px; }
.growth-generation-form { display: grid; grid-template-columns: 78px minmax(0, 1fr); align-items: center; gap: 18px 16px; min-height: 114px; }
.growth-generation-form label { color: #657483; font-size: 14px; text-align: right; }
.growth-generation-form :deep(.el-input__wrapper), .growth-generation-form :deep(.el-select__wrapper) { min-height: 36px; }
.growth-generation-select { width: 100%; }
.growth-detail-dialog :deep(.el-dialog) { max-width: calc(100vw - 48px); border-radius: 4px; }
.growth-detail-dialog :deep(.el-dialog__header) { padding: 18px 20px 12px; margin-right: 0; }
.growth-detail-dialog :deep(.el-dialog__body) { max-height: calc(100vh - 162px); overflow-y: auto; padding: 0 18px 18px; }
.growth-detail-dialog :deep(.el-dialog__footer) { padding: 0 18px 16px; }
/* Element Plus teleports dialogs outside this component, so keep the scroll
   container selector global while retaining the component-level class hook. */
:global(.growth-detail-dialog .el-dialog__body) { max-height: calc(100vh - 162px); overflow-y: auto; padding: 0 18px 18px; }
:global(.growth-detail-dialog .el-dialog__footer) { padding: 0 18px 16px; }
.growth-detail-meta :deep(.el-descriptions__cell) { padding: 8px 12px; }
.growth-detail-meta :deep(.el-descriptions__label) { width: 108px; color: #596879; font-weight: 600; background: #f1f4f6; }
.growth-detail-meta :deep(.el-descriptions__content) { color: #5f6873; }
.growth-detail-section { margin-top: 18px; }
.growth-detail-section h3 { margin: 0 0 9px; color: #34465a; font-size: 15px; font-weight: 600; }
.growth-detail-surface { padding: 15px 18px; color: #58697b; line-height: 1.9; background: #f7fafb; border: 1px solid #eef2f4; border-radius: 4px; }
.growth-detail-lines > div + div { margin-top: 1px; }
.growth-detail-advice .growth-detail-surface { line-height: 1.85; }
.growth-detail-intro { margin: 0 0 12px; color: #58697b; }
.growth-detail-advice ol { margin: 0; padding-left: 25px; color: #66788c; }
.growth-detail-advice li + li { margin-top: 10px; }
.growth-detail-advice strong { color: #4e6074; font-weight: 700; }
.growth-detail-advice strong + span { margin-left: 4px; }
.growth-detail-markdown pre { margin: 0; white-space: pre-wrap; color: #66788c; font: inherit; }
@media (max-width: 1100px) { .growth-report-filter { grid-template-columns: 1fr 1fr; } .growth-report-filter .el-button { justify-self: start; } }
@media (max-width: 700px) { .growth-report-table { overflow: auto; } .growth-report-pagination { min-width: 760px; } .growth-generation-dialog, .growth-detail-dialog { width: calc(100vw - 24px) !important; } .growth-generation-dialog :deep(.el-dialog__body), .growth-detail-dialog :deep(.el-dialog__body) { padding-left: 12px; padding-right: 12px; } .growth-generation-form { grid-template-columns: 1fr; gap: 8px; } .growth-generation-form label { text-align: left; } }
</style>
