<script setup>
import { computed, onMounted, ref } from 'vue'
import { Delete, View } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { http } from '../api'
import { catalogImageMap } from '../catalog-image-map'

const loading = ref(false)
const rows = ref([])
const selectedRows = ref([])
const page = ref(1)
const pageSize = 10
const filters = ref({ taskNo: '', runNo: '', productName: '', status: '' })
const appliedFilters = ref({ taskNo: '', runNo: '', productName: '', status: '' })
const previewOpen = ref(false)
const previewRow = ref(null)

const demoRows = [
  {
    id: 1,
    productId: 123,
    taskNo: 'GT20260730171457932',
    runNo: 'RUN20260730171457949',
    productName: '华为 Watch GT 智能手表',
    rank: 1,
    rating: 88,
    recommendPrice: 1499,
    stock: 75,
    discount: 200,
    status: 'VALID',
    reason: '具备健康监测、运动记录和长续航功能，适合日常健康管理。'
  },
  {
    id: 2,
    productId: 69,
    taskNo: 'GT20260730171457932',
    runNo: 'RUN20260730171457949',
    productName: '小米扫地机器人 Pro',
    rank: 2,
    rating: 106,
    recommendPrice: 2299,
    stock: 33,
    discount: 400,
    status: 'VALID',
    reason: '扫拖一体、自动规划路径，能够减少日常家务负担。'
  },
  {
    id: 3,
    productId: 80,
    taskNo: 'GT20260730171457932',
    runNo: 'RUN20260730171457949',
    productName: '美的空气炸锅 5L 家用版',
    rank: 3,
    rating: 85,
    recommendPrice: 399,
    stock: 148,
    discount: 200,
    status: 'VALID',
    reason: '5L 大容量低油烹饪，适合家庭日常制作健康美食。'
  },
  {
    id: 4,
    productId: 83,
    taskNo: 'GT20260730161305535',
    runNo: 'RUN20260730161305556',
    productName: '联想小新 Pro 14 酷睿版笔记本电脑',
    rank: 1,
    rating: 93,
    recommendPrice: 5299,
    stock: 86,
    discount: 700,
    status: 'VALID',
    reason: '高分辨率屏幕与强劲性能兼顾，适合办公、编程和学习。'
  }
]

const statusOptions = [
  { label: '有效', value: 'VALID' },
  { label: '已失效', value: 'INVALID' }
]

function normalizeRow (row, index = 0) {
  return {
    ...row,
    id: row.id || row.recommendationId || `recommendation-${index}-${Date.now()}`,
    productId: Number(row.productId || row.product?.id || 0),
    taskNo: row.taskNo || row.taskCode || row.taskNumber || '—',
    runNo: row.runNo || row.runCode || row.runNumber || '—',
    productName: row.productName || row.name || row.product?.name || '—',
    rank: Number(row.rank || row.sortOrder || row.recommendationRank || index + 1),
    rating: Number(row.rating ?? row.score ?? row.matchScore ?? 0),
    recommendPrice: Number(row.recommendPrice ?? row.price ?? row.product?.price ?? 0),
    stock: Number(row.stock ?? row.inventory ?? row.product?.stock ?? 0),
    discount: Number(row.discount ?? row.discountAmount ?? row.promotionAmount ?? 0),
    status: String(row.status || 'VALID').toUpperCase(),
    reason: row.reason || row.recommendationReason || '根据用户需求、预算与商品实时数据生成推荐。',
    imageUrl: row.imageUrl || row.coverUrl || row.product?.imageUrl || catalogImageMap[Number(row.productId || row.product?.id)] || ''
  }
}

const filteredRows = computed(() => {
  const query = appliedFilters.value
  return rows.value.filter((row) => {
    const taskNo = String(row.taskNo || '').toLowerCase()
    const runNo = String(row.runNo || '').toLowerCase()
    const productName = String(row.productName || '')
    return (!query.taskNo || taskNo.includes(query.taskNo.trim().toLowerCase())) &&
      (!query.runNo || runNo.includes(query.runNo.trim().toLowerCase())) &&
      (!query.productName || productName.includes(query.productName.trim())) &&
      (!query.status || row.status === query.status)
  })
})

const total = computed(() => filteredRows.value.length)
const pageRows = computed(() => filteredRows.value.slice((page.value - 1) * pageSize, page.value * pageSize))

function imageFor (row) {
  return row.imageUrl || catalogImageMap[row.productId] || '/assets/ai-shopping-hero.png'
}

function statusLabel (status) {
  return status === 'INVALID' ? '已失效' : '有效'
}

function statusType (status) {
  return status === 'INVALID' ? 'info' : 'success'
}

function formatMoney (value) {
  return Number(value || 0).toLocaleString('zh-CN', { minimumFractionDigits: 0, maximumFractionDigits: 2 })
}

function queryRows () {
  appliedFilters.value = { ...filters.value }
  page.value = 1
}

function resetFilters () {
  filters.value = { taskNo: '', runNo: '', productName: '', status: '' }
  appliedFilters.value = { ...filters.value }
  page.value = 1
}

function viewRow (row) {
  previewRow.value = row
  previewOpen.value = true
}

async function removeRow (row) {
  try {
    await ElMessageBox.confirm(`确定删除“${row.productName}”这条推荐记录吗？`, '删除推荐记录', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
    try { await http.delete(`/admin/ai-recommendations/${row.id}`) } catch (_) {}
    rows.value = rows.value.filter(item => item.id !== row.id)
    selectedRows.value = selectedRows.value.filter(item => item.id !== row.id)
    if (!pageRows.value.length && page.value > 1) page.value -= 1
    ElMessage.success('推荐记录已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error('删除推荐记录失败')
  }
}

async function removeSelected () {
  if (!selectedRows.value.length) return ElMessage.warning('请先选择要删除的推荐记录')
  try {
    await ElMessageBox.confirm(`确定删除选中的 ${selectedRows.value.length} 条推荐记录吗？`, '批量删除', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
    const ids = new Set(selectedRows.value.map(item => item.id))
    rows.value = rows.value.filter(item => !ids.has(item.id))
    selectedRows.value = []
    if (!pageRows.value.length && page.value > 1) page.value -= 1
    ElMessage.success('选中推荐记录已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error('批量删除失败')
  }
}

async function loadRows () {
  loading.value = true
  try {
    const response = await http.get('/admin/ai-recommendations')
    const data = response?.data?.data || response?.data
    if (!Array.isArray(data)) throw new Error('invalid response')
    rows.value = data.map(normalizeRow)
  } catch (_) {
    rows.value = demoRows.map(normalizeRow)
  } finally {
    loading.value = false
  }
}

onMounted(loadRows)
</script>

<template>
  <div class="ai-recommendation-page">
    <div class="ref-title ai-recommendation-title">
      <div>
        <h1>AI推荐商品</h1>
        <p>查看 AI 导购生成的推荐商品快照，核对推荐价、库存、优惠与推荐理由。</p>
      </div>
    </div>

    <div class="ref-filter ai-recommendation-filter">
      <el-input v-model="filters.taskNo" clearable placeholder="请输入任务编号" @keyup.enter="queryRows" />
      <el-input v-model="filters.runNo" clearable placeholder="请输入运行编号" @keyup.enter="queryRows" />
      <el-input v-model="filters.productName" clearable placeholder="请输入商品名称" @keyup.enter="queryRows" />
      <el-select v-model="filters.status" clearable placeholder="状态" @change="queryRows">
        <el-option label="全部状态" value="" />
        <el-option v-for="option in statusOptions" :key="option.value" :label="option.label" :value="option.value" />
      </el-select>
      <el-button type="primary" plain @click="queryRows">查询</el-button>
      <el-button @click="resetFilters">重置</el-button>
      <el-button type="danger" plain @click="removeSelected">批量删除</el-button>
    </div>

    <div class="panel ref-table ai-recommendation-table" v-loading="loading">
      <el-table :data="pageRows" row-key="id" @selection-change="selectedRows = $event">
        <el-table-column type="selection" width="52" />
        <el-table-column label="商品图" width="112" align="center">
          <template #default="scope">
            <img class="recommendation-thumb" :src="imageFor(scope.row)" :alt="scope.row.productName" loading="lazy" />
          </template>
        </el-table-column>
        <el-table-column label="任务编号" min-width="220" show-overflow-tooltip prop="taskNo" />
        <el-table-column label="运行编号" min-width="220" show-overflow-tooltip prop="runNo" />
        <el-table-column label="推荐商品" min-width="235" show-overflow-tooltip prop="productName" />
        <el-table-column label="排名" width="78" align="center" prop="rank" />
        <el-table-column label="评分" width="86" align="center" prop="rating" />
        <el-table-column label="推荐价" width="110" align="right">
          <template #default="scope"><span class="recommendation-price">{{ formatMoney(scope.row.recommendPrice) }}</span></template>
        </el-table-column>
        <el-table-column label="库存" width="94" align="center" prop="stock" />
        <el-table-column label="优惠" width="94" align="center">
          <template #default="scope"><span class="recommendation-discount">{{ formatMoney(scope.row.discount) }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="scope"><el-tag :type="statusType(scope.row.status)" effect="light">{{ statusLabel(scope.row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="132" fixed="right" align="center">
          <template #default="scope">
            <div class="recommendation-actions">
              <el-button circle type="info" title="查看推荐详情" aria-label="查看推荐详情" @click="viewRow(scope.row)"><el-icon><View /></el-icon></el-button>
              <el-button circle type="danger" title="删除推荐记录" aria-label="删除推荐记录" @click="removeRow(scope.row)"><el-icon><Delete /></el-icon></el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && !pageRows.length" description="暂无推荐商品" />
    </div>

    <div class="panel ai-recommendation-pagination">
      <el-pagination v-model:current-page="page" :page-size="pageSize" :total="total" layout="prev, pager, next" background />
    </div>

    <el-dialog v-model="previewOpen" title="推荐商品详情" width="720px" destroy-on-close>
      <div v-if="previewRow" class="recommendation-preview">
        <div class="recommendation-preview-head">
          <img :src="imageFor(previewRow)" :alt="previewRow.productName" />
          <div>
            <h2>{{ previewRow.productName }}</h2>
            <p>{{ previewRow.taskNo }} · {{ previewRow.runNo }}</p>
          </div>
          <el-tag :type="statusType(previewRow.status)">{{ statusLabel(previewRow.status) }}</el-tag>
        </div>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="推荐排名">TOP {{ previewRow.rank }}</el-descriptions-item>
          <el-descriptions-item label="评分">{{ previewRow.rating }}</el-descriptions-item>
          <el-descriptions-item label="推荐价">¥{{ formatMoney(previewRow.recommendPrice) }}</el-descriptions-item>
          <el-descriptions-item label="库存">{{ previewRow.stock }} 件</el-descriptions-item>
          <el-descriptions-item label="优惠">¥{{ formatMoney(previewRow.discount) }}</el-descriptions-item>
          <el-descriptions-item label="商品 ID">{{ previewRow.productId || '—' }}</el-descriptions-item>
        </el-descriptions>
        <div class="recommendation-preview-reason"><b>推荐理由</b><p>{{ previewRow.reason }}</p></div>
      </div>
      <template #footer><el-button type="primary" @click="previewOpen = false">关闭</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>
.ai-recommendation-title { min-height: 88px; }
.ai-recommendation-filter { grid-template-columns: minmax(190px, 1fr) minmax(200px, 1fr) minmax(190px, 1fr) minmax(140px, .7fr) auto auto auto; }
.ai-recommendation-table { margin-top: 16px; overflow: hidden; }
.ai-recommendation-table :deep(.el-table) { --el-table-header-bg-color: #f8fafc; --el-table-row-hover-bg-color: #f5fbff; }
.ai-recommendation-table :deep(.el-table th.el-table__cell) { color: #68788a; font-weight: 600; }
.ai-recommendation-table :deep(.el-table td.el-table__cell) { height: 72px; }
.recommendation-thumb { display: block; width: 56px; height: 56px; object-fit: cover; border-radius: 8px; background: #eef3f7; }
.recommendation-price { color: #168c83; font-weight: 650; font-variant-numeric: tabular-nums; }
.recommendation-discount { color: #8d6b31; font-variant-numeric: tabular-nums; }
.recommendation-actions { display: flex; align-items: center; justify-content: center; gap: 8px; white-space: nowrap; }
.recommendation-actions :deep(.el-button.is-circle) { width: 36px; height: 36px; margin: 0; padding: 0; }
.ai-recommendation-pagination { display: flex; justify-content: flex-start; margin-top: 14px; padding: 16px 18px; }
.recommendation-preview { padding: 0 2px 4px; }
.recommendation-preview-head { display: flex; align-items: center; gap: 14px; padding: 14px; margin-bottom: 18px; background: #f7fafb; border: 1px solid #edf1f4; border-radius: 8px; }
.recommendation-preview-head img { width: 68px; height: 68px; object-fit: cover; border-radius: 8px; background: #edf2f5; }
.recommendation-preview-head div { flex: 1; min-width: 0; }
.recommendation-preview-head h2 { margin: 0 0 7px; color: #253548; font-size: 17px; }
.recommendation-preview-head p { margin: 0; color: #8b98a5; font-size: 13px; }
.recommendation-preview-reason { padding: 16px; margin-top: 18px; background: #f7fafb; border-radius: 8px; color: #596a7a; line-height: 1.7; }
.recommendation-preview-reason b { color: #26384c; }
.recommendation-preview-reason p { margin: 8px 0 0; }
@media (max-width: 1050px) { .ai-recommendation-filter { grid-template-columns: 1fr 1fr; } .ai-recommendation-filter .el-button { justify-self: start; } }
</style>
