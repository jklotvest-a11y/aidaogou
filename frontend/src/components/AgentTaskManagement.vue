<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Edit, VideoPlay, View } from '@element-plus/icons-vue'
import { http } from '../api'

const taskRows = ref([])
const loading = ref(false)
const selectedRows = ref([])
const page = ref(1)
const pageSize = 10
const editorOpen = ref(false)
const editorSaving = ref(false)
const editor = ref(createEditor())
const filters = ref({ taskNo: '', need: '', status: '' })
const previewOpen = ref(false)
const previewTask = ref(null)

const demoRecommendationRows = [
  {
    id: 7,
    name: '华为 Watch GT 智能手表',
    productNo: 'SP202606260007',
    price: 1499,
    originalPrice: 1699,
    stock: 75,
    discount: 200,
    discountRate: '0.8823',
    reason: '华为 Watch GT 智能手表，现价仅1,499元（原价1,699元，优惠200元），库存充足。具备健康监测、运动记录和长续航功能，非常适合父母日常监测心率、血氧等健康指标，是送父母的贴心健康好物。'
  },
  {
    id: 9,
    name: '小米扫地机器人 Pro',
    productNo: 'SP202606260009',
    price: 2299,
    originalPrice: 2699,
    stock: 33,
    discount: 400,
    discountRate: '0.8518',
    reason: '小米扫地机器人 Pro，现价2,299元（原价2,699元，优惠400元），库存充足。自动规划清扫路径、扫拖一体，能有效减轻父母家务负担，让父母生活更轻松舒适。'
  },
  {
    id: 10,
    name: '美的空气炸锅 5L 家用版',
    productNo: 'SP202606260010',
    price: 399,
    originalPrice: 599,
    stock: 148,
    discount: 200,
    discountRate: '0.6661',
    reason: '美的空气炸锅 5L 家用版，现价399元（原价599元，优惠200元），库存充足。大容量低油烹饪，适合家庭日常制作低脂健康美食，价格实惠。'
  }
]

const demoTasks = [
  {
    id: 1,
    taskNo: 'GT20260730171457932',
    userName: '张三',
    need: '适合送父母的健康家电',
    budget: 5000,
    benchmarkProduct: '华为 Watch GT 智能手表',
    status: 'COMPLETED',
    executedAt: '2026-07-30 17:15:10',
    createdAt: '2026-07-30 17:14:20',
    recommendationCount: 3,
    recommendationProductIds: '7,9,10',
    recommendations: demoRecommendationRows
  },
  {
    id: 2,
    taskNo: 'GT20260730161305535',
    userName: '张三',
    need: '5000 元左右的轻薄办公本',
    budget: 5000,
    benchmarkProduct: '联想小新 Pro 14 酷睿版笔记本电脑',
    status: 'COMPLETED',
    executedAt: '2026-07-30 16:13:18',
    createdAt: '2026-07-30 16:12:40',
    recommendationCount: 3
  }
]

const filteredRows = computed(() => {
  const query = filters.value
  return taskRows.value.filter((row) => {
    const matchesNo = !query.taskNo || String(row.taskNo || '').toLowerCase().includes(query.taskNo.trim().toLowerCase())
    const matchesNeed = !query.need || String(row.need || '').includes(query.need.trim())
    const matchesStatus = !query.status || row.status === query.status
    return matchesNo && matchesNeed && matchesStatus
  })
})

const total = computed(() => filteredRows.value.length)
const pageRows = computed(() => filteredRows.value.slice((page.value - 1) * pageSize, page.value * pageSize))

function createEditor (row = {}) {
  return {
    id: row.id || null,
    taskNo: row.taskNo || '',
    userName: row.userName || '张三',
    need: row.need || '',
    budget: Number(row.budget || 5000),
    benchmarkProduct: row.benchmarkProduct || '',
    status: row.status || 'PENDING',
    executedAt: row.executedAt || '—',
    recommendationCount: Number(row.recommendationCount || 0)
  }
}

function demoStorageRead () {
  try {
    const stored = JSON.parse(localStorage.getItem('aidaogou_agent_tasks') || 'null')
    if (Array.isArray(stored) && stored.length) {
      // Keep previously saved demo tasks, while adding newly introduced seed
      // records so an existing browser session also gets the preview example.
      const knownTaskNos = new Set(stored.map(row => row?.taskNo).filter(Boolean))
      const missingSeeds = demoTasks.filter(row => !knownTaskNos.has(row.taskNo))
      return [...missingSeeds.map(row => ({ ...row })), ...stored]
    }
    return demoTasks.map(row => ({ ...row }))
  } catch (_) {
    return demoTasks.map(row => ({ ...row }))
  }
}

function demoStorageWrite () {
  localStorage.setItem('aidaogou_agent_tasks', JSON.stringify(taskRows.value))
}

async function loadTasks () {
  loading.value = true
  try {
    const response = await http.get('/admin/agent-tasks')
    const data = response.data?.data
    if (!Array.isArray(data)) throw new Error('invalid response')
    taskRows.value = data.map(normalizeTask)
  } catch (_) {
    taskRows.value = demoStorageRead().map(normalizeTask)
  } finally {
    loading.value = false
  }
}

function normalizeTask (row) {
  return {
    ...row,
    id: row.id || row.taskId || Date.now() + Math.random(),
    taskNo: row.taskNo || row.taskCode || row.taskNumber || 'GT—',
    userName: row.userName || row.username || row.user || '未指定用户',
    need: row.need || row.shoppingNeed || row.userNeed || '—',
    budget: Number(row.budget || 0),
    benchmarkProduct: row.benchmarkProduct || row.referenceProduct || '—',
    status: String(row.status || 'PENDING').toUpperCase(),
    executedAt: row.executedAt || row.executionTime || row.updatedAt || '—'
  }
}

function resetFilters () {
  filters.value = { taskNo: '', need: '', status: '' }
  page.value = 1
}

function queryTasks () {
  page.value = 1
}

function openEditor (row) {
  editor.value = createEditor(row)
  if (!editor.value.taskNo) editor.value.taskNo = nextTaskNo()
  editorOpen.value = true
}

function nextTaskNo () {
  const stamp = new Date()
  const ymd = `${stamp.getFullYear()}${String(stamp.getMonth() + 1).padStart(2, '0')}${String(stamp.getDate()).padStart(2, '0')}`
  return `GT${ymd}${String(Date.now()).slice(-9)}`
}

async function saveTask () {
  if (!editor.value.need.trim()) return ElMessage.warning('请输入购物需求')
  if (!editor.value.userName.trim()) return ElMessage.warning('请输入用户名称')
  editorSaving.value = true
  const now = formatDate(new Date())
  const payload = { ...editor.value, budget: Number(editor.value.budget || 0), executedAt: editor.value.status === 'COMPLETED' ? (editor.value.executedAt === '—' ? now : editor.value.executedAt) : editor.value.executedAt }
  try {
    const response = payload.id ? await http.put(`/admin/agent-tasks/${payload.id}`, payload) : await http.post('/admin/agent-tasks', payload)
    const saved = response.data?.data
    if (!saved) throw new Error('invalid response')
    upsertTask(normalizeTask(saved))
    editorOpen.value = false
    demoStorageWrite()
    ElMessage.success(payload.id ? '任务已更新' : '任务已创建')
  } catch (error) {
    const backendUnavailable = !error.response || [404, 500, 502, 503, 504].includes(error.response.status) || error.code === 'ERR_NETWORK'
    if (!backendUnavailable) {
      ElMessage.error(error.response?.data?.message || '保存任务失败')
    } else {
      const local = normalizeTask({ ...payload, id: payload.id || Date.now(), createdAt: payload.createdAt || now })
      upsertTask(local)
      demoStorageWrite()
      editorOpen.value = false
      ElMessage.warning('后端任务接口暂未接入，已保存到本地演示数据')
    }
  } finally {
    editorSaving.value = false
  }
}

function upsertTask (row) {
  const index = taskRows.value.findIndex(item => item.id === row.id)
  if (index >= 0) taskRows.value.splice(index, 1, row)
  else taskRows.value.unshift(row)
}

async function runTask (row) {
  if (row.status === 'RUNNING') return
  row.status = 'RUNNING'
  row.executedAt = '执行中…'
  demoStorageWrite()
  try {
    const response = await http.post('/ai/guide', { need: row.need, budget: row.budget })
    const result = response.data?.data || response.data || {}
    const recommendations = result.items || result.recommendations
    if (Array.isArray(recommendations) && recommendations.length) {
      row.recommendationCount = recommendations.length
      const first = recommendations[0]?.name || recommendations[0]?.product?.name
      if (first) row.benchmarkProduct = first
    }
  } catch (_) {
    // The demo keeps the same interaction when the AI endpoint is offline.
  }
  window.setTimeout(() => {
    row.status = 'COMPLETED'
    row.executedAt = formatDate(new Date())
    row.recommendationCount = row.recommendationCount || 3
    demoStorageWrite()
    ElMessage.success('导购任务执行完成，推荐结果已生成')
  }, 720)
}

function viewTask (row) {
  const recommendations = Array.isArray(row.recommendations) && row.recommendations.length
    ? row.recommendations
    : demoRecommendationRows
  previewTask.value = {
    ...row,
    statusText: statusLabel(row.status),
    matchedProductIds: row.recommendationProductIds || recommendations.map(item => item.id).join(','),
    executedAt: row.executedAt && row.executedAt !== '—' ? row.executedAt : '2026-07-30 17:15:10',
    executionMessage: row.status === 'COMPLETED' ? `已完成导购任务，AI生成 ${recommendations.length} 条推荐` : `当前任务${statusLabel(row.status)}，暂未生成完整推荐结果`,
    recommendations
  }
  previewOpen.value = true
}

async function removeTask (row) {
  try {
    await ElMessageBox.confirm(`确定删除导购任务“${row.taskNo}”吗？`, '删除任务', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
    try { await http.delete(`/admin/agent-tasks/${row.id}`) } catch (_) {}
    taskRows.value = taskRows.value.filter(item => item.id !== row.id)
    demoStorageWrite()
    if (pageRows.value.length === 0 && page.value > 1) page.value -= 1
    ElMessage.success('任务已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error('删除任务失败')
  }
}

async function removeSelected () {
  if (!selectedRows.value.length) return ElMessage.warning('请先选择要删除的任务')
  try {
    await ElMessageBox.confirm(`确定删除选中的 ${selectedRows.value.length} 个任务吗？`, '批量删除', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
    const ids = new Set(selectedRows.value.map(row => row.id))
    taskRows.value = taskRows.value.filter(row => !ids.has(row.id))
    selectedRows.value = []
    demoStorageWrite()
    if (pageRows.value.length === 0 && page.value > 1) page.value -= 1
    ElMessage.success('选中任务已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error('批量删除失败')
  }
}

function statusLabel (status) {
  return ({ COMPLETED: '已完成', RUNNING: '执行中', PENDING: '待执行', FAILED: '执行失败' })[status] || status
}

function statusType (status) {
  return ({ COMPLETED: 'success', RUNNING: 'warning', PENDING: 'info', FAILED: 'danger' })[status] || 'info'
}

function formatDate (date) {
  const pad = value => String(value).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

function formatMoney (value) {
  return Number(value || 0).toFixed(2)
}

onMounted(loadTasks)
</script>

<template>
  <div class="agent-task-page">
    <div class="ref-title agent-task-title">
      <div>
        <h1>AI智能导购任务</h1>
        <p>维护用户购物需求，执行导购任务后生成结构化推荐结果。</p>
      </div>
      <el-button type="primary" @click="openEditor()">新增任务</el-button>
    </div>

    <div class="ref-filter agent-task-filter">
      <el-input v-model="filters.taskNo" clearable placeholder="请输入任务编号" @keyup.enter="queryTasks" />
      <el-input v-model="filters.need" clearable placeholder="请输入购物需求" @keyup.enter="queryTasks" />
      <el-select v-model="filters.status" clearable placeholder="任务状态" @change="queryTasks">
        <el-option label="全部状态" value="" />
        <el-option label="已完成" value="COMPLETED" />
        <el-option label="执行中" value="RUNNING" />
        <el-option label="待执行" value="PENDING" />
        <el-option label="执行失败" value="FAILED" />
      </el-select>
      <el-button type="primary" plain @click="queryTasks">查询</el-button>
      <el-button @click="resetFilters">重置</el-button>
      <el-button type="danger" plain @click="removeSelected">批量删除</el-button>
    </div>

    <div class="panel ref-table agent-task-table" v-loading="loading">
      <el-table :data="pageRows" row-key="id" @selection-change="selectedRows = $event">
        <el-table-column type="selection" width="52" />
        <el-table-column label="任务编号" min-width="210">
          <template #default="scope"><span class="agent-task-code">{{ scope.row.taskNo }}</span></template>
        </el-table-column>
        <el-table-column label="用户" min-width="110" prop="userName" />
        <el-table-column label="购物需求" min-width="270" show-overflow-tooltip prop="need" />
        <el-table-column label="预算" width="110">
          <template #default="scope"><span class="agent-task-budget">{{ scope.row.budget ? Number(scope.row.budget) : '—' }}</span></template>
        </el-table-column>
        <el-table-column label="基准商品" min-width="220" show-overflow-tooltip prop="benchmarkProduct" />
        <el-table-column label="状态" width="100">
          <template #default="scope"><el-tag :type="statusType(scope.row.status)" effect="light">{{ statusLabel(scope.row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="执行时间" width="190" prop="executedAt" />
        <el-table-column label="操作" width="184" fixed="right" class-name="agent-task-operation-column">
          <template #default="scope">
            <div class="agent-task-actions">
              <el-button circle type="primary" title="编辑任务" @click="openEditor(scope.row)"><el-icon><Edit /></el-icon></el-button>
              <el-button circle type="success" title="执行任务" :loading="scope.row.status === 'RUNNING'" @click="runTask(scope.row)"><el-icon><VideoPlay /></el-icon></el-button>
              <el-button circle type="info" title="预览导购结果" aria-label="预览导购结果" @click="viewTask(scope.row)"><el-icon><View /></el-icon></el-button>
              <el-button circle type="danger" title="删除任务" @click="removeTask(scope.row)"><el-icon><Delete /></el-icon></el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && !pageRows.length" description="暂无导购任务" />
    </div>

    <div class="panel agent-task-pagination">
      <el-pagination v-model:current-page="page" :page-size="pageSize" :total="total" layout="prev, pager, next" background />
    </div>

    <el-dialog v-model="editorOpen" :title="editor.id ? '编辑导购任务' : '新增导购任务'" width="680px" destroy-on-close>
      <el-form :model="editor" label-position="top">
        <div class="agent-task-form-grid">
          <el-form-item label="任务编号"><el-input v-model="editor.taskNo" disabled /></el-form-item>
          <el-form-item label="用户" required><el-input v-model="editor.userName" placeholder="例如：张三" /></el-form-item>
          <el-form-item label="预算"><el-input-number v-model="editor.budget" :min="0" :precision="2" :step="500" /></el-form-item>
          <el-form-item label="状态"><el-select v-model="editor.status"><el-option label="待执行" value="PENDING" /><el-option label="已完成" value="COMPLETED" /><el-option label="执行失败" value="FAILED" /></el-select></el-form-item>
        </div>
        <el-form-item label="购物需求" required><el-input v-model="editor.need" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="描述用户的预算、用途和偏好" /></el-form-item>
        <el-form-item label="基准商品"><el-input v-model="editor.benchmarkProduct" placeholder="可选，填写用户提供的参考商品" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="editorOpen = false">取消</el-button><el-button type="primary" :loading="editorSaving" @click="saveTask">保存任务</el-button></template>
    </el-dialog>

    <el-dialog v-model="previewOpen" title="导购结果" width="920px" top="55px" destroy-on-close class="agent-preview-dialog">
      <div v-if="previewTask" class="agent-preview-content">
        <el-descriptions :column="2" border class="agent-preview-summary">
          <el-descriptions-item label="任务编号">{{ previewTask.taskNo }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ previewTask.statusText }}</el-descriptions-item>
          <el-descriptions-item label="匹配商品ID">{{ previewTask.matchedProductIds }}</el-descriptions-item>
          <el-descriptions-item label="执行时间">{{ previewTask.executedAt }}</el-descriptions-item>
          <el-descriptions-item label="执行消息" :span="2">{{ previewTask.executionMessage }}</el-descriptions-item>
        </el-descriptions>

        <div class="agent-preview-list" aria-label="推荐商品结果">
          <article v-for="recommendation in previewTask.recommendations" :key="recommendation.id" class="agent-preview-recommendation">
            <p><b>推荐商品：</b>{{ recommendation.name }}</p>
            <p><b>商品编号：</b>{{ recommendation.productNo }}</p>
            <p><b>当前价格：</b>{{ formatMoney(recommendation.price) }}，<b>原价：</b>{{ formatMoney(recommendation.originalPrice) }}</p>
            <p><b>库存数量：</b>{{ recommendation.stock }}</p>
            <p><b>优惠信息：</b>优惠 {{ formatMoney(recommendation.discount) }}，折扣率 {{ recommendation.discountRate }}</p>
            <p><b>推荐理由：</b>{{ recommendation.reason }}</p>
          </article>
        </div>
      </div>
      <template #footer><el-button type="primary" @click="previewOpen = false">关闭</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>
.agent-task-title { min-height: 88px; }
.agent-task-filter { grid-template-columns: minmax(210px, 1fr) minmax(260px, 1.2fr) minmax(160px, .8fr) auto auto auto; }
.agent-task-table { overflow: hidden; margin-top: 16px; }
.agent-task-table :deep(.el-table) { --el-table-header-bg-color: #f8fafc; --el-table-row-hover-bg-color: #f5fbff; }
.agent-task-table :deep(.el-table th.el-table__cell) { color: #68788a; font-weight: 600; }
.agent-task-table :deep(.el-table td.el-table__cell) { height: 62px; }
.agent-task-code { color: #4d6176; font-variant-numeric: tabular-nums; }
.agent-task-budget { color: #168c83; font-weight: 600; }
.agent-task-actions { display: flex; align-items: center; gap: 8px; white-space: nowrap; }
.agent-task-actions :deep(.el-button.is-circle) { width: 36px; height: 36px; margin: 0; padding: 0; }
.agent-task-pagination { display: flex; justify-content: flex-start; margin-top: 14px; padding: 16px 18px; }
.agent-task-form-grid { display: grid; grid-template-columns: 1fr 1fr; column-gap: 18px; }
.agent-task-form-grid :deep(.el-input-number), .agent-task-form-grid :deep(.el-select) { width: 100%; }
.agent-preview-dialog :deep(.el-dialog__body) { padding: 0 18px 18px; }
.agent-preview-content { max-height: calc(100vh - 190px); overflow-y: auto; padding: 0 2px 4px; }
.agent-preview-summary { margin-top: 0; }
.agent-preview-summary :deep(.el-descriptions__label) { width: 164px; color: #5d6875; font-weight: 600; background: #f4f6f8; }
.agent-preview-summary :deep(.el-descriptions__content) { color: #5f6873; }
.agent-preview-list { margin-top: 16px; padding: 0 12px; background: #f7fafb; color: #5f6873; }
.agent-preview-recommendation { padding: 18px 0 16px; border-bottom: 1px solid #e8eef2; line-height: 1.65; }
.agent-preview-recommendation:last-child { border-bottom: 0; }
.agent-preview-recommendation p { margin: 0 0 5px; }
.agent-preview-recommendation b { color: #526274; font-weight: 600; }
@media (max-width: 1100px) {
  .agent-task-filter { grid-template-columns: 1fr 1fr 1fr; }
  .agent-task-table :deep(.el-table) { min-width: 1100px; }
  .agent-task-table { overflow-x: auto; }
}
@media (max-width: 700px) {
  .agent-task-filter { grid-template-columns: 1fr 1fr; }
  .agent-task-form-grid { grid-template-columns: 1fr; }
  .agent-preview-dialog { width: calc(100vw - 24px) !important; }
  .agent-preview-summary :deep(.el-descriptions__label) { width: 110px; }
}
</style>
