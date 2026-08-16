# Vue 3 Composition API 与 script setup 开发要点

- 知识类型：卖点说明
- 关联商品：Vue 3 前端开发实战指南（SP202606260020）
- 来源：<https://vuejs.org/guide/extras/composition-api-faq>

Vue 3 的 Composition API 由响应式 API、生命周期钩子和依赖注入等能力组成，适合在大型组件中复用状态逻辑。单文件组件推荐使用 `<script setup>`，可以减少样板代码并获得更直接的类型推断。将页面逻辑拆分为 composable 函数，有利于测试、复用和维护。

导购后台的筛选条件、表格状态和弹窗表单可以按领域拆成 composable；需要跨页面复用的查询条件应明确生命周期和清理策略。
