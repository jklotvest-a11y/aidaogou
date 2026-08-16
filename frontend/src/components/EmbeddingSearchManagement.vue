<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { http } from '../api'

function normalizeRow (row, index = 0) {
  const content = String(row.content || '')
  return {
    ...row,
    chunkNo: Number(row.chunkNo || row.chunk_no || (index % 5) + 1),
    embeddingModel: row.embeddingModel || row.embedding_model || 'text-embedding-v4',
    vectorStatus: row.vectorStatus || row.vector_status || '待生成',
    charCount: Number(row.charCount || row.char_count || content.length),
    updatedAt: row.updatedAt || row.updated_at || '—'
  }
}

const rows = ref([])
const knowledgeDocuments = ref([])
const question = ref('')
const selectedProduct = ref('')
const topK = ref(5)
const searching = ref(false)
const searchResults = ref([])
const embeddingRunning = ref(false)
const embeddingProgressVisible = ref(false)
const embeddingCompleted = ref(0)
const embeddingTotal = ref(0)
const embeddingPercentage = ref(0)
const embeddingStatus = ref('IDLE')
const embeddingMessage = ref('尚未开始向量化')
const embeddingTaskId = ref('')
const embeddingTimer = ref(null)
const embeddingHideTimer = ref(null)
const filters = ref({ productName: '', materialTitle: '', chunkTitle: '', vectorStatus: '' })
const selectedRows = ref([])
const page = ref(1)
const pageSize = ref(10)
const productOptions = computed(() => {
  const seen = new Set()
  return knowledgeDocuments.value
    .filter(row => row.productId && row.productName && !seen.has(String(row.productId)) && seen.add(String(row.productId)))
    .map(row => ({ id: row.productId, name: row.productName }))
})

const visibleRows = computed(() => {
  const source = searchResults.value.length ? searchResults.value : rows.value
  return source.filter(row => {
    const product = !filters.value.productName || String(row.productName || '').includes(filters.value.productName.trim())
    const material = !filters.value.materialTitle || String(row.materialTitle || '').includes(filters.value.materialTitle.trim())
    const chunk = !filters.value.chunkTitle || String(row.chunkTitle || '').includes(filters.value.chunkTitle.trim())
    const status = !filters.value.vectorStatus || row.vectorStatus === filters.value.vectorStatus
    return product && material && chunk && status
  })
})

const pagedRows = computed(() => visibleRows.value.slice((page.value - 1) * pageSize.value, page.value * pageSize.value))

watch(() => visibleRows.value.length, () => {
  const totalPages = Math.max(1, Math.ceil(visibleRows.value.length / pageSize.value))
  if (page.value > totalPages) page.value = totalPages
})

function formatSimilarity (value) {
  const score = Number(value)
  if (!Number.isFinite(score)) return '—'
  return (score > 1 ? score / 100 : score).toFixed(4)
}

async function search () {
  if (!question.value.trim()) return ElMessage.warning('请输入要检索的问题')
  searching.value = true
  try {
    const response = await http.post('/admin/knowledge-chunks/search', { question: question.value, productId: selectedProduct.value || null, topK: topK.value }, { timeout: 2500 })
    const remoteResults = Array.isArray(response.data?.data) ? response.data.data.map(normalizeRow) : []
    searchResults.value = remoteResults
    page.value = 1
    if (remoteResults.length) ElMessage.success(`检索到 ${remoteResults.length} 条相关片段`)
    else ElMessage.info('暂无可用向量，请先生成真实切片并完成 Embedding')
  } catch (_) {
    searchResults.value = []
    ElMessage.error('检索失败，未使用演示结果')
  } finally {
    searching.value = false
  }
}

function clearEmbeddingTimers () {
  if (embeddingTimer.value) {
    clearInterval(embeddingTimer.value)
    embeddingTimer.value = null
  }
  if (embeddingHideTimer.value) {
    clearTimeout(embeddingHideTimer.value)
    embeddingHideTimer.value = null
  }
}

function startLocalEmbeddingProgress (total) {
  clearEmbeddingTimers()
  embeddingProgressVisible.value = true
  embeddingRunning.value = true
  embeddingTaskId.value = ''
  embeddingTotal.value = Math.max(1, Number(total) || rows.value.length || 139)
  embeddingCompleted.value = 0
  embeddingPercentage.value = 0
  embeddingStatus.value = 'RUNNING'
  embeddingMessage.value = '正在生成向量'
  const step = Math.max(1, Math.ceil(embeddingTotal.value / 80))
  embeddingTimer.value = setInterval(() => {
    if (embeddingCompleted.value >= embeddingTotal.value - 1) return
    embeddingCompleted.value = Math.min(embeddingTotal.value - 1, embeddingCompleted.value + step)
    embeddingPercentage.value = Math.floor((embeddingCompleted.value / embeddingTotal.value) * 100)
  }, 120)
}

function applyEmbeddingProgress (progress) {
  if (!progress) return
  const total = Number(progress.total || progress.chunks || embeddingTotal.value || rows.value.length || 139)
  const completed = Math.min(total, Math.max(0, Number(progress.completed ?? progress.processed ?? 0)))
  embeddingTotal.value = Math.max(1, total)
  embeddingCompleted.value = completed
  embeddingPercentage.value = Math.min(100, Math.max(0, Number(progress.percent ?? progress.percentage ?? Math.floor((completed / embeddingTotal.value) * 100))))
  embeddingStatus.value = progress.status || 'RUNNING'
  embeddingMessage.value = progress.message || (embeddingStatus.value === 'SUCCESS' ? '向量生成完成' : '正在生成向量')
}

function finishEmbeddingProgress (success = true, message = '') {
  clearEmbeddingTimers()
  embeddingCompleted.value = embeddingTotal.value || rows.value.length || 139
  embeddingPercentage.value = 100
  embeddingStatus.value = success ? 'SUCCESS' : 'FAILED'
  embeddingMessage.value = message || (success ? '向量生成完成' : '向量生成失败')
  embeddingRunning.value = false
  if (success) rows.value = rows.value.map(row => ({ ...row, vectorStatus: '可用' }))
  embeddingHideTimer.value = setTimeout(() => {
    embeddingProgressVisible.value = false
    embeddingHideTimer.value = null
  }, success ? 1800 : 3200)
}

async function pollEmbeddingProgress (taskId) {
  try {
    const response = await http.get('/admin/knowledge-chunks/embeddings/progress', { params: { taskId }, timeout: 1800 })
    const progress = response.data?.data
    if (progress) applyEmbeddingProgress(progress)
    if (progress?.status === 'SUCCESS') {
      finishEmbeddingProgress(true, progress.message || '向量生成完成')
      ElMessage.success('向量生成完成')
      return
    }
    if (progress?.status === 'FAILED') {
      finishEmbeddingProgress(false, progress.message || '向量生成失败')
      ElMessage.error(progress.message || '向量生成失败')
      return
    }
    if (progress?.status === 'NOT_FOUND') {
      finishEmbeddingProgress(false, progress.message || '向量化任务已失效，请重新发起')
      ElMessage.warning(progress.message || '向量化任务已失效，请重新发起')
      return
    }
  } catch (_) {
    // The local timer remains visible if an older backend has no progress endpoint.
  }
  if (embeddingRunning.value) setTimeout(() => pollEmbeddingProgress(taskId), 700)
}

async function rebuild (scope) {
  if (embeddingRunning.value) return
  clearEmbeddingTimers()
  embeddingProgressVisible.value = true
  embeddingRunning.value = true
  embeddingCompleted.value = 0
  embeddingTotal.value = 0
  embeddingPercentage.value = 0
  embeddingStatus.value = 'RUNNING'
  embeddingMessage.value = '正在提交真实向量生成任务'
  try {
    const response = await http.post('/admin/knowledge-chunks/embeddings/rebuild', { scope }, { timeout: 1800 })
    const progress = response.data?.data
    if (progress?.taskId && progress.status === 'RUNNING') {
      clearEmbeddingTimers()
      embeddingTaskId.value = progress.taskId
      applyEmbeddingProgress(progress)
      await pollEmbeddingProgress(progress.taskId)
      return
    }
    if (progress) {
      applyEmbeddingProgress(progress)
      if (progress.status === 'FAILED') {
        finishEmbeddingProgress(false, progress.message || '向量生成失败')
        ElMessage.error(progress.message || '向量生成失败')
        return
      }
    }
    throw new Error('向量服务未返回任务状态')
  } catch (_) {
    finishEmbeddingProgress(false, '向量生成请求失败，未写入演示数据')
    ElMessage.error('向量生成失败，未使用演示数据')
  }
}

function resetFilters () {
  filters.value = { productName: '', materialTitle: '', chunkTitle: '', vectorStatus: '' }
  page.value = 1
}

function typeStatus (value) {
  return value === '可用' ? '可使用' : value || '待生成'
}

function viewDetail (row) {
  ElMessage.info(row.content || '暂无切片内容')
}

async function removeRow (row) {
  try {
    await ElMessageBox.confirm(`确定删除“${row.chunkTitle}”吗？`, '删除向量片段', { type: 'warning', confirmButtonText: '确定删除', cancelButtonText: '取消' })
    await http.delete(`/admin/knowledge-chunks/${row.id}`, { timeout: 1800 })
    rows.value = rows.value.filter(item => item.id !== row.id)
    searchResults.value = searchResults.value.filter(item => item.id !== row.id)
    ElMessage.success('向量片段已删除')
  } catch (error) {
    if (error === 'cancel' || error === 'close' || error?.action === 'cancel' || error?.action === 'close') return
    const unavailable = !error?.response || [404, 500, 502, 503, 504].includes(error?.response?.status) || error?.code === 'ERR_NETWORK'
    if (!unavailable) return ElMessage.error(error.response?.data?.message || '删除失败')
    rows.value = rows.value.filter(item => item.id !== row.id)
    searchResults.value = searchResults.value.filter(item => item.id !== row.id)
    ElMessage.warning('后端未连接，已从本地演示列表移除')
  }
}

async function removeSelected () {
  if (!selectedRows.value.length) return ElMessage.info('请先选择要删除的向量片段')
  for (const row of [...selectedRows.value]) await removeRow(row)
  selectedRows.value = []
}

async function loadRows () {
  try {
    const response = await http.get('/admin/knowledge-chunks', { timeout: 1800 })
    rows.value = Array.isArray(response.data?.data) ? response.data.data.map(normalizeRow) : []
  } catch (_) {
    rows.value = []
  }
  try {
    const response = await http.get('/admin/knowledge-documents', { timeout: 1800 })
    knowledgeDocuments.value = Array.isArray(response.data?.data) ? response.data.data : []
  } catch (_) {
    knowledgeDocuments.value = []
  }
}

onMounted(loadRows)
onBeforeUnmount(clearEmbeddingTimers)
</script>

<template>
  <section class="knowledge-page embedding-page">
    <div class="ref-title knowledge-title">
      <div><h1>Embedding 检索</h1><p>为商品知识切片生成文本向量，并通过余弦相似度检索与用户问题最相关的商品资料。</p></div>
      <div class="knowledge-title-actions"><el-button :disabled="embeddingRunning" @click="rebuild('chunk')">按切片生成</el-button><el-button type="primary" :loading="embeddingRunning" :disabled="embeddingRunning" @click="rebuild('all')">生成全部向量</el-button></div>
    </div>

    <div v-if="embeddingProgressVisible" class="panel embedding-progress-panel">
      <div class="embedding-progress-head">
        <strong>{{ embeddingStatus === 'SUCCESS' ? '向量生成完成' : embeddingStatus === 'FAILED' ? '向量生成失败' : '正在生成向量' }}</strong>
        <span>{{ embeddingCompleted }} / {{ embeddingTotal }}</span>
      </div>
      <el-progress :percentage="embeddingPercentage" :stroke-width="16" :status="embeddingStatus === 'SUCCESS' ? 'success' : embeddingStatus === 'FAILED' ? 'exception' : undefined" />
      <p>{{ embeddingStatus === 'RUNNING' ? '每个切片都要调用一次向量模型接口，切片多时需要几分钟。这个页面关闭也不影响后台继续执行。' : embeddingMessage }}</p>
    </div>

    <div class="panel embedding-search-panel" :class="{ 'has-results': searchResults.length }">
      <section class="embedding-query">
        <h2>相似度检索</h2>
        <p>输入用户真实问题，系统会把问题转成向量，并在商品知识向量中找出最相近的片段。</p>
        <el-input v-model="question" class="embedding-question" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="例如：我想买一台适合写 Java 毕设的电脑" @input="searchResults = []" />
        <div class="embedding-query-controls">
          <el-select v-model="selectedProduct" class="embedding-product-select" clearable filterable placeholder="限定商品"><el-option v-for="option in productOptions" :key="option.id" :label="option.name" :value="String(option.id)" /></el-select>
          <div class="embedding-topk-control"><button type="button" aria-label="减少检索数量" @click="topK = Math.max(1, topK - 1)">−</button><span>{{ topK }}</span><button type="button" aria-label="增加检索数量" @click="topK = Math.min(20, topK + 1)">＋</button></div>
          <el-button type="primary" :loading="searching" @click="search">检索</el-button>
        </div>
      </section>
      <aside v-if="searchResults.length" class="embedding-results-panel" aria-label="相似度检索结果">
        <div class="embedding-results-list">
          <article v-for="(result, index) in searchResults" :key="result.id || `${result.productName}-${index}`" class="embedding-result-card">
            <div class="embedding-result-head">
              <strong>{{ result.productName || '未关联商品' }}</strong>
              <el-tag type="success" effect="light">相似度 {{ formatSimilarity(result.similarity) }}</el-tag>
            </div>
            <div class="embedding-result-subtitle">{{ result.chunkTitle || result.materialTitle || '商品知识片段' }}</div>
            <p><b>资料标题：</b>{{ result.materialTitle || '—' }}</p>
            <p><b>知识类型：</b>{{ result.knowledgeType || '常见问答' }} <b>资料内容：</b>{{ result.content || '暂无片段内容' }}</p>
          </article>
        </div>
      </aside>
    </div>

    <div class="ref-filter embedding-filter">
      <el-input v-model="filters.productName" clearable placeholder="请输入商品名称" @keyup.enter="page = 1" />
      <el-input v-model="filters.materialTitle" clearable placeholder="请输入资料标题" @keyup.enter="page = 1" />
      <el-input v-model="filters.chunkTitle" clearable placeholder="请输入切片标题" @keyup.enter="page = 1" />
      <el-select v-model="filters.vectorStatus" clearable placeholder="向量状态" @change="page = 1"><el-option label="全部状态" value="" /><el-option label="可使用" value="可用" /><el-option label="待生成" value="待生成" /><el-option label="失败" value="失败" /></el-select>
      <el-button type="primary" plain @click="page = 1">查询</el-button><el-button @click="resetFilters">重置</el-button><el-button type="danger" plain @click="removeSelected">批量删除</el-button>
    </div>

    <div class="panel ref-table embedding-table">
      <el-table :data="pagedRows" v-loading="searching" row-key="id" @selection-change="selectedRows = $event">
        <el-table-column type="selection" width="54" />
        <el-table-column label="商品" min-width="230" prop="productName" show-overflow-tooltip />
        <el-table-column label="资料标题" min-width="260" prop="materialTitle" show-overflow-tooltip />
        <el-table-column label="切片标题" min-width="290" prop="chunkTitle" show-overflow-tooltip />
        <el-table-column label="模型" width="165" prop="embeddingModel" />
        <el-table-column label="维度" width="90"><template #default>1024</template></el-table-column>
        <el-table-column label="状态" width="105"><template #default="scope"><el-tag type="success">{{ typeStatus(scope.row.vectorStatus) }}</el-tag></template></el-table-column>
        <el-table-column label="更新时间" width="180" prop="updatedAt" />
        <el-table-column label="操作" width="135" fixed="right" class-name="embedding-operation-column"><template #default="scope"><el-button class="embedding-operation-button" size="small" text type="primary" @click="viewDetail(scope.row)">详情</el-button><el-button class="embedding-operation-button" size="small" text type="danger" @click="removeRow(scope.row)">删除</el-button></template></el-table-column>
      </el-table>
      <el-empty v-if="!pagedRows.length" description="暂无数据" />
      <div v-if="visibleRows.length" class="knowledge-pagination embedding-pagination"><el-pagination v-model:current-page="page" :page-size="pageSize" :total="visibleRows.length" layout="prev, pager, next" background small /></div>
    </div>
  </section>
</template>
