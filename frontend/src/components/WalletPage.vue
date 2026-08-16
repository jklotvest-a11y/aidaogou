<script setup>
import { computed, onMounted, ref } from 'vue'
import { shopApi } from '../api'

const emit = defineEmits(['recharge'])

const STORAGE_KEY = 'aidaogou_wallet'
const seedTransactions = [
  { id: 'OD20260730172627260', type: '支付', amount: -399, balanceAfter: 11602, remark: '订单支付', createdAt: '2026-07-30 17:26:27' },
  { id: 'OD20260626163000100', type: '支付', amount: -7999, balanceAfter: 12001, remark: '订单支付', createdAt: '2026-06-26 16:30:00' },
  { id: 'RC20260626093000100', type: '充值', amount: 20000, balanceAfter: 20000, remark: '商城用户钱包充值', createdAt: '2026-06-26 09:30:00' }
]

function readWallet () {
  try {
    const saved = JSON.parse(localStorage.getItem(STORAGE_KEY) || 'null')
    if (saved && Number.isFinite(Number(saved.balance)) && Array.isArray(saved.transactions)) return saved
  } catch {
    // Use the demo wallet when local storage is unavailable or malformed.
  }
  return { balance: 11602, transactions: seedTransactions }
}

const initialWallet = readWallet()
const balance = ref(Number(initialWallet.balance || 0))
const transactions = ref(initialWallet.transactions || [])
const rechargeVisible = ref(false)
const rechargeAmount = ref(2000)
const rechargeError = ref('')
const loading = ref(false)

const formattedBalance = computed(() => balance.value.toFixed(2))

function persistWallet () {
  localStorage.setItem(STORAGE_KEY, JSON.stringify({ balance: balance.value, transactions: transactions.value }))
}

function formatAmount (amount) {
  const value = Math.abs(Number(amount || 0)).toFixed(2)
  return `¥${Number(amount || 0) < 0 ? '-' : ''}${value}`
}

function openRecharge () {
  rechargeAmount.value = 2000
  rechargeError.value = ''
  rechargeVisible.value = true
}

function closeRecharge () {
  rechargeVisible.value = false
  rechargeError.value = ''
}

async function confirmRecharge () {
  const amount = Number(rechargeAmount.value || 0)
  if (!Number.isFinite(amount) || amount <= 0) {
    rechargeError.value = '请输入大于 0 的充值金额'
    return
  }
  try {
    const result = await shopApi.recharge(amount)
    balance.value = Number(result.balance || 0)
    const wallet = await shopApi.wallet()
    transactions.value = wallet.transactions || []
    persistWallet()
    emit('recharge', { amount, balanceAfter: balance.value })
    closeRecharge()
  } catch (error) { rechargeError.value = error.message || '充值失败，请确认后端服务正在运行' }
}

onMounted(async () => {
  loading.value = true
  try {
    const wallet = await shopApi.wallet()
    balance.value = Number(wallet.balance || 0)
    transactions.value = wallet.transactions || []
  } catch (_) {
    // Keeps the page readable when intentionally running the front-end demo alone.
  } finally { loading.value = false }
})
</script>

<template>
  <main class="page wallet-page">
    <section class="wallet-balance-card">
      <div>
        <p>账户余额</p>
        <strong>¥{{ formattedBalance }}</strong>
      </div>
      <el-button type="primary" @click="openRecharge">充值</el-button>
    </section>

    <section class="wallet-ledger-card" aria-label="钱包流水">
      <header class="wallet-ledger-heading">
        <h1>钱包流水</h1>
        <p>充值、支付和退款的资金记录</p>
      </header>

      <div class="wallet-table-wrap">
        <table class="wallet-table">
          <thead>
            <tr>
              <th>业务编号</th>
              <th>类型</th>
              <th>金额</th>
              <th>变动后余额</th>
              <th>备注</th>
              <th>时间</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="transaction in transactions" :key="transaction.id">
              <td>{{ transaction.id }}</td>
              <td><el-tag :type="transaction.type === '充值' ? 'primary' : 'warning'" effect="light">{{ transaction.type }}</el-tag></td>
              <td :class="transaction.amount < 0 ? 'wallet-amount-negative' : 'wallet-amount-positive'">{{ formatAmount(transaction.amount) }}</td>
              <td>¥{{ Number(transaction.balanceAfter || 0).toFixed(2) }}</td>
              <td>{{ transaction.remark }}</td>
              <td>{{ transaction.createdAt }}</td>
            </tr>
            <tr v-if="!transactions.length">
              <td colspan="6" class="wallet-empty">暂无钱包流水</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <el-dialog v-model="rechargeVisible" title="钱包充值" width="440px" :close-on-click-modal="false" @closed="closeRecharge">
      <div class="wallet-recharge-form">
        <p>充值金额</p>
        <el-input-number v-model="rechargeAmount" :min="1" :precision="2" :step="100" controls-position="right" />
        <span class="wallet-recharge-hint">演示环境使用测试额度，不会产生真实扣款。</span>
        <p v-if="rechargeError" class="wallet-recharge-error" role="alert">{{ rechargeError }}</p>
      </div>
      <template #footer>
        <el-button plain @click="closeRecharge">取消</el-button>
        <el-button type="primary" @click="confirmRecharge">确认充值</el-button>
      </template>
    </el-dialog>
  </main>
</template>

<style scoped>
.wallet-page{max-width:1328px;padding:27px 0 72px}
.wallet-balance-card,.wallet-ledger-card{background:#fff;border:1px solid #e5eaf0;border-radius:10px;box-shadow:0 4px 15px rgba(32,66,88,.035)}
.wallet-balance-card{display:flex;align-items:center;justify-content:space-between;min-height:132px;padding:25px 27px;margin-bottom:18px}
.wallet-balance-card p{margin:0 0 13px;color:#7d8994;font-size:16px}.wallet-balance-card strong{display:block;color:#dd574d;font-size:38px;line-height:1;font-weight:700;letter-spacing:.2px}.wallet-balance-card .el-button{width:76px;height:45px;font-size:16px}
.wallet-ledger-card{padding:27px 27px 20px}.wallet-ledger-heading{margin-bottom:26px}.wallet-ledger-heading h1{margin:0 0 12px;color:#1e2c3d;font-size:24px;line-height:1.2;font-weight:750}.wallet-ledger-heading p{margin:0;color:#7b8792;font-size:15px}
.wallet-table-wrap{overflow-x:auto}.wallet-table{width:100%;min-width:920px;border-collapse:collapse;table-layout:fixed;color:#66727e;font-size:14px}.wallet-table th,.wallet-table td{height:47px;padding:0 13px;text-align:left;white-space:nowrap}.wallet-table th{color:#7d8994;font-weight:700;border-bottom:1px solid #e7ebef}.wallet-table td{border-bottom:1px solid #edf1f4}.wallet-table tbody tr:last-child td{border-bottom:0}.wallet-table th:nth-child(1),.wallet-table td:nth-child(1){width:27%}.wallet-table th:nth-child(2),.wallet-table td:nth-child(2){width:11%}.wallet-table th:nth-child(3),.wallet-table td:nth-child(3){width:12%}.wallet-table th:nth-child(4),.wallet-table td:nth-child(4){width:16%}.wallet-table th:nth-child(5),.wallet-table td:nth-child(5){width:25%}.wallet-table th:nth-child(6),.wallet-table td:nth-child(6){width:19%}.wallet-table .el-tag{border:0;font-size:13px}.wallet-amount-negative{color:#b8403d;font-size:16px;font-weight:700}.wallet-amount-positive{color:#27837e;font-size:16px;font-weight:700}.wallet-empty{text-align:center;color:#9ba6af}
.wallet-recharge-form{padding:4px 10px 8px}.wallet-recharge-form p{margin:0 0 10px;color:#687783;font-size:14px}.wallet-recharge-form .el-input-number{width:100%}.wallet-recharge-hint{display:block;margin-top:10px;color:#9aa6b0;font-size:12px}.wallet-recharge-error{margin:10px 0 0!important;color:#d9534f!important;font-size:13px!important}
@media(max-width:760px){.wallet-page{padding:16px 12px 50px}.wallet-balance-card{min-height:112px;padding:20px}.wallet-balance-card p{margin-bottom:10px;font-size:14px}.wallet-balance-card strong{font-size:30px}.wallet-balance-card .el-button{width:68px;height:40px}.wallet-ledger-card{padding:22px 15px}.wallet-ledger-heading{margin-bottom:17px}.wallet-ledger-heading h1{font-size:22px}.wallet-ledger-heading p{font-size:13px}.wallet-table{min-width:920px}.wallet-table th,.wallet-table td{padding:0 9px}}
</style>
