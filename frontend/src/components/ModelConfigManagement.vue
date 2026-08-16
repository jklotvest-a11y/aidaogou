<script setup>
import { onMounted, ref } from 'vue'
import { Delete, Edit, Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { http } from '../api'

const demoConfigs = [
  { id: 1, name: '百炼商品向量', provider: 'BAILIAN', modelName: 'text-embedding-v4', modelType: 'EMBEDDING', endpoint: 'https://dashscope.aliyuncs.com/compatible-mode/v1', temperature: null, maxOutputTokens: null, enabled: true, usageDescription: '向量模型：商品知识切片、参数和 FAQ 检索', apiKeyConfigured: false, apiKeyMasked: '未配置', updatedAt: '2026-07-30 15:56:54' },
  { id: 2, name: 'MiniMax 智能导购', provider: 'MINIMAX', modelName: 'MiniMax-M2.7', modelType: 'CHAT', endpoint: 'https://api.minimaxi.com/v1', temperature: 0.7, maxOutputTokens: 2048, enabled: true, usageDescription: '对话模型：智能导购、商品问答与 Agent 工具调用', apiKeyConfigured: false, apiKeyMasked: '未配置', updatedAt: '2026-07-30 15:56:42' }
]

const providerOptions = [
  { label: '全部供应商', value: '' },
  { label: '阿里云百炼', value: 'BAILIAN' },
  { label: 'MiniMax', value: 'MINIMAX' },
  { label: 'DeepSeek', value: 'DEEPSEEK' }
]
const typeOptions = [
  { label: '语言 / Agent', value: 'CHAT' },
  { label: '向量 Embedding', value: 'EMBEDDING' }
]
const filters = ref({ provider: '', modelName: '', enabled: '' })
const configs = ref([])
const loading = ref(false)
const source = ref('demo')
const editorOpen = ref(false)
const saving = ref(false)
const editor = ref(null)
const authRedirecting = ref(false)

function isAuthFailure(error) {
  return [401, 403].includes(error?.response?.status)
}

function returnToAdminLogin() {
  if (authRedirecting.value) return
  authRedirecting.value = true
  localStorage.removeItem('aidaogou_token')
  localStorage.removeItem('aidaogou_role')
  ElMessage.error('管理员登录已失效或没有权限，请重新登录；本次配置未保存。')
  window.setTimeout(() => window.location.assign('/manager/modelConfig'), 800)
}

function normalizeConfig(row) {
  const enabled = row.enabled === true || row.enabled === 1 || row.enabled === '1'
  return {
    ...row,
    id: row.id ?? Date.now(),
    name: row.name || row.provider || '模型配置',
    provider: row.provider || 'MINIMAX',
    modelName: row.modelName || row.model_name || '—',
    modelType: row.modelType || row.model_type || 'CHAT',
    endpoint: row.endpoint || '—',
    temperature: row.temperature === null || row.temperature === undefined || row.temperature === '' ? null : Number(row.temperature),
    maxOutputTokens: row.maxOutputTokens ?? row.max_output_tokens ?? null,
    enabled,
    usageDescription: row.usageDescription || row.usage_description || row.description || '—',
    apiKeyConfigured: Boolean(row.apiKeyConfigured),
    apiKeyMasked: row.apiKeyMasked || (row.apiKeyConfigured ? '••••••••' : '未配置'),
    updatedAt: row.updatedAt || row.updated_at || row.createdAt || row.created_at || '—'
  }
}

function providerLabel(provider) {
  return provider === 'BAILIAN' ? '阿里云百炼' : provider === 'DEEPSEEK' ? 'DeepSeek' : 'MiniMax'
}

function typeLabel(type) {
  return type === 'EMBEDDING' ? '向量' : '对话'
}

function fallbackRows() {
  const saved = localStorage.getItem('aidaogou_admin_model_configs')
  if (!saved) return demoConfigs.map(normalizeConfig)
  try {
    const parsed = JSON.parse(saved)
    return Array.isArray(parsed) && parsed.length ? parsed.map(normalizeConfig) : demoConfigs.map(normalizeConfig)
  } catch {
    return demoConfigs.map(normalizeConfig)
  }
}

async function loadConfigs() {
  loading.value = true
  try {
    const response = await http.get('/admin/model-configs')
    if (!Array.isArray(response?.data?.data)) throw new Error('invalid response')
    configs.value = response.data.data.map(normalizeConfig)
    source.value = 'database'
  } catch (error) {
    if (isAuthFailure(error)) {
      configs.value = []
      source.value = 'auth'
      returnToAdminLogin()
      return
    }
    const provider = filters.value.provider.trim().toLowerCase()
    const keyword = filters.value.modelName.trim().toLowerCase()
    configs.value = fallbackRows().filter(row =>
      (!provider || providerLabel(row.provider).toLowerCase().includes(provider) || row.provider.toLowerCase().includes(provider)) &&
      (!keyword || (row.modelName + ' ' + row.name).toLowerCase().includes(keyword)) &&
      (!filters.value.enabled || (filters.value.enabled === '1' ? row.enabled : !row.enabled))
    )
    source.value = 'demo'
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  filters.value = { provider: '', modelName: '', enabled: '' }
  loadConfigs()
}

function newEditor() {
  return {
    id: null, name: 'MiniMax 智能导购', provider: 'MINIMAX', modelName: 'MiniMax-M2.7', modelType: 'CHAT',
    endpoint: 'https://api.minimaxi.com/v1', temperature: 0.7, maxOutputTokens: 2048,
    usageDescription: '对话模型：智能导购、商品问答与 Agent 工具调用', apiKey: '', apiKeyConfigured: false, enabled: true
  }
}

function openEditor(row = null) {
  editor.value = row ? { ...row, apiKey: '' } : newEditor()
  editorOpen.value = true
}

function chooseProvider() {
  if (editor.value.provider === 'BAILIAN') {
    editor.value.modelType = 'EMBEDDING'
    editor.value.modelName = 'text-embedding-v4'
    editor.value.endpoint = 'https://dashscope.aliyuncs.com/compatible-mode/v1'
    editor.value.temperature = null
    editor.value.maxOutputTokens = null
    editor.value.usageDescription = '向量模型：商品知识切片、参数和 FAQ 检索'
  } else if (editor.value.provider === 'DEEPSEEK') {
    editor.value.modelType = 'CHAT'
    editor.value.modelName = 'deepseek-chat'
    editor.value.endpoint = 'https://api.deepseek.com/v1'
    editor.value.temperature = 0.7
    editor.value.maxOutputTokens = 2048
    editor.value.usageDescription = '对话模型：智能导购、商品问答与 Agent 工具调用'
  } else {
    editor.value.modelType = 'CHAT'
    editor.value.modelName = 'MiniMax-M2.7'
    editor.value.endpoint = 'https://api.minimaxi.com/v1'
    editor.value.temperature = 0.7
    editor.value.maxOutputTokens = 2048
    editor.value.usageDescription = '对话模型：智能导购、商品问答与 Agent 工具调用'
  }
}

function localSave(item) {
  const all = fallbackRows()
  const index = all.findIndex(row => row.id === item.id)
  if (index >= 0) all.splice(index, 1, item)
  else all.push(item)
  localStorage.setItem('aidaogou_admin_model_configs', JSON.stringify(all))
}

async function saveConfig() {
  if (!editor.value?.name?.trim() || !editor.value?.modelName?.trim() || !editor.value?.endpoint?.trim()) {
    ElMessage.warning('请填写配置名称、模型名称和接口地址')
    return
  }
  saving.value = true
  const payload = { ...editor.value, temperature: editor.value.temperature === null || editor.value.temperature === '' ? null : Number(editor.value.temperature), maxOutputTokens: editor.value.maxOutputTokens === null || editor.value.maxOutputTokens === '' ? null : Number(editor.value.maxOutputTokens) }
  try {
    const response = editor.value.id
      ? await http.put('/admin/model-configs/' + editor.value.id, payload)
      : await http.post('/admin/model-configs', payload)
    const saved = normalizeConfig(response?.data?.data)
    localSave(saved)
    await loadConfigs()
    editorOpen.value = false
    ElMessage.success('模型配置已加密保存')
  } catch (error) {
    if (isAuthFailure(error)) {
      returnToAdminLogin()
      return
    }
    const saved = normalizeConfig({ ...payload, id: editor.value.id || Date.now(), apiKeyConfigured: Boolean(payload.apiKey), apiKeyMasked: payload.apiKey ? '••••••••' : (editor.value.apiKeyMasked || '未配置'), updatedAt: new Date().toLocaleString('zh-CN', { hour12: false }).replaceAll('/', '-') })
    localSave(saved)
    await loadConfigs()
    editorOpen.value = false
    ElMessage.warning(error?.response ? (error.response.data?.message || '后端保存失败，已保留本地演示配置') : '后端未连接，已保存到本地演示配置')
  } finally {
    saving.value = false
  }
}

async function removeConfig(row) {
  try {
    await ElMessageBox.confirm('确定删除“' + row.modelName + '”配置吗？', '删除模型配置', { type: 'warning' })
    try {
      await http.delete('/admin/model-configs/' + row.id)
    } catch {
      // Local demo mode keeps the list usable when the backend is offline.
    }
    const all = fallbackRows().filter(item => item.id !== row.id)
    localStorage.setItem('aidaogou_admin_model_configs', JSON.stringify(all))
    configs.value = configs.value.filter(item => item.id !== row.id)
    ElMessage.success('模型配置已删除')
  } catch {
    // Cancelled by the operator.
  }
}

onMounted(loadConfigs)
</script>

<template>
  <div class="model-management">
    <div class="ref-title model-title">
      <div>
        <h1>AI 模型配置</h1>
        <p>维护商品导购、商品问答、评价分析和运营报告使用的大模型连接参数。</p>
      </div>
      <div class="model-title-actions">
        <el-tag :type="source === 'database' ? 'success' : source === 'auth' ? 'danger' : 'info'">{{ source === 'database' ? '数据库数据' : source === 'auth' ? '登录已失效' : '演示数据' }}</el-tag>
        <el-button type="primary" @click="openEditor()">新增模型</el-button>
      </div>
    </div>
    <div class="ref-filter model-filter">
      <el-input v-model="filters.provider" clearable placeholder="请输入供应商" @keyup.enter="loadConfigs"><template #prefix><el-icon><Search /></el-icon></template></el-input>
      <el-input v-model="filters.modelName" clearable placeholder="请输入模型名称" @keyup.enter="loadConfigs"><template #prefix><el-icon><Search /></el-icon></template></el-input>
      <el-select v-model="filters.enabled" clearable placeholder="启用状态" @change="loadConfigs"><el-option label="全部状态" value="" /><el-option label="启用" value="1" /><el-option label="停用" value="0" /></el-select>
      <el-button type="primary" plain @click="loadConfigs">查询</el-button>
      <el-button @click="resetFilters"><el-icon><Refresh /></el-icon>重置</el-button>
      <el-button type="danger" plain @click="ElMessage.info('请使用编辑或删除操作维护模型')">批量删除</el-button>
    </div>
    <div class="panel ref-table model-table" v-loading="loading">
      <el-table :data="configs" row-key="id" table-layout="fixed">
        <el-table-column type="selection" width="38" />
        <el-table-column label="供应商" width="80"><template #default="scope">{{ providerLabel(scope.row.provider) }}</template></el-table-column>
        <el-table-column label="模型名称" width="115" prop="modelName" show-overflow-tooltip />
        <el-table-column label="类型" width="58"><template #default="scope"><el-tag size="small" effect="light" :type="scope.row.modelType === 'EMBEDDING' ? 'warning' : 'primary'">{{ typeLabel(scope.row.modelType) }}</el-tag></template></el-table-column>
        <el-table-column label="接口地址" width="126" prop="endpoint" show-overflow-tooltip />
        <el-table-column label="温度" width="50"><template #default="scope">{{ scope.row.temperature ?? '—' }}</template></el-table-column>
        <el-table-column label="最大输出" width="65"><template #default="scope">{{ scope.row.maxOutputTokens ?? '—' }}</template></el-table-column>
        <el-table-column label="状态" width="58"><template #default="scope"><el-tag size="small" :type="scope.row.enabled ? 'success' : 'info'">{{ scope.row.enabled ? '启用' : '停用' }}</el-tag></template></el-table-column>
        <el-table-column label="用途说明" width="128" prop="usageDescription" show-overflow-tooltip />
        <el-table-column label="更新时间" width="110" prop="updatedAt" show-overflow-tooltip />
        <el-table-column label="操作" width="100" fixed="right"><template #default="scope"><el-button circle type="primary" @click="openEditor(scope.row)" title="编辑"><el-icon><Edit /></el-icon></el-button><el-button circle type="danger" @click="removeConfig(scope.row)" title="删除"><el-icon><Delete /></el-icon></el-button></template></el-table-column>
        <template #empty><el-empty description="暂无模型配置" /></template>
      </el-table>
      <div class="model-pagination"><span>共 {{ configs.length }} 条模型配置</span><el-pagination background layout="prev, pager, next" :total="configs.length || 1" :page-size="10" :hide-on-single-page="false" /></div>
    </div>
    <el-dialog v-model="editorOpen" :title="editor?.id ? '编辑模型配置' : '新增模型配置'" width="760px" destroy-on-close>
      <el-form v-if="editor" :model="editor" label-width="100px" class="model-form">
        <div class="model-form-row"><el-form-item label="配置名称" required><el-input v-model="editor.name" placeholder="例如：MiniMax 智能导购" /></el-form-item><el-form-item label="供应商" required><el-select v-model="editor.provider" @change="chooseProvider"><el-option v-for="item in providerOptions.slice(1)" :key="item.value" :label="item.label" :value="item.value" /></el-select></el-form-item></div>
        <div class="model-form-row"><el-form-item label="模型名称" required><el-input v-model="editor.modelName" /></el-form-item><el-form-item label="模型类型"><el-select v-model="editor.modelType"><el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" /></el-select></el-form-item></div>
        <el-form-item label="接口地址" required><el-input v-model="editor.endpoint" placeholder="https://..." /></el-form-item>
        <div class="model-form-row"><el-form-item label="温度"><el-input-number v-model="editor.temperature" :min="0" :max="2" :step="0.1" :precision="2" controls-position="right" /><span class="model-form-hint">向量模型可留空</span></el-form-item><el-form-item label="最大输出"><el-input-number v-model="editor.maxOutputTokens" :min="1" :max="128000" :step="256" controls-position="right" /></el-form-item></div>
        <el-form-item label="用途说明"><el-input v-model="editor.usageDescription" type="textarea" :rows="2" maxlength="500" show-word-limit /></el-form-item>
        <el-form-item :label="editor.apiKeyConfigured ? '更新 API Key（留空保持不变）' : 'API Key'"><el-input v-model="editor.apiKey" show-password type="password" placeholder="仅保存时提交，之后不会再次展示" /></el-form-item>
        <el-form-item label="状态"><el-switch v-model="editor.enabled" active-text="启用" inactive-text="停用" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="editorOpen = false">取消</el-button><el-button type="primary" :loading="saving" @click="saveConfig">加密保存</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>
.model-title{min-height:76px}.model-title-actions{display:flex;align-items:center;gap:14px}.model-filter{grid-template-columns:minmax(170px,1.35fr) minmax(170px,1.35fr) 140px auto auto auto}.model-table{margin-top:16px;overflow:hidden}.model-table :deep(.el-table){width:100%;--el-table-header-bg-color:#f8fafc;--el-table-row-hover-bg-color:#f5fbff}.model-table :deep(.el-table__header-wrapper table),.model-table :deep(.el-table__body-wrapper table){width:100%!important;table-layout:fixed!important}.model-table :deep(.el-table th.el-table__cell){font-weight:600;color:#68788a}.model-table :deep(.el-table th.el-table__cell>.cell),.model-table :deep(.el-table td.el-table__cell>.cell){padding-left:6px;padding-right:6px}.model-table :deep(.el-table .cell){white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.model-table :deep(.el-button.is-circle){width:28px;height:28px;padding:0;margin-right:3px}.model-table :deep(.el-button+.el-button){margin-left:2px}.model-pagination{display:flex;align-items:center;justify-content:space-between;padding:16px 4px 2px;color:#8a98a8;font-size:13px}.model-form-row{display:grid;grid-template-columns:1fr 1fr;gap:16px}.model-form-row .el-select,.model-form-row .el-input-number{width:100%}.model-form-hint{display:block;margin-top:4px;color:#9aa7b4;font-size:12px}@media(max-width:1100px){.model-filter{grid-template-columns:1fr 1fr}.model-table{overflow:auto}.model-pagination{min-width:930px}}@media(max-width:700px){.model-title{align-items:flex-start;gap:12px}.model-title-actions{flex-wrap:wrap}.model-form-row{grid-template-columns:1fr}}
</style>
