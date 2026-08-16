<script setup>
import { computed, ref } from 'vue'
import { Delete, View } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const stepFilters = ref({ runNo: '', taskNo: '', type: '', status: '' })
const appliedFilters = ref({ runNo: '', taskNo: '', type: '', status: '' })
const selectedSteps = ref([])
const detailOpen = ref(false)
const selectedStep = ref(null)

const recommendationStepOutput = `推荐商品：华为 Watch GT 智能手表
商品编号：SP202606260007
当前价格：1499.00，原价：1699.00
库存数量：75
优惠信息：优惠 200.00，折扣率 0.8823
推荐理由：华为 Watch GT 智能手表，现价仅1,499元（原价1,699元，优惠200元），库存充足。具备健康监测、运动记录和长续航功能，非常适合父母日常监测心率、血氧等健康指标，是送父母的贴心健康好物。

推荐商品：小米扫地机器人 Pro
商品编号：SP202606260009
当前价格：2299.00，原价：2699.00
库存数量：33
优惠信息：优惠 400.00，折扣率 0.8518
推荐理由：小米扫地机器人 Pro，现价2,299元（原价2,699元，优惠400元），库存充足。自动规划清扫路径、扫拖一体，能有效减轻父母家务负担，让父母生活更轻松舒适。

推荐商品：美的空气炸锅 5L 家用版
商品编号：SP202606260010
当前价格：399.00，原价：599.00
库存数量：148
优惠信息：优惠 200.00，折扣率 0.6661
推荐理由：美的空气炸锅 5L 家用版，现价399元（原价599元，优惠200元），库存充足。大容量低油烹饪，适合家庭日常制作低脂健康美食，价格实惠。`

const demoSteps = [
  { id: 24, runNo: 'RUN20260730171457949', taskNo: 'GT20260730171457932', order: 24, name: '生成导购推荐结果', stepCode: 'RECOMMENDATION_GENERATE', toolCode: '', status: 'COMPLETED', duration: 0, startTime: '2026-07-30 17:15:10', endTime: '2026-07-30 17:15:10', errorMessage: '', inputText: '模型提交商品ID：7,9,10', outputText: recommendationStepOutput, input: '{"recommendations":[7,9,10]}', output: '{"saved":true,"count":3}' },
  { id: 23, runNo: 'RUN20260730171457949', taskNo: 'GT20260730171457932', order: 23, name: '提交推荐结果', stepCode: 'TOOL_CALL', toolCode: 'submit_recommendations', status: 'COMPLETED', duration: 0, input: '{"productIds":[2,3,4]}', output: '{"accepted":true}' },
  { id: 22, runNo: 'RUN20260730171457949', taskNo: 'GT20260730171457932', order: 22, name: '查询商品优惠', stepCode: 'TOOL_CALL', toolCode: 'query_product_promotion', status: 'COMPLETED', duration: 0, input: '{"productId":2}', output: '{"discount":700}' },
  { id: 21, runNo: 'RUN20260730171457949', taskNo: 'GT20260730171457932', order: 21, name: '查询商品优惠', stepCode: 'TOOL_CALL', toolCode: 'query_product_promotion', status: 'COMPLETED', duration: 1000, input: '{"productId":3}', output: '{"discount":300}' },
  { id: 20, runNo: 'RUN20260730171457949', taskNo: 'GT20260730171457932', order: 20, name: '查询商品优惠', stepCode: 'TOOL_CALL', toolCode: 'query_product_promotion', status: 'COMPLETED', duration: 0, input: '{"productId":4}', output: '{"discount":200}' },
  { id: 19, runNo: 'RUN20260730171457949', taskNo: 'GT20260730171457932', order: 19, name: '查询商品优惠', stepCode: 'TOOL_CALL', toolCode: 'query_product_promotion', status: 'COMPLETED', duration: 0, input: '{"productId":6}', output: '{"discount":150}' },
  { id: 18, runNo: 'RUN20260730171457949', taskNo: 'GT20260730171457932', order: 18, name: '查询商品优惠', stepCode: 'TOOL_CALL', toolCode: 'query_product_promotion', status: 'COMPLETED', duration: 0, input: '{"productId":7}', output: '{"discount":100}' },
  { id: 17, runNo: 'RUN20260730171457949', taskNo: 'GT20260730171457932', order: 17, name: '查询商品库存', stepCode: 'TOOL_CALL', toolCode: 'query_product_stock', status: 'COMPLETED', duration: 0, input: '{"productId":2}', output: '{"stock":86,"status":"ON_SALE"}' },
  { id: 16, runNo: 'RUN20260730171457949', taskNo: 'GT20260730171457932', order: 16, name: '查询商品库存', stepCode: 'TOOL_CALL', toolCode: 'query_product_stock', status: 'COMPLETED', duration: 0, input: '{"productId":3}', output: '{"stock":52,"status":"ON_SALE"}' },
  { id: 15, runNo: 'RUN20260730171457949', taskNo: 'GT20260730171457932', order: 15, name: '查询商品库存', stepCode: 'TOOL_CALL', toolCode: 'query_product_stock', status: 'COMPLETED', duration: 0, input: '{"productId":4}', output: '{"stock":27,"status":"ON_SALE"}' },
  { id: 14, runNo: 'RUN20260730171457949', taskNo: 'GT20260730171457932', order: 14, name: '检索候选商品', stepCode: 'TOOL_CALL', toolCode: 'search_candidate_products', status: 'COMPLETED', duration: 0, input: '{"category":"笔记本电脑","budget":5000}', output: '{"count":8}' },
  { id: 13, runNo: 'RUN20260730171457949', taskNo: 'GT20260730171457932', order: 13, name: '检索候选商品', stepCode: 'TOOL_CALL', toolCode: 'search_candidate_products', status: 'COMPLETED', duration: 0, input: '{"keywords":["轻薄","续航"]}', output: '{"count":8}' },
  { id: 12, runNo: 'RUN20260730171457949', taskNo: 'GT20260730171457932', order: 12, name: '查询商品价格', stepCode: 'TOOL_CALL', toolCode: 'query_product_price', status: 'COMPLETED', duration: 0, input: '{"productId":2}', output: '{"price":5299,"originalPrice":5999}' },
  { id: 11, runNo: 'RUN20260730171457949', taskNo: 'GT20260730171457932', order: 11, name: '查询商品价格', stepCode: 'TOOL_CALL', toolCode: 'query_product_price', status: 'COMPLETED', duration: 0, input: '{"productId":3}', output: '{"price":5899,"originalPrice":6599}' },
  { id: 10, runNo: 'RUN20260730171457949', taskNo: 'GT20260730171457932', order: 10, name: '查询商品价格', stepCode: 'TOOL_CALL', toolCode: 'query_product_price', status: 'COMPLETED', duration: 0, input: '{"productId":4}', output: '{"price":8999,"originalPrice":9699}' },
  { id: 9, runNo: 'RUN20260730171457949', taskNo: 'GT20260730171457932', order: 9, name: '读取用户画像', stepCode: 'TOOL_CALL', toolCode: 'query_user_profile', status: 'COMPLETED', duration: 1000, input: '{"userId":2}', output: '{"budget":5000,"preference":"轻薄办公"}' },
  { id: 8, runNo: 'RUN20260730171457949', taskNo: 'GT20260730171457932', order: 8, name: '识别购物需求', stepCode: 'NEED_PARSE', toolCode: '', status: 'COMPLETED', duration: 0, input: '{"question":"5000元左右的轻薄办公本"}', output: '{"category":"笔记本电脑","budgetMax":5000}' },
  { id: 7, runNo: 'RUN20260730171457949', taskNo: 'GT20260730171457932', order: 7, name: '读取历史偏好', stepCode: 'MEMORY_RECALL', toolCode: 'query_user_profile', status: 'FAILED', duration: 0, input: '{"userId":2}', output: '{"message":"未找到历史偏好，继续执行"}' }
]
const steps = ref([...demoSteps])

const filteredSteps = computed(() => {
  const filters = appliedFilters.value
  const runNo = filters.runNo.trim().toLowerCase()
  const taskNo = filters.taskNo.trim().toLowerCase()
  return steps.value.filter(row => (
    (!runNo || row.runNo.toLowerCase().includes(runNo)) &&
    (!taskNo || row.taskNo.toLowerCase().includes(taskNo)) &&
    (!filters.type || row.stepCode === filters.type) &&
    (!filters.status || row.status === filters.status)
  ))
})

function applyFilters () {
  appliedFilters.value = { ...stepFilters.value }
}

function resetFilters () {
  stepFilters.value = { runNo: '', taskNo: '', type: '', status: '' }
  appliedFilters.value = { runNo: '', taskNo: '', type: '', status: '' }
}

function statusLabel (status) {
  return status === 'FAILED' ? '执行失败' : status === 'RUNNING' ? '执行中' : '已完成'
}

function statusType (status) {
  return status === 'FAILED' ? 'danger' : status === 'RUNNING' ? 'warning' : 'success'
}

function viewStep (row) {
  selectedStep.value = row
  detailOpen.value = true
}

function stepInputText (row) {
  return row.inputText || row.input || '—'
}

function stepOutputText (row) {
  return row.outputText || row.output || '—'
}

function stepStartTime (row) {
  return row.startTime || '—'
}

function stepEndTime (row) {
  return row.endTime || '—'
}

function stepErrorMessage (row) {
  return row.errorMessage || ''
}

async function removeStep (row) {
  try {
    await ElMessageBox.confirm(`确定删除第 ${row.order} 步执行记录吗？`, '删除执行步骤', { type: 'warning', confirmButtonText: '确定删除', cancelButtonText: '取消' })
    steps.value = steps.value.filter(item => item.id !== row.id)
    selectedSteps.value = selectedSteps.value.filter(item => item.id !== row.id)
    ElMessage.success('执行步骤已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error('删除失败')
  }
}

async function removeSelectedSteps () {
  if (!selectedSteps.value.length) return ElMessage.warning('请先选择执行步骤')
  try {
    await ElMessageBox.confirm(`确定删除选中的 ${selectedSteps.value.length} 条执行步骤吗？`, '批量删除', { type: 'warning', confirmButtonText: '确定删除', cancelButtonText: '取消' })
    const selectedIds = new Set(selectedSteps.value.map(item => item.id))
    steps.value = steps.value.filter(item => !selectedIds.has(item.id))
    selectedSteps.value = []
    ElMessage.success('执行步骤已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error('删除失败')
  }
}
</script>

<template>
  <div class="step-page">
    <div class="ref-title step-title">
      <div>
        <h1>Agent Step执行步骤</h1>
        <p>查看一次智能导购运行中每个步骤的输入、输出、工具编码、状态和耗时。</p>
      </div>
    </div>

    <div class="ref-filter step-filter">
      <el-input v-model="stepFilters.runNo" clearable placeholder="请输入运行编号" @keyup.enter="applyFilters" />
      <el-input v-model="stepFilters.taskNo" clearable placeholder="请输入任务编号" @keyup.enter="applyFilters" />
      <el-select v-model="stepFilters.type" clearable placeholder="步骤类型" @change="applyFilters">
        <el-option label="全部类型" value="" />
        <el-option label="工具调用" value="TOOL_CALL" />
        <el-option label="需求解析" value="NEED_PARSE" />
        <el-option label="推荐生成" value="RECOMMENDATION_GENERATE" />
        <el-option label="记忆读取" value="MEMORY_RECALL" />
      </el-select>
      <el-select v-model="stepFilters.status" clearable placeholder="步骤状态" @change="applyFilters">
        <el-option label="全部状态" value="" />
        <el-option label="已完成" value="COMPLETED" />
        <el-option label="执行中" value="RUNNING" />
        <el-option label="执行失败" value="FAILED" />
      </el-select>
      <el-button type="primary" plain @click="applyFilters">查询</el-button>
      <el-button @click="resetFilters">重置</el-button>
      <el-button type="danger" plain @click="removeSelectedSteps">批量删除</el-button>
    </div>

    <div class="panel ref-table step-table-panel">
      <el-table :data="filteredSteps" height="570" stripe row-key="id" @selection-change="selectedSteps = $event">
        <el-table-column type="selection" width="54" />
        <el-table-column label="运行编号" prop="runNo" min-width="222" />
        <el-table-column label="任务编号" prop="taskNo" min-width="222" />
        <el-table-column label="顺序" prop="order" width="76" />
        <el-table-column label="步骤名称" prop="name" min-width="180" show-overflow-tooltip />
        <el-table-column label="步骤编码" prop="stepCode" min-width="196" show-overflow-tooltip>
          <template #default="scope"><span class="step-code">{{ scope.row.stepCode }}</span></template>
        </el-table-column>
        <el-table-column label="工具编码" prop="toolCode" min-width="282" show-overflow-tooltip>
          <template #default="scope"><span class="tool-code">{{ scope.row.toolCode || '—' }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="104">
          <template #default="scope"><el-tag :type="statusType(scope.row.status)">{{ statusLabel(scope.row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="耗时(ms)" prop="duration" width="108" />
        <el-table-column label="操作" width="132" fixed="right">
          <template #default="scope">
            <div class="step-actions">
              <el-button circle type="info" title="预览步骤详情" aria-label="预览步骤详情" @click="viewStep(scope.row)"><el-icon><View /></el-icon></el-button>
              <el-button circle type="danger" aria-label="删除执行步骤" @click="removeStep(scope.row)"><el-icon><Delete /></el-icon></el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="panel step-pagination">
      <el-pagination background layout="prev, pager, next" :total="filteredSteps.length || 1" :page-size="10" :hide-on-single-page="false" />
    </div>

    <el-dialog v-model="detailOpen" title="步骤详情" width="990px" top="130px" destroy-on-close class="step-detail-dialog">
      <div v-if="selectedStep" class="step-detail-content">
        <el-descriptions :column="2" border class="step-detail-summary">
          <el-descriptions-item label="运行编号">{{ selectedStep.runNo }}</el-descriptions-item>
          <el-descriptions-item label="任务编号">{{ selectedStep.taskNo }}</el-descriptions-item>
          <el-descriptions-item label="步骤顺序">{{ selectedStep.order }}</el-descriptions-item>
          <el-descriptions-item label="步骤名称">{{ selectedStep.name }}</el-descriptions-item>
          <el-descriptions-item label="步骤编码">{{ selectedStep.stepCode }}</el-descriptions-item>
          <el-descriptions-item label="工具编码">{{ selectedStep.toolCode || '' }}</el-descriptions-item>
          <el-descriptions-item label="步骤状态">{{ statusLabel(selectedStep.status) }}</el-descriptions-item>
          <el-descriptions-item label="耗时">{{ selectedStep.duration || 0 }} ms</el-descriptions-item>
          <el-descriptions-item label="开始时间">{{ stepStartTime(selectedStep) }}</el-descriptions-item>
          <el-descriptions-item label="结束时间">{{ stepEndTime(selectedStep) }}</el-descriptions-item>
          <el-descriptions-item label="错误信息" :span="2">{{ stepErrorMessage(selectedStep) }}</el-descriptions-item>
        </el-descriptions>
        <section class="step-detail-section">
          <h3>步骤输入</h3>
          <div class="step-detail-panel">{{ stepInputText(selectedStep) }}</div>
        </section>
        <section class="step-detail-section">
          <h3>步骤输出</h3>
          <div class="step-detail-panel step-detail-output">{{ stepOutputText(selectedStep) }}</div>
        </section>
      </div>
      <template #footer><el-button type="primary" @click="detailOpen = false">关闭</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>
.step-page { min-width: 0; }
.step-title { min-height: 112px; }
.step-filter { grid-template-columns: minmax(220px, 1fr) minmax(220px, 1fr) minmax(190px, 1fr) minmax(190px, 1fr) auto auto auto; }
.step-table-panel { margin-top: 12px; overflow: hidden; padding: 12px; }
.step-table-panel :deep(.el-table) { width: 100%; --el-table-header-bg-color: #f8fafc; --el-table-row-hover-bg-color: #f5fbff; }
.step-table-panel :deep(.el-table th.el-table__cell) { color: #68788a; font-weight: 600; }
.step-table-panel :deep(.el-table td.el-table__cell) { height: 70px; color: #5f6873; }
.step-table-panel :deep(.el-table .cell) { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.step-code { display: inline-block; max-width: 174px; white-space: normal; line-height: 1.45; overflow-wrap: anywhere; }
.tool-code { color: #5f6873; }
.step-actions { display: flex; align-items: center; gap: 12px; }
.step-actions .el-button { margin: 0; }
.step-pagination { display: flex; align-items: center; justify-content: flex-start; min-height: 70px; margin-top: 12px; padding: 12px 20px; }
.step-detail-dialog :deep(.el-dialog__body) { padding: 0 18px 18px; }
.step-detail-content { max-height: calc(100vh - 260px); overflow-y: auto; padding: 0 2px 4px; }
.step-detail-summary { margin-top: 0; }
.step-detail-summary :deep(.el-descriptions__label) { width: 138px; color: #5d6875; font-weight: 600; background: #f4f6f8; }
.step-detail-summary :deep(.el-descriptions__content) { color: #5f6873; }
.step-detail-section { margin-top: 18px; }
.step-detail-section h3 { margin: 0 0 10px; color: #293d52; font-size: 16px; line-height: 1.4; }
.step-detail-panel { min-height: 56px; padding: 16px 12px; border-radius: 2px; background: #f7fafb; color: #5f6873; font-size: 14px; line-height: 1.7; white-space: pre-wrap; overflow-wrap: anywhere; }
.step-detail-output { min-height: 300px; }
@media (max-width: 1250px) {
  .step-filter { grid-template-columns: repeat(4, minmax(150px, 1fr)); }
  .step-table-panel { overflow-x: auto; }
  .step-table-panel :deep(.el-table) { min-width: 1480px; }
}
@media (max-width: 700px) {
  .step-filter { grid-template-columns: 1fr 1fr; }
  .step-filter .el-button { width: 100%; }
  .step-detail-dialog { width: calc(100vw - 24px) !important; }
  .step-detail-summary :deep(.el-descriptions__label) { width: 110px; }
}
</style>
