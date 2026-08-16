<script setup>
import { computed, onMounted, ref } from 'vue'
import { Search, Refresh, View } from '@element-plus/icons-vue'
import { http } from '../api'

const demoOrder = {
  id: 1,
  orderNo: 'OD202606261630000100',
  username: '张三',
  totalAmount: 7999,
  paidAmount: 7999,
  itemCount: 1,
  status: 'COMPLETED',
  receiver: '商城用户',
  phone: '18800009999',
  address: '上海市杭州市西湖区文三路 1 号',
  createdAt: '2026-06-26 16:30:00',
  paidAt: '2026-06-26 16:30:08',
  items: [{ id: 1, productId: 1, productName: 'iPhone 16 Pro', price: 7999, quantity: 1, subtotal: 7999 }]
}

const statusOptions = [
  { label: '全部状态', value: '' },
  { label: '待付款', value: 'PENDING_PAYMENT' },
  { label: '待发货', value: 'PAID' },
  { label: '运输中', value: 'SHIPPED' },
  { label: '已完成', value: 'COMPLETED' },
  { label: '已取消', value: 'CANCELLED' }
]
const statusMap = Object.fromEntries(statusOptions.map(item => [item.value, item.label]))
const filters = ref({ orderNo: '', phone: '', status: '' })
const rows = ref([])
const loading = ref(false)
const detailVisible = ref(false)
const selectedOrder = ref(null)
const source = ref('demo')

const visibleRows = computed(() => rows.value)

function labelStatus(status) {
  return statusMap[status] || status || '待处理'
}

function statusType(status) {
  return { COMPLETED: 'success', SHIPPED: 'primary', PAID: 'warning', PENDING_PAYMENT: 'warning', CANCELLED: 'info' }[status] || 'info'
}

function money(value) {
  return Number(value || 0).toFixed(2)
}

function normalizeOrder(row) {
  return {
    ...row,
    totalAmount: Number(row.totalAmount ?? row.total_amount ?? 0),
    paidAmount: Number(row.paidAmount ?? row.paid_amount ?? row.totalAmount ?? row.total_amount ?? 0),
    itemCount: Number(row.itemCount ?? row.item_count ?? 0),
    status: row.status || 'PENDING_PAYMENT',
    username: row.username || row.nickname || '商城用户',
    receiver: row.receiver || '商城用户',
    phone: row.phone || '—',
    address: row.address || '—',
    createdAt: row.createdAt || row.created_at || '—'
  }
}

function demoRows() {
  const value = localStorage.getItem('aidaogou_admin_orders')
  if (!value) return [demoOrder]
  try {
    const parsed = JSON.parse(value)
    return Array.isArray(parsed) && parsed.length ? parsed.map(normalizeOrder) : [demoOrder]
  } catch {
    return [demoOrder]
  }
}

async function loadOrders() {
  loading.value = true
  try {
    const response = await http.get('/admin/orders', { params: filters.value })
    const data = response?.data?.data
    if (!Array.isArray(data)) throw new Error('invalid response')
    rows.value = data.map(normalizeOrder)
    source.value = 'database'
  } catch {
    const search = filters.value.orderNo.trim().toLowerCase()
    const phone = filters.value.phone.trim()
    rows.value = demoRows().filter(order => (!search || order.orderNo.toLowerCase().includes(search)) && (!phone || order.phone.includes(phone)) && (!filters.value.status || order.status === filters.value.status))
    source.value = 'demo'
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  filters.value = { orderNo: '', phone: '', status: '' }
  loadOrders()
}

async function openDetail(row) {
  selectedOrder.value = normalizeOrder(row)
  detailVisible.value = true
  try {
    const response = await http.get(`/admin/orders/${row.id}`)
    if (response?.data?.data) selectedOrder.value = normalizeOrder(response.data.data)
  } catch {
    // The demo order already contains a complete detail payload.
  }
}

onMounted(loadOrders)
</script>

<template>
  <div class="order-management">
    <div class="ref-title order-title">
      <div>
        <h1>订单管理</h1>
        <p>查看用户订单、收货信息、商品明细和支付状态，并处理发货与取消订单。</p>
      </div>
      <el-tag :type="source === 'database' ? 'success' : 'info'" effect="light">{{ source === 'database' ? '数据库数据' : '演示数据' }}</el-tag>
    </div>

    <div class="ref-filter order-filter">
      <el-input v-model="filters.orderNo" clearable placeholder="请输入订单编号" @keyup.enter="loadOrders">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-input v-model="filters.phone" clearable placeholder="请输入收货手机号" @keyup.enter="loadOrders">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-select v-model="filters.status" clearable placeholder="订单状态" @change="loadOrders">
        <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-button type="primary" plain @click="loadOrders">查询</el-button>
      <el-button @click="resetFilters"><el-icon><Refresh /></el-icon>重置</el-button>
    </div>

    <div class="panel ref-table order-table" v-loading="loading">
      <el-table :data="visibleRows" row-key="id" table-layout="fixed">
        <el-table-column label="订单编号" width="145" prop="orderNo" show-overflow-tooltip />
        <el-table-column label="下单用户" width="68" prop="username" show-overflow-tooltip />
        <el-table-column label="订单金额" width="82">
          <template #default="scope"><b class="order-price">¥{{ money(scope.row.totalAmount) }}</b></template>
        </el-table-column>
        <el-table-column label="件数" width="45" prop="itemCount" />
        <el-table-column label="状态" width="64">
          <template #default="scope"><el-tag size="small" :type="statusType(scope.row.status)">{{ labelStatus(scope.row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="收货人" width="68" prop="receiver" show-overflow-tooltip />
        <el-table-column label="联系电话" width="102" prop="phone" show-overflow-tooltip />
        <el-table-column label="收货地址" width="138" show-overflow-tooltip prop="address" />
        <el-table-column label="下单时间" width="128" show-overflow-tooltip prop="createdAt" />
        <el-table-column label="操作" width="64" fixed="right">
          <template #default="scope"><el-button type="primary" link @click="openDetail(scope.row)"><el-icon><View /></el-icon>详情</el-button></template>
        </el-table-column>
        <template #empty><el-empty description="暂无订单" /></template>
      </el-table>
      <div class="order-pagination"><span>共 {{ visibleRows.length }} 条订单</span><el-pagination background layout="prev, pager, next" :total="visibleRows.length || 1" :page-size="10" :hide-on-single-page="false" /></div>
    </div>

    <el-dialog v-model="detailVisible" title="订单详情" width="760px" class="order-detail-dialog" destroy-on-close>
      <template v-if="selectedOrder">
        <div class="order-detail-summary">
          <div><small>订单编号</small><b>{{ selectedOrder.orderNo }}</b></div>
          <div><small>订单状态</small><el-tag :type="statusType(selectedOrder.status)">{{ labelStatus(selectedOrder.status) }}</el-tag></div>
          <div><small>下单时间</small><span>{{ selectedOrder.createdAt }}</span></div>
        </div>
        <div class="order-detail-section">
          <h3>收货信息</h3>
          <p><b>{{ selectedOrder.receiver }}</b><span>{{ selectedOrder.phone }}</span></p>
          <p class="muted">{{ selectedOrder.address }}</p>
        </div>
        <div class="order-detail-section">
          <h3>商品明细</h3>
          <div v-for="item in (selectedOrder.items || [])" :key="item.id || item.productId" class="order-item-row">
            <div><b>{{ item.productName || item.name }}</b><small>商品 ID：{{ item.productId || '—' }}</small></div>
            <span>¥{{ money(item.price) }} × {{ item.quantity }}</span>
            <b>¥{{ money(item.subtotal ?? Number(item.price || 0) * Number(item.quantity || 0)) }}</b>
          </div>
          <el-empty v-if="!selectedOrder.items?.length" description="暂无商品明细" :image-size="60" />
        </div>
        <div class="order-detail-total"><span>实付金额</span><strong>¥{{ money(selectedOrder.paidAmount || selectedOrder.totalAmount) }}</strong></div>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.order-title{min-height:88px}.order-title> .el-tag{margin-right:4px}.order-filter{grid-template-columns:minmax(210px,1.3fr) minmax(190px,1.1fr) 180px auto auto}.order-table{margin-top:16px;overflow:hidden}.order-table :deep(.el-table){width:100%;--el-table-header-bg-color:#f8fafc;--el-table-row-hover-bg-color:#f5fbff}.order-table :deep(.el-table__header-wrapper table),.order-table :deep(.el-table__body-wrapper table){width:100%!important;table-layout:fixed!important}.order-table :deep(.el-table th.el-table__cell){font-weight:600;color:#68788a}.order-table :deep(.el-table th.el-table__cell),.order-table :deep(.el-table .cell){font-size:12px}.order-table :deep(.el-table th.el-table__cell > .cell),.order-table :deep(.el-table td.el-table__cell > .cell){padding-left:6px;padding-right:6px}.order-table :deep(.el-table .cell){white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.order-price{color:#168d87;font-weight:700}.order-pagination{display:flex;align-items:center;justify-content:space-between;padding:16px 4px 2px;color:#8a98a8;font-size:13px}.order-detail-summary{display:grid;grid-template-columns:1.4fr 1fr 1.4fr;gap:16px;padding:14px 16px;background:#f7f9fb;border-radius:8px}.order-detail-summary small,.order-detail-summary b,.order-detail-summary span{display:block}.order-detail-summary small{color:#8a98a8;font-size:12px;margin-bottom:6px}.order-detail-section{padding:18px 4px;border-bottom:1px solid #edf0f4}.order-detail-section h3{margin:0 0 12px;font-size:15px;color:#24354a}.order-detail-section p{margin:6px 0;display:flex;gap:18px}.order-detail-section .muted{color:#6f7d90}.order-item-row{display:grid;grid-template-columns:1fr 150px 100px;align-items:center;gap:10px;padding:12px 0;border-top:1px solid #f0f2f5}.order-item-row>div b,.order-item-row>div small{display:block}.order-item-row small{margin-top:5px;color:#9aa6b4;font-size:12px}.order-detail-total{display:flex;justify-content:flex-end;align-items:baseline;gap:16px;padding:18px 4px 2px}.order-detail-total span{color:#65778a}.order-detail-total strong{font-size:24px;color:#f15f4a}@media(max-width:900px){.order-filter{grid-template-columns:1fr 1fr}.order-filter .el-select{width:auto}.order-table{overflow:auto}.order-pagination{min-width:700px}.order-detail-summary{grid-template-columns:1fr}.order-item-row{grid-template-columns:1fr 110px 80px}}
</style>
