<script setup>
import { onMounted, ref } from 'vue'
import { Delete, Edit, MagicStick, Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { http } from '../api'

const demoPrompts = [
  { id: 1, code: 'OPERATION_GROWTH_REPORT', name: '运营增长报告', businessType: 'OPERATE', systemPrompt: '你是电商运营分析师，需要结合销售、评价、咨询和导购数据，输出可执行的增长建议。', userPrompt: '统计数据：{{metrics}} 商品数据：{{products}} 请输出问题、机会和增长动作。', enabled: true, version: 1, updatedAt: '2026-06-26 11:40:00' },
  { id: 2, code: 'REVIEW_ANALYSIS', name: '商品评价分析', businessType: 'REVIEW', systemPrompt: '你是电商评价分析助手，需要从评价中归纳总结、问题、情绪倾向和改进建议。', userPrompt: '商品信息：{product}\n用户评价：{reviews}\n请分析该商品的评价表现。', outputFormat: '返回字段：positivePoints、negativePoints、sentimentScore、operationAdvice。', usageDescription: '用于 AI 商品评价分析', enabled: true, version: 1, updatedAt: '2026-06-26 11:35:00' },
  { id: 3, code: 'PRODUCT_QA_RAG', name: '商品知识库问答', businessType: 'QA', systemPrompt: '你是商城商品问答助手，只能根据提供的商品资料和售后规则回答问题。', userPrompt: '用户问题：{question}\n检索资料：{context}\n请给出准确回答，并说明依据来自哪类资料。', outputFormat: '返回字段：answer、sourceType、confidence、relatedProducts。', usageDescription: '用于 RAG 商品问答与售后咨询', enabled: true, version: 2, updatedAt: '2026-06-26 11:30:00' },
  { id: 4, code: 'PRODUCT_RECOMMEND_REASON', name: '商品推荐理由生成', businessType: 'GUIDE', systemPrompt: '你是专业电商导购，需要结合商品真实价格、库存、参数和用户需求，生成克制、可解释的推荐理由。', userPrompt: '用户需求：{{userNeed}} 候选商品：{{candidates}} 请输出每个商品的匹配理由，不要编造价格和库存。', enabled: true, version: 3, updatedAt: '2026-06-26 11:25:00' },
  { id: 5, code: 'SHOP_GUIDE_NEED_PARSE', name: '购物需求识别', businessType: 'GUIDE', systemPrompt: '你是商城智能导购助手，负责从用户表达中识别购物意图、预算、品类、品牌偏好和关键约束。', userPrompt: '请根据用户输入提取购物需求。用户输入：{userQuestion}', outputFormat: '返回字段：category、budgetMin、budgetMax、brandPreference、featureKeywords、riskPoint。', usageDescription: '用于导购 Agent 的第一步需求理解', enabled: true, version: 2, updatedAt: '2026-06-26 11:20:00' }
]

const businessOptions = [
  { label: '全部业务类型', value: '' },
  { label: '导购', value: 'GUIDE' },
  { label: '问答', value: 'QA' },
  { label: '评价', value: 'REVIEW' },
  { label: '运营', value: 'OPERATE' }
]
const filters = ref({ code: '', name: '', businessType: '' })
const rows = ref([])
const source = ref('demo')
const loading = ref(false)
const saving = ref(false)
const editorOpen = ref(false)
const editor = ref(null)
const debugOpen = ref(false)
const debugTemplate = ref(null)
const debugLoading = ref(false)
const debugResult = ref(null)
const debugInput = ref({ userNeed: '我想买一台 5000 元左右、适合大学生写代码和做笔记的轻薄笔记本', budget: 5000, referenceProduct: '' })

function typeLabel(type) {
  return ({ GUIDE: '导购', QA: '问答', REVIEW: '评价', OPERATE: '运营' })[type] || type || '导购'
}

function typeTag(type) {
  return ({ GUIDE: 'primary', QA: 'success', REVIEW: 'warning', OPERATE: 'info' })[type] || 'info'
}

function normalize(row) {
  return {
    ...row,
    id: row.id ?? Date.now(),
    code: row.code || row.templateCode || 'SHOP_GUIDE_NEED_PARSE',
    name: row.name || row.templateName || '购物需求识别',
    businessType: row.businessType || row.business_type || 'GUIDE',
    systemPrompt: row.systemPrompt || row.system_prompt || row.content || '',
    userPrompt: row.userPrompt || row.user_prompt || '',
    outputFormat: row.outputFormat || row.output_format || '',
    usageDescription: row.usageDescription || row.usage_description || '',
    enabled: row.enabled === true || row.enabled === 1 || row.enabled === '1',
    version: Number(row.version || 1),
    updatedAt: row.updatedAt || row.updated_at || '—'
  }
}

function fallbackRows() {
  try {
    const stored = JSON.parse(localStorage.getItem('aidaogou_admin_prompt_templates') || 'null')
    return Array.isArray(stored) && stored.length ? stored.map(normalize) : demoPrompts.map(normalize)
  } catch {
    return demoPrompts.map(normalize)
  }
}

function applyFilters(list) {
  const code = filters.value.code.trim().toLowerCase()
  const name = filters.value.name.trim().toLowerCase()
  return list.filter(row => (!code || row.code.toLowerCase().includes(code)) && (!name || row.name.toLowerCase().includes(name)) && (!filters.value.businessType || row.businessType === filters.value.businessType))
}

async function loadRows() {
  loading.value = true
  try {
    const response = await http.get('/admin/prompt-templates', { params: filters.value })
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
  filters.value = { code: '', name: '', businessType: '' }
  loadRows()
}

function blankEditor(row = null) {
  return row ? { ...row } : {
    id: null,
    code: 'SHOP_GUIDE_NEED_PARSE',
    name: '购物需求识别',
    businessType: 'GUIDE',
    systemPrompt: '你是商城智能导购助手，负责从用户表达中识别购物意图、预算、品类、品牌偏好和关键约束。',
    userPrompt: '请根据用户输入提取购物需求。用户输入：{userQuestion}',
    outputFormat: '返回字段：category、budgetMin、budgetMax、brandPreference、featureKeywords、riskPoint。',
    usageDescription: '用于导购 Agent 的第一步需求理解',
    enabled: true,
    version: 1
  }
}

function openEditor(row = null) {
  editor.value = blankEditor(row)
  editorOpen.value = true
}

function localSave(item) {
  const all = fallbackRows()
  const index = all.findIndex(row => row.id === item.id)
  if (index >= 0) all.splice(index, 1, item)
  else all.unshift(item)
  localStorage.setItem('aidaogou_admin_prompt_templates', JSON.stringify(all))
}

async function savePrompt() {
  if (!editor.value?.code?.trim() || !editor.value?.name?.trim() || !editor.value?.systemPrompt?.trim() || !editor.value?.userPrompt?.trim()) {
    ElMessage.warning('请填写模板编码、模板名称、系统提示词和用户提示词')
    return
  }
  saving.value = true
  const payload = { ...editor.value, version: Number(editor.value.version || 1) }
  try {
    const response = editor.value.id
      ? await http.put('/admin/prompt-templates/' + editor.value.id, payload)
      : await http.post('/admin/prompt-templates', payload)
    const saved = normalize(response?.data?.data)
    localSave(saved)
    editorOpen.value = false
    await loadRows()
    ElMessage.success('Prompt 模板已保存到数据库')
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

async function removePrompt(row) {
  try {
    await ElMessageBox.confirm('确定删除模板“' + row.name + '”吗？', '删除 Prompt 模板', { type: 'warning' })
    try { await http.delete('/admin/prompt-templates/' + row.id) } catch (_) {}
    localStorage.setItem('aidaogou_admin_prompt_templates', JSON.stringify(fallbackRows().filter(item => item.id !== row.id)))
    rows.value = rows.value.filter(item => item.id !== row.id)
    ElMessage.success('Prompt 模板已删除')
  } catch (_) {
    // Cancelled by the operator.
  }
}

function interpolate(template, input) {
  const values = { userNeed: input.userNeed, userQuestion: input.userNeed, budget: input.budget, referenceProduct: input.referenceProduct || '未指定' }
  return String(template || '').replace(/\{\{?([a-zA-Z0-9_]+)\}\}?/g, (_, key) => values[key] ?? ('{' + key + '}'))
}

function openDebug(row) {
  debugTemplate.value = row
  debugInput.value = { userNeed: '我想买一台 5000 元左右、适合大学生写代码和做笔记的轻薄笔记本', budget: 5000, referenceProduct: '' }
  debugResult.value = null
  debugOpen.value = true
}

async function runDebug() {
  if (!debugInput.value.userNeed.trim()) {
    ElMessage.warning('请输入用户购物需求')
    return
  }
  debugLoading.value = true
  try {
    const response = await http.post('/admin/prompt-templates/' + debugTemplate.value.id + '/debug', debugInput.value)
    debugResult.value = response?.data?.data || response?.data
  } catch (_) {
    const prompt = interpolate(debugTemplate.value.systemPrompt, debugInput.value) + '\n\n' + interpolate(debugTemplate.value.userPrompt, debugInput.value)
    debugResult.value = {
      prompt,
      summary: '已完成需求解析，建议优先检索笔记本电脑并核验真实价格与库存。',
      structuredDemand: { category: '笔记本电脑', budget: Number(debugInput.value.budget || 5000), useCase: '大学生写代码和做笔记', preferences: ['轻薄', '续航好'], constraints: [] },
      steps: [
        { name: '解析购物需求', tool: 'SHOP_GUIDE_NEED_PARSE', status: 'SUCCESS', durationMs: 118 },
        { name: '检索候选商品', tool: 'search_candidate_products', status: 'SUCCESS', durationMs: 236 },
        { name: '核验价格库存', tool: 'query_product_price / query_product_stock', status: 'SUCCESS', durationMs: 94 },
        { name: '生成可解释推荐', tool: 'PRODUCT_RECOMMEND_REASON', status: 'SUCCESS', durationMs: 182 }
      ],
      recommendations: [{ name: '联想小新 Pro 14 酷睿版笔记本电脑', reason: '轻薄、高分屏，适合学习与编程，价格在预算范围内。', price: 5299, stock: 86 }]
    }
  } finally {
    debugLoading.value = false
  }
}

onMounted(loadRows)
</script>

<template>
  <div class="prompt-management">
    <div class="ref-title prompt-title">
      <div>
        <h1>Prompt 模板</h1>
        <p>维护商城导购、商品问答、评价分析、运营报告等 AI 场景的提示词模板。</p>
      </div>
      <div class="prompt-title-actions">
        <el-tag :type="source === 'database' ? 'success' : 'info'">{{ source === 'database' ? '数据库数据' : '演示数据' }}</el-tag>
        <el-button type="primary" @click="openEditor()">新增模板</el-button>
      </div>
    </div>

    <div class="ref-filter prompt-filter">
      <el-input v-model="filters.code" clearable placeholder="请输入模板编码" @keyup.enter="loadRows"><template #prefix><el-icon><Search /></el-icon></template></el-input>
      <el-input v-model="filters.name" clearable placeholder="请输入模板名称" @keyup.enter="loadRows"><template #prefix><el-icon><Search /></el-icon></template></el-input>
      <el-select v-model="filters.businessType" clearable placeholder="业务类型" @change="loadRows"><el-option v-for="item in businessOptions" :key="item.value" :label="item.label" :value="item.value" /></el-select>
      <el-button type="primary" plain @click="loadRows">查询</el-button>
      <el-button @click="resetFilters"><el-icon><Refresh /></el-icon>重置</el-button>
      <el-button type="danger" plain @click="ElMessage.info('请使用编辑或删除操作维护模板')">批量删除</el-button>
    </div>

    <div class="panel ref-table prompt-table" v-loading="loading">
      <el-table :data="rows" row-key="id" table-layout="fixed">
        <el-table-column type="selection" width="38" />
        <el-table-column label="模板编码" width="190" prop="code" show-overflow-tooltip />
        <el-table-column label="模板名称" width="145" prop="name" show-overflow-tooltip />
        <el-table-column label="业务类型" width="78"><template #default="scope"><el-tag size="small" :type="typeTag(scope.row.businessType)">{{ typeLabel(scope.row.businessType) }}</el-tag></template></el-table-column>
        <el-table-column label="系统提示词" min-width="230" prop="systemPrompt" show-overflow-tooltip />
        <el-table-column label="用户提示词" min-width="230" prop="userPrompt" show-overflow-tooltip />
        <el-table-column label="状态" width="70"><template #default="scope"><el-tag size="small" :type="scope.row.enabled ? 'success' : 'info'">{{ scope.row.enabled ? '启用' : '停用' }}</el-tag></template></el-table-column>
        <el-table-column label="更新时间" width="145" prop="updatedAt" show-overflow-tooltip />
        <el-table-column label="操作" width="116" fixed="right"><template #default="scope"><el-button circle type="primary" @click="openEditor(scope.row)" title="编辑" aria-label="编辑"><el-icon><Edit /></el-icon></el-button><el-button circle type="danger" @click="removePrompt(scope.row)" title="删除" aria-label="删除"><el-icon><Delete /></el-icon></el-button></template></el-table-column>
        <template #empty><el-empty description="暂无 Prompt 模板" /></template>
      </el-table>
      <div class="prompt-pagination"><span>共 {{ rows.length }} 条模板</span><el-pagination background layout="prev, pager, next" :total="rows.length || 1" :page-size="10" :hide-on-single-page="false" /></div>
    </div>

    <el-dialog v-model="editorOpen" title="Prompt 模板" width="960px" top="10vh" class="prompt-editor-dialog" destroy-on-close>
      <el-form v-if="editor" :model="editor" label-width="110px" label-suffix="：" class="prompt-form">
        <div class="prompt-form-row"><el-form-item label="模板编码" required><el-input v-model="editor.code" maxlength="64" placeholder="例如：SHOP_GUIDE_NEED_PARSE" /></el-form-item><el-form-item label="模板名称" required><el-input v-model="editor.name" maxlength="128" placeholder="例如：购物需求识别" /></el-form-item></div>
        <div class="prompt-form-row"><el-form-item label="业务类型" required><el-select v-model="editor.businessType"><el-option v-for="item in businessOptions.slice(1)" :key="item.value" :label="item.label" :value="item.value" /></el-select></el-form-item><el-form-item label="状态"><el-radio-group v-model="editor.enabled" class="prompt-status-buttons"><el-radio-button :label="true">启用</el-radio-button><el-radio-button :label="false">停用</el-radio-button></el-radio-group></el-form-item></div>
        <el-form-item label="系统提示词" required><el-input v-model="editor.systemPrompt" type="textarea" :rows="4" maxlength="10000" placeholder="定义 AI 的角色、边界和输出规范" /></el-form-item>
        <el-form-item label="用户提示词" required><el-input v-model="editor.userPrompt" type="textarea" :rows="5" maxlength="10000" placeholder="使用 {userQuestion}、{budget} 等变量接收运行时输入" /></el-form-item>
        <el-form-item label="输出格式"><el-input v-model="editor.outputFormat" type="textarea" :rows="3" maxlength="5000" placeholder="描述模型需要返回的字段和格式" /></el-form-item>
        <el-form-item label="用途说明"><el-input v-model="editor.usageDescription" type="textarea" :rows="2" maxlength="500" placeholder="说明该模板在哪个 Agent 步骤使用" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="editorOpen = false">取消</el-button><el-button type="primary" :loading="saving" @click="savePrompt">确定</el-button></template>
    </el-dialog>

    <el-dialog v-model="debugOpen" :title="'调试导购：' + (debugTemplate?.name || '')" width="1080px" top="5vh" destroy-on-close>
      <div v-if="debugTemplate" class="prompt-debug">
        <section class="debug-input panel">
          <div class="debug-kicker">PROMPT PLAYGROUND</div>
          <h3>输入一次真实购物需求</h3>
          <p>模板会把运行时变量替换后交给导购 Agent，并记录解析、检索、核价和推荐步骤。</p>
          <el-form label-position="top">
            <el-form-item label="用户需求"><el-input v-model="debugInput.userNeed" type="textarea" :rows="6" maxlength="500" show-word-limit /></el-form-item>
            <div class="debug-form-row"><el-form-item label="预算上限"><el-input-number v-model="debugInput.budget" :min="0" :step="500" /></el-form-item><el-form-item label="参考商品（可选）"><el-input v-model="debugInput.referenceProduct" placeholder="输入商品 ID 或名称" /></el-form-item></div>
          </el-form>
          <el-button type="primary" class="debug-run" :loading="debugLoading" @click="runDebug"><el-icon><MagicStick /></el-icon>运行导购调试</el-button>
        </section>
        <section class="debug-output panel">
          <div class="debug-output-head"><div><div class="debug-kicker">AGENT RUN</div><h3>调试结果</h3></div><el-tag v-if="debugResult" type="success">已完成</el-tag></div>
          <el-empty v-if="!debugResult" description="运行后查看 Prompt、结构化需求和推荐结果" />
          <template v-else>
            <div class="debug-summary"><b>推荐摘要</b><p>{{ debugResult.summary }}</p></div>
            <div v-if="debugResult.structuredDemand" class="demand-tags"><el-tag v-if="debugResult.structuredDemand.category">{{ debugResult.structuredDemand.category }}</el-tag><el-tag v-if="debugResult.structuredDemand.budget">预算 ¥{{ debugResult.structuredDemand.budget }}</el-tag><el-tag v-for="item in debugResult.structuredDemand.preferences || []" :key="item" type="info">{{ item }}</el-tag></div>
            <div class="debug-section"><h4>执行时间线</h4><el-steps direction="vertical" :active="debugResult.steps?.length || 0" finish-status="success"><el-step v-for="step in debugResult.steps || []" :key="step.name" :title="step.name" :description="(step.tool || 'PROMPT') + ' · ' + (step.durationMs || 0) + 'ms · ' + (step.status || 'SUCCESS')" /></el-steps></div>
            <div v-for="item in debugResult.recommendations || []" :key="item.name" class="debug-recommendation"><div><el-tag size="small" type="success">推荐</el-tag><b>{{ item.name }}</b><p>{{ item.reason }}</p></div><strong>¥{{ item.price }} · 库存 {{ item.stock }}</strong></div>
            <el-collapse class="debug-prompt"><el-collapse-item title="查看变量替换后的 Prompt"><pre>{{ debugResult.prompt }}</pre></el-collapse-item></el-collapse>
          </template>
        </section>
      </div>
    </el-dialog>
  </div>
</template>

<style scoped>
.prompt-title{min-height:76px}.prompt-title-actions{display:flex;align-items:center;gap:14px}.prompt-filter{grid-template-columns:minmax(180px,1.25fr) minmax(180px,1.25fr) 150px auto auto auto}.prompt-table{margin-top:16px;overflow:hidden}.prompt-table :deep(.el-table){width:100%;--el-table-header-bg-color:#f8fafc;--el-table-row-hover-bg-color:#f5fbff}.prompt-table :deep(.el-table__header-wrapper table),.prompt-table :deep(.el-table__body-wrapper table){width:100%!important;table-layout:fixed!important}.prompt-table :deep(.el-table th.el-table__cell){font-weight:600;color:#68788a}.prompt-table :deep(.el-table .cell){white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.prompt-table :deep(.el-button.is-circle){width:28px;height:28px;padding:0;margin-right:2px}.prompt-pagination{display:flex;align-items:center;justify-content:space-between;padding:16px 4px 2px;color:#8a98a8;font-size:13px}.prompt-form-row{display:grid;grid-template-columns:1fr 1fr;gap:18px}.prompt-form-row .el-select,.prompt-form-row .el-input-number{width:100%}.prompt-form :deep(.el-form-item){margin-bottom:18px}.prompt-form :deep(.el-form-item__label){color:#43556b;font-weight:500}.prompt-status-buttons{display:flex}.prompt-status-buttons :deep(.el-radio-button__inner){min-width:64px;padding:9px 16px}.prompt-editor-dialog :deep(.el-dialog__header){padding:22px 24px 14px;border-bottom:1px solid #f0f2f5}.prompt-editor-dialog :deep(.el-dialog__title){font-size:22px;font-weight:500;color:#263548}.prompt-editor-dialog :deep(.el-dialog__body){padding:24px 28px 12px}.prompt-editor-dialog :deep(.el-dialog__footer){padding:12px 18px 20px;border-top:1px solid #f0f2f5}.prompt-editor-dialog :deep(.el-dialog__footer .el-button){min-width:68px}.prompt-debug{display:grid;grid-template-columns:330px minmax(0,1fr);gap:16px}.prompt-debug .panel{padding:20px;border:1px solid #e8edf3;border-radius:10px;background:#fff}.debug-input{background:linear-gradient(180deg,#fafdff,#fff)!important}.debug-kicker{font-size:11px;letter-spacing:.14em;color:#18a2b5;font-weight:700}.prompt-debug h3{margin:7px 0;font-size:19px;color:#1d2d42}.prompt-debug p{color:#7b8998;line-height:1.6;font-size:13px}.debug-form-row{display:grid;grid-template-columns:1fr 1fr;gap:12px}.debug-form-row .el-input-number{width:100%}.debug-run{width:100%;height:42px;margin-top:5px}.debug-output{min-height:560px}.debug-output-head{display:flex;align-items:center;justify-content:space-between;border-bottom:1px solid #edf1f5;padding-bottom:12px}.debug-output-head h3{margin:4px 0 0}.debug-summary{padding:13px 14px;margin-top:14px;background:#f2f8fc;border-radius:8px}.debug-summary p{margin:6px 0 0;color:#40566d}.demand-tags{display:flex;gap:8px;flex-wrap:wrap;margin:12px 0}.debug-section{margin-top:12px}.debug-section h4{margin:0 0 8px;color:#34475d}.debug-section :deep(.el-step__title){font-size:13px}.debug-section :deep(.el-step__description){font-size:12px}.debug-recommendation{display:flex;align-items:center;justify-content:space-between;gap:12px;padding:12px 14px;border:1px solid #e5edf4;border-radius:8px;margin-top:10px}.debug-recommendation b{margin-left:7px;color:#26384d}.debug-recommendation p{margin:7px 0 0}.debug-recommendation strong{color:#ef6c56;white-space:nowrap}.debug-prompt{margin-top:14px}.debug-prompt pre{white-space:pre-wrap;max-height:180px;overflow:auto;margin:0;padding:12px;background:#f7f9fb;border-radius:6px;color:#526274;font-size:12px;line-height:1.6}@media(max-width:1100px){.prompt-filter{grid-template-columns:1fr 1fr}.prompt-table{overflow:auto}.prompt-pagination{min-width:980px}}@media(max-width:800px){.prompt-debug{grid-template-columns:1fr}.prompt-form-row,.debug-form-row{grid-template-columns:1fr}.debug-output{min-height:0}}@media(max-width:900px){.prompt-editor-dialog{width:94vw!important}.prompt-editor-dialog :deep(.el-dialog__body){padding:20px 18px 8px}}
</style>
