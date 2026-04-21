<script setup>
import { computed, onMounted, ref } from 'vue';
import { RouterLink } from 'vue-router';
import { fetchCategories, fetchSummary, fetchTransactions, fetchBudgets, fetchOverBudgetItems } from '../api/client';

const loading = ref(true);
const err = ref('');
const summary = ref({ totalIncome: 0, totalExpense: 0, balance: 0 });
const categories = ref([]);
const txs = ref([]);
const budgets = ref([]);
const overBudgetItems = ref([]);

const incomeCats = computed(() => categories.value.filter((c) => c.appliesTo === 'INCOME'));
const expenseCats = computed(() => categories.value.filter((c) => c.appliesTo === 'EXPENSE'));

const topExpense = computed(() => {
  const map = new Map();
  for (const t of txs.value) {
    if (t.type !== 'EXPENSE') continue;
    const key = t.categoryName || t.categoryId;
    map.set(key, (map.get(key) || 0) + Number(t.amount));
  }
  return [...map.entries()]
    .sort((a, b) => b[1] - a[1])
    .slice(0, 5);
});

function money(n) {
  const v = Number(n || 0);
  return v.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

function percent(n) {
  const v = Number(n || 0);
  return v.toFixed(2) + '%';
}

async function load() {
  loading.value = true;
  err.value = '';
  try {
    const [s, c, t, b, o] = await Promise.all([
      fetchSummary({}),
      fetchCategories(),
      fetchTransactions({}),
      fetchBudgets({}),
      fetchOverBudgetItems({})
    ]);
    summary.value = s;
    categories.value = c;
    txs.value = t.slice(0, 8);
    budgets.value = b;
    overBudgetItems.value = o;
  } catch (e) {
    err.value = String(e.message || e);
  } finally {
    loading.value = false;
  }
}

onMounted(load);
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="h1">概览</h1>
        <p class="sub">快速查看公司收支合计与近期流水（全量时间范围）。</p>
      </div>
      <button class="btn" :disabled="loading" type="button" @click="load">刷新</button>
    </div>

    <p v-if="err" class="error">{{ err }}</p>

    <div v-if="overBudgetItems.length > 0" class="card" style="margin-top: 14px; border-color: #f5c6cb; background-color: #f8d7da">
      <div style="font-weight: 700; color: #721c24; margin-bottom: 10px">
        ⚠️ 超支预警（{{ overBudgetItems.length }} 项）
      </div>
      <div class="grid" style="grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 10px">
        <div v-for="item in overBudgetItems" :key="item.id" class="row" style="justify-content: space-between; padding: 10px; background: #fff; border-radius: 4px">
          <div>
            <div style="font-weight: 600">{{ item.categoryName }}</div>
            <div class="muted" style="font-size: 12px">预算: ¥{{ money(item.budgetAmount) }}</div>
          </div>
          <div class="mono" style="text-align: right">
            <div style="color: #dc3545; font-weight: 600">超支 ¥{{ money(item.overBudgetAmount) }}</div>
            <div class="muted" style="font-size: 12px">执行率: {{ percent(item.executionRate) }}</div>
          </div>
        </div>
      </div>
    </div>

    <div class="grid cols-3" style="margin-top: 14px">
      <div class="card kpi">
        <div class="kpi-label">总收入</div>
        <div class="kpi-value good mono">¥ {{ money(summary.totalIncome) }}</div>
        <div class="muted" style="font-size: 12px">收入类：{{ incomeCats.length }} 个分类</div>
      </div>
      <div class="card kpi">
        <div class="kpi-label">总支出</div>
        <div class="kpi-value bad mono">¥ {{ money(summary.totalExpense) }}</div>
        <div class="muted" style="font-size: 12px">支出类：{{ expenseCats.length }} 个分类</div>
      </div>
      <div class="card kpi">
        <div class="kpi-label">预算执行情况</div>
        <div v-if="budgets.length > 0" class="kpi-value mono" :class="overBudgetItems.length > 0 ? 'bad' : 'good'">
          {{ budgets.length }} 个预算
        </div>
        <div v-else class="kpi-value mono muted">暂无预算</div>
        <div class="muted" style="font-size: 12px">
          <RouterLink to="/budgets">查看预算管理</RouterLink>
        </div>
      </div>
    </div>

    <div class="grid" style="margin-top: 14px; grid-template-columns: 1.2fr 0.8fr; gap: 14px">
      <div class="card soft" style="min-width: 0">
        <div class="toolbar" style="margin-bottom: 10px">
          <div style="font-weight: 700">近期流水</div>
          <RouterLink class="btn" to="/transactions">去管理</RouterLink>
        </div>

        <div v-if="loading" class="muted">加载中…</div>
        <table v-else class="table">
          <thead>
            <tr>
              <th>日期</th>
              <th>类型</th>
              <th>摘要</th>
              <th class="mono">金额</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="t in txs" :key="t.id">
              <td class="mono">{{ t.occurredOn }}</td>
              <td>
                <span class="pill" :class="t.type === 'INCOME' ? 'income' : 'expense'">
                  {{ t.type === 'INCOME' ? '收入' : '支出' }}
                </span>
              </td>
              <td>{{ t.title }}</td>
              <td class="mono">¥ {{ money(t.amount) }}</td>
            </tr>
          </tbody>
        </table>
      </div>

      <div class="card soft">
        <div style="font-weight: 700; margin-bottom: 10px">支出 Top 5（按分类汇总）</div>
        <div v-if="loading" class="muted">加载中…</div>
        <div v-else-if="topExpense.length === 0" class="muted">暂无支出数据</div>
        <div v-else class="grid" style="gap: 10px">
          <div v-for="[name, amt] in topExpense" :key="name" class="row" style="justify-content: space-between">
            <div class="muted">{{ name }}</div>
            <div class="mono" style="font-weight: 700">¥ {{ money(amt) }}</div>
          </div>
        </div>

        <div style="height: 12px"></div>
        <RouterLink class="btn primary" to="/categories" style="width: 100%; display: inline-block; text-align: center"
          >维护分类</RouterLink
        >
      </div>
    </div>
  </div>
</template>

<style scoped>
@media (max-width: 980px) {
  .grid[style*='grid-template-columns'] {
    grid-template-columns: 1fr !important;
  }
}
</style>
