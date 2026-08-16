<script setup>
import { onMounted, ref } from 'vue'
import { Refresh, Search, View } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { http } from '../api'

const demoReview = {
  id: 1,
  productId: 1,
  productNo: 'SP202606260001',
  productName: 'iPhone 16 Pro',
  productImage: '/assets/products/product-001.png',
  orderNo: 'OD202606261630000100',
  username: '张三',
  score: 5,
  content: '手机拍照和视频表现很好，系统流畅，续航也不错，整体体验很满意。',
  status: true,
  statusLabel: '已通过',
  createdAt: '2026-06-26 20:00:00'
}

const scoreOptions = [
  { label: '全部评分', value: '' },
  { label: '5 分', value: '5' },
  { label: '4 分', value: '4' },
  { label: '3 分', value: '3' },
  { label: '2 分', value: '2' },
  { label: '1 分', value: '1' }
]
const filters = ref({ productName: '', orderNo: '', score: '', status: '' })
const statusOptions = [
  { label: '全部状态', value: '' },
  { label: '已通过', value: '1' },
  { label: '已隐藏', value: '0' },
  { label: '待审核', value: 'PENDING' }
]
const rows = ref([])
const loading = ref(false)
const detailVisible = ref(false)
const selectedReview = ref(null)
const source = ref('demo')

function normalizeReview(row) {
  return {
    ...row,
    productName: row.productName || row.product_name || '商品',
    productNo: row.productNo || row.product_no || '—',
    productImage: row.productImage || row.product_image || '/assets/products/product-001.png',
    orderNo: row.orderNo || row.order_no || '—',
    username: row.username || row.nickname || '商城用户',
    score: Number(row.score || 0),
    status: row.status === true || row.status === 1 || row.status === '1',
    statusLabel: row.statusLabel || (row.status === true || row.status === 1 || row.status === '1' ? '已通过' : '已隐藏'),
    content: row.content || '暂无评价内容',
    createdAt: row.createdAt || row.created_at || '—'
  }
}

function demoRows() {
  const saved = localStorage.getItem('aidaogou_admin_reviews')
  if (!saved) return [demoReview]
  try {
    const parsed = JSON.parse(saved)
    return Array.isArray(parsed) && parsed.length ? parsed.map(normalizeReview) : [demoReview]
  } catch {
    return [demoReview]
  }
}

async function loadReviews() {
  loading.value = true
  try {
    const response = await http.get('/admin/reviews', { params: filters.value })
    if (!Array.isArray(response?.data?.data)) throw new Error('invalid response')
    rows.value = response.data.data.map(normalizeReview)
    source.value = 'database'
  } catch {
    const name = filters.value.productName.trim().toLowerCase()
    const orderNo = filters.value.orderNo.trim().toLowerCase()
    rows.value = demoRows().filter(row =>
      (!name || row.productName.toLowerCase().includes(name)) &&
      (!orderNo || row.orderNo.toLowerCase().includes(orderNo)) &&
      (!filters.value.score || String(row.score) === filters.value.score) &&
      (!filters.value.status || (filters.value.status === '1' ? row.status : filters.value.status === '0' ? !row.status : filters.value.status === 'PENDING'))
    )
    source.value = 'demo'
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  filters.value = { productName: '', orderNo: '', score: '', status: '' }
  loadReviews()
}

function openDetail(row) {
  selectedReview.value = row
  detailVisible.value = true
}

async function hideReview(row) {
  try {
    await ElMessageBox.confirm('隐藏后该评价将不再展示给用户，确定继续吗？', '隐藏评价', { type: 'warning' })
    try {
      await http.put(`/admin/reviews/${row.id}/status`, { status: 0 })
    } catch {
      // The demo fallback remains available when the backend is offline.
    }
    row.status = false
    row.statusLabel = '已隐藏'
    localStorage.setItem('aidaogou_admin_reviews', JSON.stringify(rows.value))
    ElMessage.success('评价已隐藏')
  } catch {
    // Cancelled by the operator.
  }
}

onMounted(loadReviews)
</script>

<template>
  <div class="review-management">
    <div class="ref-title review-title">
      <div>
        <h1>商品评价管理</h1>
        <p>查看用户对已完成订单的商品评价、评分和审核状态，为后续 AI 评价分析提供数据基础。</p>
      </div>
      <el-tag :type="source === 'database' ? 'success' : 'info'" effect="light">{{ source === 'database' ? '数据库数据' : '演示数据' }}</el-tag>
    </div>

    <div class="ref-filter review-filter">
      <el-input v-model="filters.productName" clearable placeholder="请输入商品名称" @keyup.enter="loadReviews">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-input v-model="filters.orderNo" clearable placeholder="请输入订单编号" @keyup.enter="loadReviews">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-select v-model="filters.score" clearable placeholder="评分" @change="loadReviews">
        <el-option v-for="item in scoreOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-model="filters.status" clearable placeholder="审核状态" @change="loadReviews">
        <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-button type="primary" plain @click="loadReviews">查询</el-button>
      <el-button @click="resetFilters"><el-icon><Refresh /></el-icon>重置</el-button>
    </div>

    <div class="panel ref-table review-table" v-loading="loading">
      <el-table :data="rows" row-key="id" table-layout="fixed">
        <el-table-column label="商品" width="150">
          <template #default="scope">
            <div class="review-product">
              <img :src="scope.row.productImage" :alt="scope.row.productName" />
              <div><b>{{ scope.row.productName }}</b><small>{{ scope.row.productNo }}</small></div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="订单编号" width="140" prop="orderNo" show-overflow-tooltip />
        <el-table-column label="用户" width="62" prop="username" show-overflow-tooltip />
        <el-table-column label="评分" width="84">
          <template #default="scope"><el-rate :model-value="scope.row.score" disabled size="small" :colors="['#f8b82e', '#f8b82e', '#f8b82e']" /></template>
        </el-table-column>
        <el-table-column label="评价内容" width="200" show-overflow-tooltip prop="content" />
        <el-table-column label="状态" width="64">
          <template #default="scope"><el-tag size="small" :type="scope.row.status ? 'success' : 'info'">{{ scope.row.status ? '已通过' : '已隐藏' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="评价时间" width="130" prop="createdAt" show-overflow-tooltip />
        <el-table-column label="操作" width="96" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="openDetail(scope.row)"><el-icon><View /></el-icon>详情</el-button>
            <el-button v-if="scope.row.status" type="warning" link @click="hideReview(scope.row)">隐藏</el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="暂无评价" /></template>
      </el-table>
      <div class="review-pagination"><span>共 {{ rows.length }} 条评价</span><el-pagination background layout="prev, pager, next" :total="rows.length || 1" :page-size="10" :hide-on-single-page="false" /></div>
    </div>

    <el-dialog v-model="detailVisible" title="评价详情" width="620px" destroy-on-close>
      <template v-if="selectedReview">
        <div class="review-detail-head">
          <img :src="selectedReview.productImage" :alt="selectedReview.productName" />
          <div><h3>{{ selectedReview.productName }}</h3><p>{{ selectedReview.productNo }} · {{ selectedReview.orderNo }}</p><el-rate :model-value="selectedReview.score" disabled /></div>
        </div>
        <div class="review-detail-meta"><span>评价用户：{{ selectedReview.username }}</span><span>评价时间：{{ selectedReview.createdAt }}</span><el-tag :type="selectedReview.status ? 'success' : 'info'">{{ selectedReview.status ? '已通过' : '已隐藏' }}</el-tag></div>
        <p class="review-detail-content">{{ selectedReview.content }}</p>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.review-title{min-height:76px}.review-title>.el-tag{margin-right:4px}.review-filter{grid-template-columns:minmax(190px,1.35fr) minmax(180px,1.1fr) 130px 150px auto auto}.review-table{margin-top:16px;overflow:hidden}.review-table :deep(.el-table){width:100%;--el-table-header-bg-color:#f8fafc;--el-table-row-hover-bg-color:#f5fbff}.review-table :deep(.el-table__header-wrapper table),.review-table :deep(.el-table__body-wrapper table){width:100%!important;table-layout:fixed!important}.review-table :deep(.el-table th.el-table__cell){font-weight:600;color:#68788a}.review-table :deep(.el-table th.el-table__cell),.review-table :deep(.el-table .cell){font-size:12px}.review-table :deep(.el-table th.el-table__cell>.cell),.review-table :deep(.el-table td.el-table__cell>.cell){padding-left:6px;padding-right:6px}.review-table :deep(.el-table .cell){white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.review-product{display:flex;align-items:center;gap:8px;min-width:0}.review-product img{width:38px;height:38px;flex:none;object-fit:cover;border-radius:5px;background:#f1f5f8}.review-product div{min-width:0}.review-product b,.review-product small{display:block;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.review-product b{font-size:12px;color:#24364a}.review-product small{margin-top:4px;color:#99a6b4;font-size:10px}.review-table :deep(.el-rate){height:20px}.review-table :deep(.el-rate__icon){font-size:14px;margin-right:0}.review-pagination{display:flex;align-items:center;justify-content:space-between;padding:16px 4px 2px;color:#8a98a8;font-size:13px}.review-detail-head{display:flex;gap:14px;padding:14px;background:#f7f9fb;border-radius:8px}.review-detail-head img{width:70px;height:70px;object-fit:cover;border-radius:8px;background:#f1f5f8}.review-detail-head h3{margin:2px 0 8px;color:#24364a}.review-detail-head p{margin:0 0 8px;color:#8a98a8;font-size:12px}.review-detail-meta{display:flex;align-items:center;gap:18px;padding:16px 0;border-bottom:1px solid #edf0f4;color:#68788a;font-size:13px}.review-detail-content{margin:18px 0 4px;padding:16px;background:#fffaf0;border-radius:8px;color:#4c5661;line-height:1.8}@media(max-width:900px){.review-filter{grid-template-columns:1fr 1fr}.review-table{overflow:auto}.review-pagination{min-width:700px}.review-detail-meta{flex-wrap:wrap}}
</style>
