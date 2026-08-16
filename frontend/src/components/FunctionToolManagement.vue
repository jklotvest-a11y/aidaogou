<script setup>
import { onMounted, ref } from 'vue'
import { Delete, Edit, Search, View } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { http } from '../api'

const demoTools = [
  { id: 1, code: 'PRODUCT_SELECT_BY_ID', name: '商品详情查询工具', toolType: '商品', callMethod: 'Spring Service', serviceBean: 'productService', methodName: 'selectById', enabled: true, sortOrder: 1, updatedAt: '2026-06-27 12:00:00', description: '根据商品ID查询商品基础信息，供导购 Agent 获取真实商品价格和状态。', parametersSchema: '{"type":"object","properties":{"id":{"type":"integer","description":"商品ID"}},"required":["id"]}', resultSchema: '{"type":"object","properties":{"id":{"type":"integer"},"name":{"type":"string"},"price":{"type":"number"},"status":{"type":"string"},"isRecommend":{"type":"integer"}}}' },
  { id: 2, code: 'PRODUCT_LIST_QUERY', name: '商品列表查询工具', toolType: '商品', callMethod: 'SERVICE', serviceBean: 'productService', methodName: 'selectAll', enabled: true, sortOrder: 2, updatedAt: '2026-06-27 12:00:00', description: '按关键词、分类、品牌和预算筛选候选商品。', parametersSchema: '{\n  "keyword": "关键词",\n  "category": "分类",\n  "budget": "预算上限"\n}', resultSchema: '{\n  "items": "商品列表"\n}' },
  { id: 3, code: 'PRODUCT_KNOWLEDGE_SEARCH', name: '商品知识检索工具', toolType: '商品', callMethod: 'SERVICE', serviceBean: 'productKnowledgeService', methodName: 'search', enabled: true, sortOrder: 3, updatedAt: '2026-06-27 12:00:00', description: '从商品知识库中检索与问题最相关的资料片段。', parametersSchema: '{\n  "question": "用户问题",\n  "topK": 5\n}', resultSchema: '{\n  "chunks": "知识片段列表"\n}' },
  { id: 4, code: 'PRODUCT_PRICE_QUERY', name: '商品价格查询工具', toolType: '商品', callMethod: 'SERVICE', serviceBean: 'productToolService', methodName: 'queryProductPrice', enabled: true, sortOrder: 4, updatedAt: '2026-06-27 12:00:00', description: '查询商品实时售价、原价和优惠快照。', parametersSchema: '{\n  "productId": "商品 ID"\n}', resultSchema: '{\n  "price": "售价",\n  "originalPrice": "原价"\n}' },
  { id: 5, code: 'PRODUCT_STOCK_QUERY', name: '商品库存查询工具', toolType: '库存', callMethod: 'SERVICE', serviceBean: 'productToolService', methodName: 'queryProductStock', enabled: true, sortOrder: 5, updatedAt: '2026-06-27 12:00:00', description: '核验商品当前可售库存和上下架状态。', parametersSchema: '{\n  "productId": "商品 ID"\n}', resultSchema: '{\n  "stock": "库存数量",\n  "status": "销售状态"\n}' },
  { id: 6, code: 'PRODUCT_PROMOTION_QUERY', name: '商品优惠查询工具', toolType: '商品', callMethod: 'SERVICE', serviceBean: 'productToolService', methodName: 'queryProductPromotion', enabled: true, sortOrder: 6, updatedAt: '2026-06-27 12:00:00', description: '查询商品可用优惠、优惠金额和活动标签。', parametersSchema: '{\n  "productId": "商品 ID"\n}', resultSchema: '{\n  "discount": "优惠金额",\n  "promotion": "活动说明"\n}' },
  { id: 7, code: 'USER_PROFILE_QUERY', name: '用户画像查询工具', toolType: '用户', callMethod: 'SERVICE', serviceBean: 'businessToolService', methodName: 'queryUserProfile', enabled: true, sortOrder: 7, updatedAt: '2026-06-27 12:00:00', description: '读取用户偏好、购买历史和价格敏感度。', parametersSchema: '{\n  "userId": "用户 ID"\n}', resultSchema: '{\n  "profile": "用户画像"\n}' },
  { id: 8, code: 'SIMILAR_PRODUCT_QUERY', name: '相似商品查询工具', toolType: '商品', callMethod: 'SERVICE', serviceBean: 'businessToolService', methodName: 'querySimilarProduct', enabled: true, sortOrder: 8, updatedAt: '2026-06-27 12:00:00', description: '基于商品参数和分类查询相似商品。', parametersSchema: '{\n  "productId": "商品 ID",\n  "limit": 5\n}', resultSchema: '{\n  "items": "相似商品列表"\n}' },
  { id: 9, code: 'ORDER_STATUS_QUERY', name: '订单状态查询工具', toolType: '订单', callMethod: 'SERVICE', serviceBean: 'businessToolService', methodName: 'queryOrderStatus', enabled: true, sortOrder: 9, updatedAt: '2026-06-27 12:00:00', description: '查询用户订单状态、物流和售后节点。', parametersSchema: '{\n  "orderNo": "订单编号"\n}', resultSchema: '{\n  "status": "订单状态",\n  "statusLabel": "状态名称"\n}' }
]

const typeOptions = [{ label: '全部工具类型', value: '' }, { label: '商品查询', value: '商品查询' }, { label: '商品检索', value: '商品检索' }, { label: '商品核验', value: '商品核验' }, { label: '知识检索', value: '知识检索' }, { label: '用户', value: '用户' }, { label: '订单', value: '订单' }]
const filters = ref({ code: '', name: '', toolType: '', enabled: '' })
const rows = ref([])
const selected = ref([])
const loading = ref(false)
const saving = ref(false)
const source = ref('demo')
const editorOpen = ref(false)
const detailMode = ref(false)
const editor = ref(null)

function normalize(row) {
  return {
    ...row,
    id: row.id ?? Date.now(),
    code: row.code || row.toolCode || '',
    name: row.name || row.toolName || '',
    toolType: row.toolType || row.tool_type || row.type || '商品',
    callMethod: row.callMethod || row.call_method || 'SERVICE',
    serviceBean: row.serviceBean || row.service_bean || '',
    methodName: row.methodName || row.method_name || '',
    enabled: row.enabled === true || row.enabled === 1 || row.enabled === '1',
    sortOrder: Number(row.sortOrder ?? row.sort_order ?? 0),
    updatedAt: row.updatedAt || row.updated_at || '—',
    description: row.description || '',
    parametersSchema: row.parametersSchema || row.parameters_schema || '{}',
    resultSchema: row.resultSchema || row.result_schema || '{}'
  }
}

function fallbackRows() {
  try {
    const stored = JSON.parse(localStorage.getItem('aidaogou_admin_function_tools') || 'null')
    return Array.isArray(stored) && stored.length ? stored.map(normalize) : demoTools.map(normalize)
  } catch {
    return demoTools.map(normalize)
  }
}

function applyFilters(list) {
  const code = filters.value.code.trim().toLowerCase()
  const name = filters.value.name.trim().toLowerCase()
  return list
    .filter(row => (!code || row.code.toLowerCase().includes(code)) && (!name || row.name.toLowerCase().includes(name)) && (!filters.value.toolType || row.toolType === filters.value.toolType) && (filters.value.enabled === '' || String(row.enabled ? 1 : 0) === filters.value.enabled))
    .sort((a, b) => a.sortOrder - b.sortOrder || a.id - b.id)
}

async function loadRows() {
  loading.value = true
  try {
    const response = await http.get('/admin/function-tools', { params: filters.value })
    if (!Array.isArray(response?.data?.data)) throw new Error('invalid response')
    rows.value = response.data.data.map(normalize)
    source.value = 'database'
  } catch {
    rows.value = applyFilters(fallbackRows())
    source.value = 'demo'
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  filters.value = { code: '', name: '', toolType: '', enabled: '' }
  loadRows()
}

function blankEditor(row = null) {
  return row ? { ...row } : {
    id: null,
    code: 'PRODUCT_SELECT_BY_ID',
    name: '商品详情查询工具',
    toolType: '商品',
    callMethod: 'Spring Service',
    serviceBean: 'productService',
    methodName: 'selectById',
    enabled: true,
    sortOrder: rows.value.length + 1,
    description: '根据商品ID查询商品基础信息，供导购 Agent 获取真实商品价格和状态。',
    parametersSchema: '{"type":"object","properties":{"id":{"type":"integer","description":"商品ID"}},"required":["id"]}',
    resultSchema: '{"type":"object","properties":{"id":{"type":"integer"},"name":{"type":"string"},"price":{"type":"number"},"status":{"type":"string"},"isRecommend":{"type":"integer"}}}'
  }
}

function openEditor(row = null, readonly = false) {
  editor.value = blankEditor(row)
  detailMode.value = readonly
  editorOpen.value = true
}

function localSave(item) {
  const all = fallbackRows()
  const index = all.findIndex(row => row.id === item.id)
  if (index >= 0) all.splice(index, 1, item)
  else all.push(item)
  localStorage.setItem('aidaogou_admin_function_tools', JSON.stringify(all))
}

async function saveTool() {
  if (!editor.value?.code?.trim() || !editor.value?.name?.trim() || !editor.value?.serviceBean?.trim() || !editor.value?.methodName?.trim()) {
    ElMessage.warning('请填写工具编码、工具名称、Service Bean 和方法名')
    return
  }
  saving.value = true
  const payload = { ...editor.value, sortOrder: Number(editor.value.sortOrder || 0), enabled: Boolean(editor.value.enabled) }
  try {
    const response = editor.value.id ? await http.put('/admin/function-tools/' + editor.value.id, payload) : await http.post('/admin/function-tools', payload)
    const saved = normalize(response?.data?.data)
    localSave(saved)
    editorOpen.value = false
    await loadRows()
    ElMessage.success('Function Tool 已保存到数据库')
  } catch (error) {
    const saved = normalize({ ...payload, id: editor.value.id || Date.now(), updatedAt: new Date().toLocaleString('zh-CN', { hour12: false }).replaceAll('/', '-') })
    localSave(saved)
    editorOpen.value = false
    await loadRows()
    ElMessage.warning(error?.response ? (error.response.data?.message || '后端保存失败，已保留本地演示配置') : '后端未连接，已保存到本地演示配置')
  } finally {
    saving.value = false
  }
}

async function removeTool(row) {
  try {
    await ElMessageBox.confirm('确定删除工具“' + row.name + '”吗？', '删除 Function Tool', { type: 'warning' })
    try { await http.delete('/admin/function-tools/' + row.id) } catch (_) {}
    rows.value = rows.value.filter(item => item.id !== row.id)
    localStorage.setItem('aidaogou_admin_function_tools', JSON.stringify(fallbackRows().filter(item => item.id !== row.id)))
    ElMessage.success('工具已删除')
  } catch (_) {
    // Cancelled by the operator.
  }
}

async function removeSelected() {
  if (!selected.value.length) return ElMessage.info('请先选择要删除的工具')
  try {
    await ElMessageBox.confirm('确定删除选中的 ' + selected.value.length + ' 个工具吗？', '批量删除 Function Tool', { type: 'warning' })
    for (const row of selected.value) {
      try { await http.delete('/admin/function-tools/' + row.id) } catch (_) {}
    }
    const ids = new Set(selected.value.map(row => row.id))
    rows.value = rows.value.filter(row => !ids.has(row.id))
    localStorage.setItem('aidaogou_admin_function_tools', JSON.stringify(fallbackRows().filter(row => !ids.has(row.id))))
    selected.value = []
    ElMessage.success('选中工具已删除')
  } catch (_) {
    // Cancelled by the operator.
  }
}

onMounted(loadRows)
</script>

<template>
  <div class="function-tool-management">
    <div class="ref-title function-tool-title">
      <div>
        <h1>Function Tool 工具中心</h1>
        <p>维护 AI Agent 可识别的商城业务工具，统一管理工具编码、调用方式、入参 Schema 和出参 Schema。</p>
      </div>
      <el-button type="primary" @click="openEditor()">新增工具</el-button>
    </div>

    <div class="ref-filter function-tool-filter">
      <el-input v-model="filters.code" clearable placeholder="请输入工具编码" @keyup.enter="loadRows"><template #prefix><el-icon><Search /></el-icon></template></el-input>
      <el-input v-model="filters.name" clearable placeholder="请输入工具名称" @keyup.enter="loadRows"><template #prefix><el-icon><Search /></el-icon></template></el-input>
      <el-select v-model="filters.toolType" clearable placeholder="工具类型" @change="loadRows"><el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" /></el-select>
      <el-select v-model="filters.enabled" clearable placeholder="状态" @change="loadRows"><el-option label="全部状态" value="" /><el-option label="启用" value="1" /><el-option label="停用" value="0" /></el-select>
      <el-button type="primary" plain @click="loadRows">查询</el-button>
      <el-button @click="resetFilters">重置</el-button>
      <el-button type="danger" plain @click="removeSelected">批量删除</el-button>
    </div>

    <div class="panel ref-table function-tool-table" v-loading="loading">
      <el-table :data="rows" row-key="id" table-layout="fixed" @selection-change="selected = $event">
        <el-table-column type="selection" width="48" />
        <el-table-column label="工具编码" width="220" prop="code" show-overflow-tooltip />
        <el-table-column label="工具名称" width="188" prop="name" show-overflow-tooltip />
        <el-table-column label="类型" width="90"><template #default="scope"><el-tag size="small" type="info">{{ scope.row.toolType }}</el-tag></template></el-table-column>
        <el-table-column label="调用方式" width="110" prop="callMethod" />
        <el-table-column label="Service Bean" width="190" prop="serviceBean" show-overflow-tooltip />
        <el-table-column label="方法名" width="180" prop="methodName" show-overflow-tooltip />
        <el-table-column label="状态" width="80"><template #default="scope"><el-tag size="small" :type="scope.row.enabled ? 'success' : 'info'">{{ scope.row.enabled ? '启用' : '停用' }}</el-tag></template></el-table-column>
        <el-table-column label="排序" width="70" prop="sortOrder" />
        <el-table-column label="更新时间" width="160" prop="updatedAt" show-overflow-tooltip />
        <el-table-column label="操作" width="172" fixed="right"><template #default="scope"><el-button text type="primary" @click="openEditor(scope.row, true)">详情</el-button><el-button circle type="primary" title="编辑" @click="openEditor(scope.row)"><el-icon><Edit /></el-icon></el-button><el-button circle type="danger" title="删除" @click="removeTool(scope.row)"><el-icon><Delete /></el-icon></el-button></template></el-table-column>
        <template #empty><el-empty description="暂无 Function Tool" /></template>
      </el-table>
      <div class="function-tool-pagination"><el-pagination background layout="prev, pager, next" :total="rows.length || 1" :page-size="10" :hide-on-single-page="false" /></div>
    </div>

    <el-dialog v-model="editorOpen" :title="detailMode ? '工具详情' : (editor?.id ? '编辑工具' : '新增工具')" width="780px" destroy-on-close>
      <el-form v-if="editor" :model="editor" label-position="top" class="function-tool-form">
        <div class="function-tool-form-grid"><el-form-item label="工具编码" required><el-input v-model="editor.code" :disabled="detailMode" /></el-form-item><el-form-item label="工具名称" required><el-input v-model="editor.name" :disabled="detailMode" /></el-form-item><el-form-item label="工具类型" required><el-select v-model="editor.toolType" :disabled="detailMode"><el-option v-for="item in typeOptions.slice(1)" :key="item.value" :label="item.label" :value="item.value" /></el-select></el-form-item><el-form-item label="调用方式"><el-input v-model="editor.callMethod" :disabled="detailMode" /></el-form-item><el-form-item label="Service Bean" required><el-input v-model="editor.serviceBean" :disabled="detailMode" /></el-form-item><el-form-item label="方法名" required><el-input v-model="editor.methodName" :disabled="detailMode" /></el-form-item><el-form-item label="排序"><el-input-number v-model="editor.sortOrder" :disabled="detailMode" :min="0" :max="999" /></el-form-item><el-form-item label="状态"><el-switch v-model="editor.enabled" :disabled="detailMode" active-text="启用" inactive-text="停用" /></el-form-item></div>
        <el-form-item label="工具说明"><el-input v-model="editor.description" :disabled="detailMode" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="入参 Schema"><el-input v-model="editor.parametersSchema" :disabled="detailMode" type="textarea" :rows="4" /></el-form-item>
        <el-form-item label="出参 Schema"><el-input v-model="editor.resultSchema" :disabled="detailMode" type="textarea" :rows="4" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="editorOpen = false">关闭</el-button><el-button v-if="!detailMode" type="primary" :loading="saving" @click="saveTool">保存工具</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>
.function-tool-title{min-height:76px}.function-tool-filter{grid-template-columns:minmax(170px,1.1fr) minmax(170px,1.1fr) 150px 140px auto auto auto}.function-tool-table{margin-top:16px;overflow:hidden}.function-tool-table :deep(.el-table){width:100%;--el-table-header-bg-color:#f8fafc;--el-table-row-hover-bg-color:#f5fbff}.function-tool-table :deep(.el-table__header-wrapper table),.function-tool-table :deep(.el-table__body-wrapper table){width:100%!important;table-layout:fixed!important}.function-tool-table :deep(.el-table th.el-table__cell){font-weight:600;color:#68788a}.function-tool-table :deep(.el-table .cell){white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.function-tool-table :deep(.el-button.is-circle){width:28px;height:28px;padding:0;margin-right:2px}.function-tool-pagination{display:flex;justify-content:flex-start;padding:16px 4px 2px}.function-tool-form-grid{display:grid;grid-template-columns:1fr 1fr;gap:0 18px}.function-tool-form-grid .el-select,.function-tool-form-grid .el-input-number{width:100%}@media(max-width:1350px){.function-tool-table :deep(.el-table col:nth-child(1)){width:38px!important}.function-tool-table :deep(.el-table col:nth-child(2)){width:110px!important}.function-tool-table :deep(.el-table col:nth-child(3)){width:100px!important}.function-tool-table :deep(.el-table col:nth-child(4)){width:55px!important}.function-tool-table :deep(.el-table col:nth-child(5)){width:72px!important}.function-tool-table :deep(.el-table col:nth-child(6)){width:100px!important}.function-tool-table :deep(.el-table col:nth-child(7)){width:90px!important}.function-tool-table :deep(.el-table col:nth-child(8)){width:55px!important}.function-tool-table :deep(.el-table col:nth-child(9)){width:45px!important}.function-tool-table :deep(.el-table col:nth-child(10)){width:95px!important}.function-tool-table :deep(.el-table col:nth-child(11)){width:170px!important}}@media(max-width:1100px){.function-tool-filter{grid-template-columns:1fr 1fr}.function-tool-table{overflow:auto}}@media(max-width:700px){.function-tool-form-grid{grid-template-columns:1fr}}
</style>
