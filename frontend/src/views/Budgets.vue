<script setup>
import { computed, onMounted, ref } from 'vue';
import { createBudget, deleteBudget, fetchBudgets, fetchCategories, fetchOverBudgetItems } from '../api/client';

const loading = ref(true);
const err = ref('');
const budgets = ref([]);
const categories = ref([]);
const overBudgetItems = ref([]);
const busy = ref(false);

const selectedMonth = ref(new Date().toISOString().slice(0, 7));
const newBudgetCategory = ref('');
const newBudgetAmount = ref('');

const expenseCategories = computed(() => categories.value.filter(c => c.appliesTo === 'EXPENSE'));

const availableCategories = computed(() => {
  const usedCategoryIds = budgets.value.map(b => b.categoryId);
  return expenseCategories.value.filter(c => !usedCategoryIds.includes(c.id));
});

async function load() {
  loading.value = true;
  err.value = '';
  try {
    const [b, c, o] = await Promise.all([
      fetchBudgets({ month: selectedMonth.value }),
      fetchCategories(),
      fetchOverBudgetItems({ month: selectedMonth.value })
    ]);
    budgets.value = b;
    categories.value = c;
    overBudgetItems.value = o;
  } catch (e) {
    err.value = String(e.message || e);
  } finally {
    loading.value = false;
  }
}

async function onCreate() {
  if (!newBudgetCategory.value || !newBudgetAmount.value) return;
  busy.value = true;
  err.value = '';
  try {
    const amount = parseFloat(newBudgetAmount.value);
    if (isNaN(amount) || amount <= 0) {
      throw new Error('请输入有效的预算金额');
    }
    budgets.value = await createBudget({
      categoryId: newBudgetCategory.value,
      month: selectedMonth.value,
      amount: amount
    });
    newBudgetCategory.value = '';
    newBudgetAmount.value = '';
    overBudgetItems.value = await fetchOverBudgetItems({ month: selectedMonth.value });
  } catch (e) {
    err.value = String(e.message || e);
  } finally {
    busy.value = false;
  }
}

async function onDelete(id) {
  if (!confirm('确定删除该预算？')) return;
  busy.value = true;
  err.value = '';
  try {
    await deleteBudget(id);
    await load();
  } catch (e) {
    err.value = String(e.message || e);
  } finally {
    busy.value = false;
  }
}

function money(n) {
  const v = Number(n || 0);
  return v.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

function percent(n) {
  const v = Number(n || 0);
  return v.toFixed(2) + '%';
}

function getProgressBarClass(executionRate) {
  const rate = Number(executionRate || 0);
  if (rate >= 100) return 'progress-bar danger';
  if (rate >= 80) return 'progress-bar warning';
  return 'progress-bar';
}

function getProgressWidth(executionRate) {
  const rate = Number(executionRate || 0);
  return Math.min(100, Math.max(0, rate)) + '%';
}

onMounted(load);
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="h1">预算管理</h1>
        <p class="sub">按月设置支出分类预算，查看执行情况与超支预警。</p>
      </div>
      <div class="row" style="gap: 10px; align-items: center">
        <input 
          type="month" 
          v-model="selectedMonth" 
          style="padding: 8px 12px; border: 1px solid #ddd; border-radius: 4px"
          @change="load"
        />
        <button class="btn" :disabled="loading || busy" type="button" @click="load">刷新</button>
      </div>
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
            <div class="muted" style="font-size: 12px">已支出: ¥{{ money(item.actualAmount) }}</div>
          </div>
        </div>
      </div>
    </div>

    <div class="card soft" style="margin-top: 14px">
      <div style="font-weight: 700; margin-bottom: 10px">新增预算</div>
      <div class="row" style="flex-wrap: wrap; gap: 10px">
        <div class="field" style="min-width: 200px; flex: 1">
          <label for="budgetCategory">支出分类</label>
          <select 
            id="budgetCategory" 
            v-model="newBudgetCategory"
            :disabled="availableCategories.length === 0"
          >
            <option value="">请选择分类</option>
            <option v-for="c in availableCategories" :key="c.id" :value="c.id">{{ c.name }}</option>
          </select>
          <div v-if="availableCategories.length === 0" class="muted" style="font-size: 12px; margin-top: 4px">
            当月所有支出分类已设置预算
          </div>
        </div>
        <div class="field" style="min-width: 160px">
          <label for="budgetAmount">预算金额 (¥)</label>
          <input 
            id="budgetAmount" 
            v-model="newBudgetAmount" 
            type="number" 
            min="0.01" 
            step="0.01"
            placeholder="例如：10000.00"
          />
        </div>
        <div class="field" style="align-self: end">
          <button 
            class="btn primary" 
            type="button" 
            :disabled="busy || !newBudgetCategory || !newBudgetAmount || parseFloat(newBudgetAmount) <= 0"
            @click="onCreate"
          >
            创建预算
          </button>
        </div>
      </div>
    </div>

    <div class="card" style="margin-top: 14px">
      <div class="toolbar" style="margin-bottom: 10px">
        <div style="font-weight: 700">预算执行情况</div>
        <span class="muted" style="font-size: 12px">共 {{ budgets.length }} 个预算</span>
      </div>
      
      <div v-if="loading" class="muted">加载中…</div>
      
      <div v-else-if="budgets.length === 0" class="muted" style="padding: 20px 0; text-align: center">
        暂无预算数据，请先创建预算
      </div>
      
      <div v-else>
        <table class="table">
          <thead>
            <tr>
              <th>分类名称</th>
              <th class="mono" style="width: 140px">预算金额</th>
              <th class="mono" style="width: 140px">已支出</th>
              <th class="mono" style="width: 140px">剩余</th>
              <th style="width: 200px">执行率</th>
              <th style="width: 100px">状态</th>
              <th style="width: 100px"></th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="b in budgets" :key="b.id" :class="{ 'over-budget': b.isOverBudget }">
              <td>{{ b.categoryName }}</td>
              <td class="mono">¥{{ money(b.budgetAmount) }}</td>
              <td class="mono">¥{{ money(b.actualAmount) }}</td>
              <td class="mono" :class="b.remainingAmount >= 0 ? 'good' : 'bad'">
                ¥{{ money(b.remainingAmount) }}
              </td>
              <td>
                <div class="progress" style="height: 20px">
                  <div 
                    :class="getProgressBarClass(b.executionRate)" 
                    :style="{ width: getProgressWidth(b.executionRate) }"
                  >
                    <span class="mono" style="font-size: 11px">{{ percent(b.executionRate) }}</span>
                  </div>
                </div>
              </td>
              <td>
                <span v-if="b.isOverBudget" class="pill danger">超支</span>
                <span v-else-if="b.executionRate >= 80" class="pill warning">预警</span>
                <span v-else class="pill success">正常</span>
              </td>
              <td>
                <button class="btn danger" type="button" :disabled="busy" @click="onDelete(b.id)">删除</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </div>
</template>

<style scoped>
.over-budget {
  background-color: #fff5f5;
}

.progress {
  background-color: #e9ecef;
  border-radius: 4px;
  overflow: hidden;
}

.progress-bar {
  height: 100%;
  background-color: #28a745;
  transition: width 0.3s ease;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
}

.progress-bar.warning {
  background-color: #ffc107;
}

.progress-bar.danger {
  background-color: #dc3545;
}

.pill {
  display: inline-block;
  padding: 4px 10px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 600;
}

.pill.success {
  background-color: #d4edda;
  color: #155724;
}

.pill.warning {
  background-color: #fff3cd;
  color: #856404;
}

.pill.danger {
  background-color: #f8d7da;
  color: #721c24;
}

@media (max-width: 900px) {
  .page-head {
    flex-direction: column;
    align-items: flex-start;
    gap: 10px;
  }
}
</style>
