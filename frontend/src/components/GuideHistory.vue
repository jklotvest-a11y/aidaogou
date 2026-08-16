<script setup>
import { ArrowRight } from '@element-plus/icons-vue'

defineProps({
  records: { type: Array, default: () => [] }
})

const emit = defineEmits(['select'])

function formatTime (value) {
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '刚刚'
  return new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  }).format(date).replace(/\//g, '-')
}
</script>

<template>
  <section class="guide-history-card">
    <header class="history-header">
      <div>
        <p class="history-eyebrow">MY GUIDE HISTORY</p>
        <h2>最近导购记录</h2>
      </div>
      <p class="history-hint">点击记录可重新查看推荐</p>
    </header>

    <div v-if="records.length" class="history-list">
      <button
        v-for="record in records"
        :key="record.id"
        class="history-item"
        type="button"
        @click="emit('select', record)"
      >
        <span class="history-dot" aria-hidden="true"></span>
        <span class="history-main">
          <strong>{{ record.need }}</strong>
          <small>{{ formatTime(record.createdAt) }} · 预算 ¥{{ Number(record.budget || 0).toLocaleString() }} · {{ record.guide?.items?.length || record.itemCount || 0 }} 个推荐</small>
        </span>
        <span class="history-state">
          <el-tag type="success" effect="light">已完成</el-tag>
          <el-icon><ArrowRight /></el-icon>
        </span>
      </button>
    </div>
    <el-empty v-else :image-size="64" description="还没有导购记录，先让 AI 帮你挑选商品吧" />
  </section>
</template>

<style scoped>
.guide-history-card{margin-top:20px;padding:25px 27px 27px;background:#fff;border:1px solid #e7edf0;border-radius:16px;box-shadow:0 4px 18px rgba(23,49,67,.03)}
.history-header{display:flex;align-items:flex-start;justify-content:space-between;margin-bottom:19px}
.history-eyebrow{margin:0 0 8px;color:#55a6ae;font-size:11px;font-weight:800;letter-spacing:1.25px}
.history-header h2{margin:0;color:#1c2b3e;font-size:23px;line-height:1.2}
.history-hint{margin:5px 0 0;color:#9aa6b3;font-size:12px}
.history-list{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px 16px}
.history-item{display:flex;align-items:center;gap:11px;min-width:0;padding:15px 16px;border:1px solid #e7edf1;border-radius:10px;background:#fff;text-align:left;cursor:pointer;transition:border-color .2s,box-shadow .2s,transform .2s}
.history-item:hover{border-color:#b7dff0;box-shadow:0 4px 14px rgba(44,133,171,.1);transform:translateY(-1px)}
.history-dot{width:8px;height:8px;flex:none;border-radius:50%;background:#43bea5;box-shadow:0 0 0 4px #e9faf5}
.history-main{display:flex;flex:1;min-width:0;flex-direction:column;gap:6px}
.history-main strong{overflow:hidden;color:#304156;font-size:14px;font-weight:650;text-overflow:ellipsis;white-space:nowrap}
.history-main small{overflow:hidden;color:#95a2ae;font-size:12px;text-overflow:ellipsis;white-space:nowrap}
.history-state{display:flex;align-items:center;gap:7px;flex:none;color:#9aabb8}
.history-state .el-icon{font-size:16px}
@media(max-width:850px){.guide-history-card{padding:20px 16px}.history-header{display:block}.history-hint{margin-top:10px}.history-list{grid-template-columns:1fr}.history-item{padding:13px 12px}.history-main strong{font-size:13px}}
</style>

