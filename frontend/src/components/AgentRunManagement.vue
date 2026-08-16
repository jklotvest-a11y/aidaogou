<script setup>
import { computed, ref } from 'vue'
import { Delete, View } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const runFilters = ref({ runNo: '', taskNo: '', status: '' })
const appliedFilters = ref({ runNo: '', taskNo: '', status: '' })
const selectedRuns = ref([])
const detailOpen = ref(false)
const selectedRun = ref(null)

const demoRuns = [
  { runNo: 'RUN2026073017457949', taskNo: 'GT20260730171457932', user: '张三', type: 'SHOPPING_GUIDE', status: 'COMPLETED', duration: 13000, startedAt: '2026-07-30 17:14:57', endedAt: '2026-07-30 17:15:10' },
  { runNo: 'RUN20260730161305556', taskNo: 'GT20260730161305535', user: '张三', type: 'SHOPPING_GUIDE', status: 'COMPLETED', duration: 13000, startedAt: '2026-07-30 16:13:05', endedAt: '2026-07-30 16:13:18' },
  { runNo: 'RUN20260730155657480', taskNo: '', user: '张三', type: 'SHOPPING_GUIDE', status: 'FAILED', duration: 11000, startedAt: '2026-07-30 15:56:57', endedAt: '2026-07-30 15:57:08' },
  { runNo: 'RUN20260730155628673', taskNo: '', user: '张三', type: 'SHOPPING_GUIDE', status: 'FAILED', duration: 0, startedAt: '2026-07-30 15:56:28', endedAt: '2026-07-30 15:56:28' },
  { runNo: 'RUN20260627131000001', taskNo: '', user: '张三', type: 'SHOPPING_GUIDE', status: 'COMPLETED', duration: 2000, startedAt: '2026-06-27 13:10:00', endedAt: '2026-06-27 13:10:02' },
  { runNo: 'RUN20260626120500008', taskNo: '', user: '李四', type: 'SHOPPING_GUIDE', status: 'COMPLETED', duration: 5400, startedAt: '2026-06-26 12:05:00', endedAt: '2026-06-26 12:05:05' },
  { runNo: 'RUN20260625174200007', taskNo: '', user: '王芳', type: 'SHOPPING_GUIDE', status: 'FAILED', duration: 800, startedAt: '2026-06-25 17:42:00', endedAt: '2026-06-25 17:42:01' },
  { runNo: 'RUN20260625103000006', taskNo: '', user: '赵强', type: 'SHOPPING_GUIDE', status: 'COMPLETED', duration: 3200, startedAt: '2026-06-25 10:30:00', endedAt: '2026-06-25 10:30:03' }
]
const runs = ref([...demoRuns])

const filteredRuns = computed(() => {
  const filters = appliedFilters.value
  const runNo = filters.runNo.trim().toLowerCase()
  const taskNo = filters.taskNo.trim().toLowerCase()
  return runs.value.filter(row => (!runNo || row.runNo.toLowerCase().includes(runNo)) && (!taskNo || row.taskNo.toLowerCase().includes(taskNo)) && (!filters.status || row.status === filters.status))
})

function applyFilters () {
  appliedFilters.value = { ...runFilters.value }
}

function resetFilters () {
  runFilters.value = { runNo: '', taskNo: '', status: '' }
  appliedFilters.value = { runNo: '', taskNo: '', status: '' }
}

function statusLabel (status) {
  return status === 'FAILED' ? '执行失败' : status === 'RUNNING' ? '执行中' : '已完成'
}

function statusType (status) {
  return status === 'FAILED' ? 'danger' : status === 'RUNNING' ? 'warning' : 'success'
}

function viewRun (row) {
  selectedRun.value = row
  detailOpen.value = true
}

async function removeRun (row) {
  try {
    await ElMessageBox.confirm(`确定删除运行记录“${row.runNo}”吗？`, '删除运行记录', { type: 'warning', confirmButtonText: '确定删除', cancelButtonText: '取消' })
    runs.value = runs.value.filter(item => item.runNo !== row.runNo)
    selectedRuns.value = selectedRuns.value.filter(item => item.runNo !== row.runNo)
    ElMessage.success('运行记录已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error('删除失败')
  }
}

async function removeSelectedRuns () {
  if (!selectedRuns.value.length) return ElMessage.warning('请先选择运行记录')
  try {
    await ElMessageBox.confirm(`确定删除选中的 ${selectedRuns.value.length} 条运行记录吗？`, '批量删除', { type: 'warning', confirmButtonText: '确定删除', cancelButtonText: '取消' })
    const selectedIds = new Set(selectedRuns.value.map(item => item.runNo))
    runs.value = runs.value.filter(item => !selectedIds.has(item.runNo))
    selectedRuns.value = []
    ElMessage.success('运行记录已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error('删除失败')
  }
}
</script>

<template>
  <div class="run-page">
    <div class="ref-title run-title">
      <div>
        <h1>Agent Run运行记录</h1>
        <p>查看每次智能导购任务执行时生成的运行记录、输入快照、输出结果和耗时。</p>
      </div>
    </div>

    <div class="ref-filter run-filter">
      <el-input v-model="runFilters.runNo" clearable placeholder="请输入运行编号" @keyup.enter="applyFilters" />
      <el-input v-model="runFilters.taskNo" clearable placeholder="请输入任务编号" @keyup.enter="applyFilters" />
      <el-select v-model="runFilters.status" clearable placeholder="运行状态" @change="applyFilters">
        <el-option label="全部状态" value="" />
        <el-option label="已完成" value="COMPLETED" />
        <el-option label="执行中" value="RUNNING" />
        <el-option label="执行失败" value="FAILED" />
      </el-select>
      <el-button type="primary" plain @click="applyFilters">查询</el-button>
      <el-button @click="resetFilters">重置</el-button>
      <el-button type="danger" plain @click="removeSelectedRuns">批量删除</el-button>
    </div>

    <div class="panel ref-table run-table-panel">
      <el-table :data="filteredRuns" height="410" stripe row-key="runNo" @selection-change="selectedRuns = $event">
        <el-table-column type="selection" width="54" />
        <el-table-column label="运行编号" prop="runNo" min-width="220" />
        <el-table-column label="任务编号" prop="taskNo" min-width="220" />
        <el-table-column label="用户" prop="user" width="100" />
        <el-table-column label="类型" prop="type" width="150" show-overflow-tooltip>
          <template #default="scope"><span class="run-type">{{ scope.row.type }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="104">
          <template #default="scope"><el-tag :type="statusType(scope.row.status)">{{ statusLabel(scope.row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="耗时(ms)" prop="duration" width="108" />
        <el-table-column label="开始时间" prop="startedAt" min-width="190" />
        <el-table-column label="结束时间" prop="endedAt" min-width="190" />
        <el-table-column label="操作" width="132" fixed="right">
          <template #default="scope">
            <div class="run-actions">
              <el-button circle type="info" aria-label="查看运行详情" @click="viewRun(scope.row)"><el-icon><View /></el-icon></el-button>
              <el-button circle type="danger" aria-label="删除运行记录" @click="removeRun(scope.row)"><el-icon><Delete /></el-icon></el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="panel run-pagination">
      <el-pagination background layout="prev, pager, next" :total="filteredRuns.length || 1" :page-size="10" :hide-on-single-page="false" />
    </div>

    <el-dialog v-model="detailOpen" title="Agent Run详情" width="680px" destroy-on-close>
      <el-descriptions v-if="selectedRun" :column="2" border>
        <el-descriptions-item label="运行编号">{{ selectedRun.runNo }}</el-descriptions-item>
        <el-descriptions-item label="任务编号">{{ selectedRun.taskNo || '—' }}</el-descriptions-item>
        <el-descriptions-item label="用户">{{ selectedRun.user }}</el-descriptions-item>
        <el-descriptions-item label="类型">{{ selectedRun.type }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ statusLabel(selectedRun.status) }}</el-descriptions-item>
        <el-descriptions-item label="耗时">{{ selectedRun.duration }} ms</el-descriptions-item>
        <el-descriptions-item label="开始时间">{{ selectedRun.startedAt }}</el-descriptions-item>
        <el-descriptions-item label="结束时间">{{ selectedRun.endedAt }}</el-descriptions-item>
      </el-descriptions>
      <template #footer><el-button type="primary" @click="detailOpen = false">关闭</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>
.run-page {
  min-width: 0;
}

.run-title {
  min-height: 112px;
}

.run-filter {
  grid-template-columns: minmax(220px, 1fr) minmax(220px, 1fr) minmax(180px, 1fr) auto auto auto;
}

.run-table-panel {
  overflow: hidden;
  margin-top: 12px;
  padding: 12px;
}

.run-table-panel :deep(.el-table) {
  --el-table-header-bg-color: #f8fafc;
  --el-table-row-hover-bg-color: #f5fbff;
  width: 100%;
}

.run-table-panel :deep(.el-table th.el-table__cell) {
  color: #68788a;
  font-weight: 600;
}

.run-table-panel :deep(.el-table td.el-table__cell) {
  height: 70px;
  color: #5f6873;
}

.run-type {
  display: inline-block;
  max-width: 116px;
  line-height: 1.45;
  overflow-wrap: anywhere;
}

.run-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.run-actions .el-button {
  margin: 0;
}

.run-pagination {
  display: flex;
  align-items: center;
  justify-content: flex-start;
  min-height: 70px;
  margin-top: 12px;
  padding: 12px 20px;
}

.run-pagination :deep(.el-pagination) {
  margin: 0;
}

@media (max-width: 1100px) {
  .run-filter {
    grid-template-columns: repeat(3, minmax(150px, 1fr));
  }
}

@media (max-width: 700px) {
  .run-filter {
    grid-template-columns: 1fr 1fr;
  }

  .run-filter .el-button {
    width: 100%;
  }
}
</style>
