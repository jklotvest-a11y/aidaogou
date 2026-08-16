<script setup>
import { onMounted, ref } from 'vue'
import { Refresh, Search, View } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { http } from '../api'

const demoRules = [
  { id: 1, title: '七天无理由退货规则', type: '退货', categoryName: '全部分类', scenario: '用户收到商品后对商品不满意，且商品不影响二次销售', deadline: '1-3 个工作日审核，仓库签收后 1-2 个工作日退款', enabled: true, sortOrder: 1, keywords: '退货,七天无理由' },
  { id: 2, title: '数码商品质量问题换货规则', type: '换货', categoryName: '全部分类', scenario: '手机、电脑、耳机等数码商品出现疑似人为质量问题', deadline: '1-3 个工作日审核，换货商品 3-5 个工作日寄出', enabled: true, sortOrder: 2, keywords: '换货,质量问题' },
  { id: 3, title: '家电商品保修维修规则', type: '质保', categoryName: '全部分类', scenario: '家电商品在质保期内出现使用故障', deadline: '客服登记 1 个工作日完成，维修时效以品牌售后为准', enabled: true, sortOrder: 3, keywords: '质保,维修' },
  { id: 4, title: '订单取消退款规则', type: '退款', categoryName: '全部分类', scenario: '已支付但尚未发货的订单需要取消', deadline: '系统实时处理', enabled: true, sortOrder: 4, keywords: '退款,取消订单' },
  { id: 5, title: '物流异常处理规则', type: '物流', categoryName: '全部分类', scenario: '商品长时间未更新物流、派送异常或签收异常', deadline: '1 个工作日内反馈处理结果', enabled: true, sortOrder: 5, keywords: '物流,异常' }
]

const typeOptions = [
  { label: '全部类型', value: '' },
  { label: '退货', value: '退货' },
  { label: '换货', value: '换货' },
  { label: '质保', value: '质保' },
  { label: '退款', value: '退款' },
  { label: '物流', value: '物流' }
]
const categoryOptions = ['全部分类', '手机通讯', '笔记本电脑', '耳机音箱', '清洁电器', '健身装备', '个护清洁', '智能穿戴']
const statusOptions = [
  { label: '全部状态', value: '' },
  { label: '启用', value: '1' },
  { label: '停用', value: '0' }
]

const filters = ref({ keyword: '', type: '', category: '', enabled: '' })
const rows = ref([])
const loading = ref(false)
const source = ref('demo')
const dialogVisible = ref(false)
const editor = ref(null)

function normalizeRule(row) {
  const enabled = row.enabled === true || row.enabled === 1 || row.enabled === '1'
  return {
    ...row,
    title: row.title || row.name || '售后规则',
    type: row.type || row.ruleType || row.rule_type || '售后',
    categoryName: row.categoryName || row.category_name || '全部分类',
    scenario: row.scenario || row.content || '—',
    deadline: row.deadline || row.processingTime || row.processing_time || '—',
    enabled,
    sortOrder: Number(row.sortOrder ?? row.sort_order ?? row.id ?? 0),
    keywords: row.keywords || ''
  }
}

function demoRows() {
  const saved = localStorage.getItem('aidaogou_admin_after_sales')
  if (!saved) return demoRules.map(normalizeRule)
  try {
    const parsed = JSON.parse(saved)
    return Array.isArray(parsed) && parsed.length ? parsed.map(normalizeRule) : demoRules.map(normalizeRule)
  } catch {
    return demoRules.map(normalizeRule)
  }
}

async function loadRules() {
  loading.value = true
  try {
    const response = await http.get('/admin/after-sale-rules', {
      params: {
        keyword: filters.value.keyword,
        type: filters.value.type,
        categoryId: filters.value.category && filters.value.category !== '全部分类' ? filters.value.category : '',
        enabled: filters.value.enabled
      }
    })
    if (!Array.isArray(response?.data?.data)) throw new Error('invalid response')
    rows.value = response.data.data.map(normalizeRule)
    source.value = 'database'
  } catch {
    const keyword = filters.value.keyword.trim().toLowerCase()
    rows.value = demoRows().filter(row =>
      (!keyword || `${row.title} ${row.keywords}`.toLowerCase().includes(keyword)) &&
      (!filters.value.type || row.type === filters.value.type) &&
      (!filters.value.category || filters.value.category === '全部分类' || row.categoryName === filters.value.category) &&
      (!filters.value.enabled || (filters.value.enabled === '1' ? row.enabled : !row.enabled))
    )
    source.value = 'demo'
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  filters.value = { keyword: '', type: '', category: '', enabled: '' }
  loadRules()
}

function openEditor(row = null) {
  editor.value = row
    ? { ...row, readonly: false }
    : { title: '', type: '退货', categoryName: '全部分类', scenario: '', deadline: '', keywords: '', enabled: true, sortOrder: rows.value.length + 1, readonly: false }
  dialogVisible.value = true
}

function openDetail(row) {
  editor.value = { ...row, readonly: true }
  dialogVisible.value = true
}

async function saveRule() {
  if (!editor.value?.title?.trim() || !editor.value?.scenario?.trim() || !editor.value?.deadline?.trim()) {
    ElMessage.warning('请填写规则名称、适用场景和处理时效')
    return
  }
  const payload = { ...editor.value, categoryId: editor.value.categoryName === '全部分类' ? null : editor.value.categoryName }
  try {
    const response = editor.value.id
      ? await http.put(`/admin/after-sale-rules/${editor.value.id}`, payload)
      : await http.post('/admin/after-sale-rules', payload)
    const saved = normalizeRule(response?.data?.data)
    const index = rows.value.findIndex(row => row.id === saved.id)
    if (index >= 0) rows.value.splice(index, 1, saved)
    else rows.value.unshift(saved)
    source.value = 'database'
  } catch {
    const localRows = demoRows()
    const saved = normalizeRule({ ...editor.value, id: editor.value.id || Date.now() })
    const index = localRows.findIndex(row => row.id === saved.id)
    if (index >= 0) localRows.splice(index, 1, saved)
    else localRows.unshift(saved)
    localStorage.setItem('aidaogou_admin_after_sales', JSON.stringify(localRows))
    rows.value = localRows
    source.value = 'demo'
  }
  dialogVisible.value = false
  ElMessage.success(editor.value.id ? '规则已更新' : '规则已新增')
}

async function removeRule(row) {
  try {
    await ElMessageBox.confirm(`确定删除“${row.title}”吗？`, '删除售后规则', { type: 'warning' })
    try {
      await http.delete(`/admin/after-sale-rules/${row.id}`)
    } catch {
      // The demo fallback remains available when the backend is offline.
    }
    rows.value = rows.value.filter(item => item.id !== row.id)
    localStorage.setItem('aidaogou_admin_after_sales', JSON.stringify(rows.value))
    ElMessage.success('规则已删除')
  } catch {
    // Cancelled by the operator.
  }
}

function typeTag(type) {
  return type === '物流' ? 'warning' : type === '质保' ? 'success' : 'primary'
}

onMounted(loadRules)
</script>

<template>
  <div class="after-sale-management">
    <div class="ref-title after-sale-title">
      <div>
        <h1>售后规则管理</h1>
        <p>维护退换货、质保、退款、物流等售后规则，为客服问答和后台 AI 售后咨询提供规则依据。</p>
      </div>
      <div class="after-sale-title-actions">
        <el-tag :type="source === 'database' ? 'success' : 'info'" effect="light">{{ source === 'database' ? '数据库数据' : '演示数据' }}</el-tag>
        <el-button type="primary" @click="openEditor()">新增规则</el-button>
      </div>
    </div>

    <div class="ref-filter after-sale-filter">
      <el-input v-model="filters.keyword" clearable placeholder="请输入规则名称" @keyup.enter="loadRules">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-select v-model="filters.type" clearable placeholder="规则类型" @change="loadRules">
        <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-model="filters.category" clearable placeholder="商品分类" @change="loadRules">
        <el-option v-for="item in categoryOptions" :key="item" :label="item" :value="item" />
      </el-select>
      <el-select v-model="filters.enabled" clearable placeholder="启用状态" @change="loadRules">
        <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-button type="primary" plain @click="loadRules">查询</el-button>
      <el-button @click="resetFilters"><el-icon><Refresh /></el-icon>重置</el-button>
      <el-button type="danger" plain @click="ElMessage.info('请使用每条规则右侧的删除操作')">批量删除</el-button>
    </div>

    <div class="panel ref-table after-sale-table" v-loading="loading">
      <el-table :data="rows" row-key="id" table-layout="fixed">
        <el-table-column label="规则名称" width="160" prop="title" show-overflow-tooltip />
        <el-table-column label="类型" width="60">
          <template #default="scope"><el-tag size="small" effect="light" :type="typeTag(scope.row.type)">{{ scope.row.type }}</el-tag></template>
        </el-table-column>
        <el-table-column label="适用分类" width="90" prop="categoryName" show-overflow-tooltip />
        <el-table-column label="适用场景" width="180" prop="scenario" show-overflow-tooltip />
        <el-table-column label="处理时效" width="177" prop="deadline" show-overflow-tooltip />
        <el-table-column label="状态" width="60">
          <template #default="scope"><el-tag size="small" :type="scope.row.enabled ? 'success' : 'info'">{{ scope.row.enabled ? '启用' : '停用' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="排序" width="58" prop="sortOrder" />
        <el-table-column label="操作" width="145" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="openEditor(scope.row)">编辑</el-button>
            <el-button type="primary" link @click="openDetail(scope.row)"><el-icon><View /></el-icon>详情</el-button>
            <el-button type="danger" link @click="removeRule(scope.row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="暂无售后规则" /></template>
      </el-table>
      <div class="after-sale-pagination"><span>共 {{ rows.length }} 条规则</span><el-pagination background layout="prev, pager, next" :total="rows.length || 1" :page-size="10" :hide-on-single-page="false" /></div>
    </div>

    <el-dialog v-model="dialogVisible" :title="editor?.readonly ? '售后规则详情' : editor?.id ? '编辑售后规则' : '新增售后规则'" width="720px" destroy-on-close>
      <el-form v-if="editor" label-width="90px" class="after-sale-form">
        <el-form-item label="规则名称" required><el-input v-model="editor.title" :readonly="editor.readonly" maxlength="128" /></el-form-item>
        <div class="after-sale-form-grid">
          <el-form-item label="规则类型"><el-select v-model="editor.type" :disabled="editor.readonly"><el-option v-for="item in typeOptions.slice(1)" :key="item.value" :label="item.label" :value="item.value" /></el-select></el-form-item>
          <el-form-item label="适用分类"><el-select v-model="editor.categoryName" :disabled="editor.readonly"><el-option v-for="item in categoryOptions" :key="item" :label="item" :value="item" /></el-select></el-form-item>
        </div>
        <el-form-item label="适用场景" required><el-input v-model="editor.scenario" type="textarea" :rows="3" :readonly="editor.readonly" maxlength="500" show-word-limit /></el-form-item>
        <el-form-item label="处理时效" required><el-input v-model="editor.deadline" type="textarea" :rows="2" :readonly="editor.readonly" maxlength="255" show-word-limit /></el-form-item>
        <div class="after-sale-form-grid">
          <el-form-item label="关键词"><el-input v-model="editor.keywords" :readonly="editor.readonly" placeholder="多个关键词用逗号分隔" /></el-form-item>
          <el-form-item label="排序"><el-input-number v-model="editor.sortOrder" :disabled="editor.readonly" :min="1" :max="999" /></el-form-item>
        </div>
        <el-form-item label="启用状态"><el-switch v-model="editor.enabled" :disabled="editor.readonly" active-text="启用" inactive-text="停用" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="dialogVisible = false">{{ editor?.readonly ? '关闭' : '取消' }}</el-button><el-button v-if="!editor?.readonly" type="primary" @click="saveRule">保存规则</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>
.after-sale-title{min-height:76px}.after-sale-title-actions{display:flex;align-items:center;gap:14px}.after-sale-filter{grid-template-columns:minmax(220px,1.4fr) 140px 150px 140px auto auto auto}.after-sale-table{margin-top:16px;overflow:hidden}.after-sale-table :deep(.el-table){width:100%;--el-table-header-bg-color:#f8fafc;--el-table-row-hover-bg-color:#f5fbff}.after-sale-table :deep(.el-table__header-wrapper table),.after-sale-table :deep(.el-table__body-wrapper table){width:100%!important;table-layout:fixed!important}.after-sale-table :deep(.el-table th.el-table__cell){font-weight:600;color:#68788a}.after-sale-table :deep(.el-table th.el-table__cell>.cell),.after-sale-table :deep(.el-table td.el-table__cell>.cell){padding-left:8px;padding-right:8px}.after-sale-table :deep(.el-table .cell){white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.after-sale-table :deep(.el-button+.el-button){margin-left:3px}.after-sale-pagination{display:flex;align-items:center;justify-content:space-between;padding:16px 4px 2px;color:#8a98a8;font-size:13px}.after-sale-form-grid{display:grid;grid-template-columns:1fr 1fr;gap:0 18px}.after-sale-form-grid .el-select,.after-sale-form-grid .el-input-number{width:100%}@media(max-width:1100px){.after-sale-filter{grid-template-columns:1fr 1fr}.after-sale-table{overflow:auto}.after-sale-pagination{min-width:950px}}@media(max-width:700px){.after-sale-title{align-items:flex-start;gap:12px}.after-sale-title-actions{flex-wrap:wrap}.after-sale-form-grid{grid-template-columns:1fr}}
</style>
