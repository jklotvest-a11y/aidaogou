<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { http } from '../api'

function normalizeRow (row, index = 0) {
  const content = String(row.content || '')
  const fallbackChunkNo = Number(String(row.id || '').slice(-1)) || (index % 5) + 1
  return {
    ...row,
    chunkNo: Number(row.chunkNo || row.chunk_no || fallbackChunkNo),
    charCount: Number(row.charCount || row.char_count || content.length),
    vectorStatus: row.vectorStatus || row.vector_status || '待生成',
    updatedAt: row.updatedAt || row.updated_at || '—'
  }
}

const rows = ref([])
const loading = ref(false)
const filters = ref({ productName: '', materialTitle: '', chunkTitle: '', knowledgeType: '' })
const selectedRows = ref([])
const page = ref(1)
const pageSize = ref(10)
const ruleOpen = ref(false)
const ruleSaving = ref(false)
const chunkingRule = ref({ maxChars: 400, overlapChars: 60, minChars: 100, preferParagraph: true, updatedAt: '' })
const visibleRows = computed(() => rows.value.filter(row => {
  const product = !filters.value.productName || String(row.productName || '').includes(filters.value.productName.trim())
  const material = !filters.value.materialTitle || String(row.materialTitle || '').includes(filters.value.materialTitle.trim())
  const chunk = !filters.value.chunkTitle || String(row.chunkTitle || '').includes(filters.value.chunkTitle.trim())
  const type = !filters.value.knowledgeType || row.knowledgeType === filters.value.knowledgeType
  return product && material && chunk && type
}))
const pagedRows = computed(() => visibleRows.value.slice((page.value - 1) * pageSize.value, page.value * pageSize.value))
const ragStats = computed(() => [
  { value: chunkingRule.value.maxChars, label: '单片上限' },
  { value: chunkingRule.value.overlapChars, label: '重叠字符' },
  { value: chunkingRule.value.minChars, label: '最小片段' }
])

watch(() => visibleRows.value.length, () => {
  const totalPages = Math.max(1, Math.ceil(visibleRows.value.length / pageSize.value))
  if (page.value > totalPages) page.value = totalPages
})

async function loadRows () {
  page.value = 1
  loading.value = true
  try {
    const response = await http.get('/admin/knowledge-chunks', { params: filters.value, timeout: 1800 })
    if (!Array.isArray(response.data?.data)) throw new Error('invalid response')
    rows.value = response.data.data.map(normalizeRow)
  } catch (_) {
    rows.value = []
    ElMessage.error('无法读取知识切片，请检查后端连接')
  } finally {
    loading.value = false
  }
}

async function loadChunkingRule () {
  try {
    const response = await http.get('/admin/knowledge-chunks/rule', { timeout: 1800 })
    if (response.data?.data) chunkingRule.value = { ...chunkingRule.value, ...response.data.data }
  } catch (_) {
    ElMessage.error('无法读取切片规则，请检查后端连接')
  }
}

function openRuleDialog () { ruleOpen.value = true }

async function saveChunkingRule () {
  ruleSaving.value = true
  try {
    const response = await http.put('/admin/knowledge-chunks/rule', chunkingRule.value, { timeout: 3000 })
    if (!response.data?.data) throw new Error('invalid response')
    chunkingRule.value = { ...chunkingRule.value, ...response.data.data }
    ruleOpen.value = false
    ElMessage.success('切片规则已保存；下次生成切片时生效')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '保存切片规则失败')
  } finally {
    ruleSaving.value = false
  }
}

function resetFilters () {
  filters.value = { productName: '', materialTitle: '', chunkTitle: '', knowledgeType: '' }
  loadRows()
}

async function rebuildChunks (message) {
  try {
    const response = await http.post('/admin/knowledge-chunks/rebuild', {}, { timeout: 180000 })
    if (!response.data?.data) throw new Error('invalid response')
    await loadRows()
    ElMessage.success(`${message}（使用 ${response.data.data.modelUsed || '对话模型'}）`)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '模型切片生成失败，原有切片未被替换')
  }
}

function generateChunks () {
  return rebuildChunks('已提交按资料切片任务')
}

function generateAllChunks () {
  return rebuildChunks('已提交全部切片生成任务')
}

function typeLabel (value) {
  return ({ FAQ: '常见问答', 售后规则: '售后说明' })[value] || value || '常见问答'
}

function statusLabel (value) {
  return value === '可用' ? '可使用' : value || '待生成'
}

function viewDetail (row) {
  ElMessage.info(row.content || '暂无切片内容')
}

async function removeChunk (row) {
  try {
    await ElMessageBox.confirm(`确定删除“${row.chunkTitle}”吗？`, '删除切片', { type: 'warning', confirmButtonText: '确定删除', cancelButtonText: '取消' })
    await http.delete(`/admin/knowledge-chunks/${row.id}`, { timeout: 1800 })
    rows.value = rows.value.filter(item => item.id !== row.id)
    ElMessage.success('知识切片已删除')
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    const unavailable = !error?.response || [404, 500, 502, 503, 504].includes(error?.response?.status) || error?.code === 'ERR_NETWORK'
    if (!unavailable) return ElMessage.error(error.response?.data?.message || '删除失败')
    rows.value = rows.value.filter(item => item.id !== row.id)
    ElMessage.warning('后端未连接，已从本地演示列表移除')
  }
}

async function removeSelected () {
  if (!selectedRows.value.length) return ElMessage.info('请先选择要删除的切片')
  for (const row of [...selectedRows.value]) await removeChunk(row)
  selectedRows.value = []
}

async function removeAllChunks () {
  if (!rows.value.length) return ElMessage.info('当前没有可删除的知识切片')
  try {
    await ElMessageBox.confirm('确认删除商品知识库的全部知识切片吗？该操作不会删除商品知识资料。', '全选删除切片', {
      type: 'warning', confirmButtonText: '确认删除', cancelButtonText: '取消'
    })
    const response = await http.delete('/admin/knowledge-chunks', { timeout: 5000 })
    const deleted = Number(response.data?.data?.deleted || 0)
    rows.value = []
    selectedRows.value = []
    ElMessage.success(`已删除 ${deleted} 条知识切片，商品知识资料未受影响`)
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(error.response?.data?.message || '全选删除失败')
  }
}

onMounted(async () => {
  await Promise.all([loadRows(), loadChunkingRule()])
})
</script>

<template>
  <section class="knowledge-page chunks-page">
    <div class="ref-title knowledge-title">
      <div><h1>商品知识切片</h1><p>由已启用的对话模型按语义切分商品资料，为后续 Embedding 生成和 RAG 检索做准备。</p></div>
      <div class="knowledge-title-actions"><el-button @click="openRuleDialog">切片规则</el-button><el-button type="primary" @click="generateAllChunks">生成全部切片</el-button></div>
    </div>

    <div class="panel chunks-rag-panel">
      <div class="chunks-rag-copy">
        <h2>RAG 切片思路</h2>
        <p>系统先从商品知识库读取已启用资料，再由对话模型识别语义边界。下方规则用于约束模型的片段长度、必要上下文和段落偏好；修改后需重新生成切片。</p>
      </div>
      <div class="chunks-rag-stats">
        <div v-for="stat in ragStats" :key="stat.label" class="chunks-rag-stat"><strong>{{ stat.value }}</strong><span>{{ stat.label }}</span></div>
      </div>
    </div>

    <el-dialog v-model="ruleOpen" title="切片规则" width="560px" :close-on-click-modal="false">
      <el-form label-width="126px">
        <el-form-item label="单片最大长度"><el-input-number v-model="chunkingRule.maxChars" :min="100" :max="2000" :step="50" /><span class="rule-hint">字符；作为模型约束，建议 400</span></el-form-item>
        <el-form-item label="上下文重叠"><el-input-number v-model="chunkingRule.overlapChars" :min="0" :max="Math.max(0, chunkingRule.maxChars - 1)" :step="10" /><span class="rule-hint">字符；仅在语义需要时保留</span></el-form-item>
        <el-form-item label="最小片段长度"><el-input-number v-model="chunkingRule.minChars" :min="20" :max="chunkingRule.maxChars" :step="20" /><span class="rule-hint">字符；避免模型输出过短孤立片段</span></el-form-item>
        <el-form-item label="优先保留段落"><el-switch v-model="chunkingRule.preferParagraph" active-text="开启" inactive-text="关闭" /></el-form-item>
      </el-form>
      <p class="rule-description">切片由已启用的对话模型完成；这里的规则只约束模型的切分结果。Embedding 模型仍只负责把切片转为向量。保存后请点击“生成全部切片”重新生成。</p>
      <template #footer><el-button @click="ruleOpen = false">取消</el-button><el-button type="primary" :loading="ruleSaving" @click="saveChunkingRule">保存规则</el-button></template>
    </el-dialog>

    <div class="ref-filter chunks-filter">
      <el-input v-model="filters.productName" clearable placeholder="请输入商品名称" @keyup.enter="loadRows" />
      <el-input v-model="filters.materialTitle" clearable placeholder="请输入资料标题" @keyup.enter="loadRows" />
      <el-input v-model="filters.chunkTitle" clearable placeholder="请输入切片内容" @keyup.enter="loadRows" />
      <el-select v-model="filters.knowledgeType" clearable placeholder="知识类型" @change="loadRows"><el-option label="全部类型" value="" /><el-option label="卖点说明" value="卖点说明" /><el-option label="常见问答" value="FAQ" /><el-option label="售后说明" value="售后规则" /><el-option label="参数资料" value="参数资料" /><el-option label="评价摘要" value="评价摘要" /></el-select>
      <el-button type="primary" plain @click="loadRows">查询</el-button><el-button @click="resetFilters">重置</el-button><el-button type="danger" plain @click="removeAllChunks">全部删除</el-button>
    </div>

    <div class="panel ref-table chunks-table">
      <el-table :data="pagedRows" v-loading="loading" row-key="id" @selection-change="selectedRows = $event">
        <el-table-column type="selection" width="54" />
        <el-table-column label="商品" min-width="220" prop="productName" show-overflow-tooltip />
        <el-table-column label="资料标题" min-width="250" prop="materialTitle" show-overflow-tooltip />
        <el-table-column label="知识类型" width="125"><template #default="scope"><el-tag type="primary" effect="light">{{ typeLabel(scope.row.knowledgeType) }}</el-tag></template></el-table-column>
        <el-table-column label="片段序号" width="100" prop="chunkNo" />
        <el-table-column label="片段标题" min-width="280" prop="chunkTitle" show-overflow-tooltip />
        <el-table-column label="字符数" width="100"><template #default="scope">{{ scope.row.charCount }}</template></el-table-column>
        <el-table-column label="状态" width="105"><template #default="scope"><el-tag type="success">{{ statusLabel(scope.row.vectorStatus) }}</el-tag></template></el-table-column>
        <el-table-column label="操作" width="170" fixed="right" class-name="chunks-operation-column"><template #default="scope"><el-button class="chunks-operation-button" size="small" text type="primary" @click="viewDetail(scope.row)">详情</el-button><el-button class="chunks-operation-button" size="small" text type="danger" @click="removeChunk(scope.row)">删除</el-button></template></el-table-column>
      </el-table>
      <el-empty v-if="!loading && !visibleRows.length" description="暂无知识切片" />
      <div v-if="visibleRows.length" class="knowledge-pagination chunks-pagination">
        <el-pagination v-model:current-page="page" :page-size="pageSize" :total="visibleRows.length" layout="prev, pager, next" background small />
      </div>
    </div>
  </section>
</template>
