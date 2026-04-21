<script setup>
import { computed, onMounted, ref, watch } from 'vue';
import { createTransaction, deleteTransaction, fetchCategories, fetchTransactions, updateTransaction } from '../api/client';

const loading = ref(true);
const err = ref('');
const items = ref([]);
const categories = ref([]);

const filterType = ref('');
const filterCategory = ref('');
const filterFrom = ref('');
const filterTo = ref('');

const dialogOpen = ref(false);
const editingId = ref(null);
const busy = ref(false);

const form = ref({
  type: 'EXPENSE',
  amount: '',
  categoryId: '',
  occurredOn: '',
  title: '',
  remark: ''
});

const filteredCategories = computed(() => {
  const t = form.value.type;
  return categories.value.filter((c) => c.appliesTo === t);
});

watch(
  () => form.value.type,
  () => {
    const allowed = new Set(filteredCategories.value.map((c) => c.id));
    if (form.value.categoryId && !allowed.has(form.value.categoryId)) {
      form.value.categoryId = '';
    }
  }
);

function todayISO() {
  const d = new Date();
  const pad = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

async function loadCategories() {
  categories.value = await fetchCategories();
}

async function loadTxs() {
  const params = {};
  if (filterType.value) params.type = filterType.value;
  if (filterFrom.value) params.from = filterFrom.value;
  if (filterTo.value) params.to = filterTo.value;
  if (filterCategory.value) params.categoryId = filterCategory.value;
  items.value = await fetchTransactions(params);
}

async function load() {
  loading.value = true;
  err.value = '';
  try {
    await loadCategories();
    await loadTxs();
  } catch (e) {
    err.value = String(e.message || e);
  } finally {
    loading.value = false;
  }
}

function openCreate() {
  editingId.value = null;
  form.value = {
    type: 'EXPENSE',
    amount: '',
    categoryId: '',
    occurredOn: todayISO(),
    title: '',
    remark: ''
  };
  dialogOpen.value = true;
}

function openEdit(row) {
  editingId.value = row.id;
  form.value = {
    type: row.type,
    amount: String(row.amount),
    categoryId: row.categoryId,
    occurredOn: row.occurredOn,
    title: row.title,
    remark: row.remark || ''
  };
  dialogOpen.value = true;
}

function closeDialog() {
  dialogOpen.value = false;
}

async function save() {
  busy.value = true;
  err.value = '';
  try {
    const body = {
      type: form.value.type,
      amount: Number(form.value.amount),
      categoryId: form.value.categoryId,
      occurredOn: form.value.occurredOn,
      title: form.value.title,
      remark: form.value.remark
    };
    if (editingId.value == null) {
      await createTransaction(body);
    } else {
      await updateTransaction(editingId.value, body);
    }
    closeDialog();
    await load();
  } catch (e) {
    err.value = String(e.message || e);
  } finally {
    busy.value = false;
  }
}

async function onDelete(id) {
  if (!confirm('确定删除该流水？')) return;
  busy.value = true;
  err.value = '';
  try {
    await deleteTransaction(id);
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

const categoryOptions = computed(() => categories.value);

onMounted(load);
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="h1">收支流水</h1>
        <p class="sub">按日期记录收入 / 支出；支持筛选、编辑与删除。</p>
      </div>
      <div class="row">
        <button class="btn" :disabled="loading || busy" type="button" @click="load">刷新</button>
        <button class="btn primary" type="button" @click="openCreate">新增流水</button>
      </div>
    </div>

    <div class="card soft" style="margin-top: 14px">
      <div class="toolbar">
        <div class="row">
          <div class="field" style="min-width: 140px">
            <label for="ftype">类型</label>
            <select id="ftype" v-model="filterType">
              <option value="">全部</option>
              <option value="INCOME">收入</option>
              <option value="EXPENSE">支出</option>
            </select>
          </div>
          <div class="field" style="min-width: 220px">
            <label for="fcat">分类</label>
            <select id="fcat" v-model="filterCategory">
              <option value="">全部</option>
              <option v-for="c in categoryOptions" :key="c.id" :value="c.id">{{ c.name }}（{{ c.appliesTo === 'INCOME' ? '收入' : '支出' }}）</option>
            </select>
          </div>
          <div class="field" style="min-width: 160px">
            <label for="ffrom">开始日期</label>
            <input id="ffrom" v-model="filterFrom" type="date" />
          </div>
          <div class="field" style="min-width: 160px">
            <label for="fto">结束日期</label>
            <input id="fto" v-model="filterTo" type="date" />
          </div>
          <div class="field" style="align-self: end">
            <button class="btn" type="button" :disabled="loading || busy" @click="load">应用筛选</button>
          </div>
        </div>
      </div>
    </div>

    <p v-if="err" class="error">{{ err }}</p>

    <div class="card" style="margin-top: 14px">
      <div v-if="loading" class="muted" style="padding: 10px">加载中…</div>
      <table v-else class="table">
        <thead>
          <tr>
            <th>日期</th>
            <th>类型</th>
            <th>分类</th>
            <th>摘要</th>
            <th class="mono">金额</th>
            <th style="width: 190px"></th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="t in items" :key="t.id">
            <td class="mono">{{ t.occurredOn }}</td>
            <td>
              <span class="pill" :class="t.type === 'INCOME' ? 'income' : 'expense'">
                {{ t.type === 'INCOME' ? '收入' : '支出' }}
              </span>
            </td>
            <td>{{ t.categoryName }}</td>
            <td>
              <div style="font-weight: 600">{{ t.title }}</div>
              <div v-if="t.remark" class="muted" style="font-size: 12px; margin-top: 4px">{{ t.remark }}</div>
            </td>
            <td class="mono" style="font-weight: 700">¥ {{ money(t.amount) }}</td>
            <td>
              <div class="row" style="justify-content: flex-end">
                <button class="btn" type="button" :disabled="busy" @click="openEdit(t)">编辑</button>
                <button class="btn danger" type="button" :disabled="busy" @click="onDelete(t.id)">删除</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="dialogOpen" class="dialog-backdrop" role="presentation" @click.self="closeDialog">
      <div class="dialog" role="dialog" aria-modal="true">
        <div class="dialog-head">
          <div class="dialog-title">{{ editingId == null ? '新增流水' : '编辑流水' }}</div>
          <button class="btn" type="button" :disabled="busy" @click="closeDialog">关闭</button>
        </div>

        <div class="form-grid">
          <div class="field">
            <label for="ftype2">类型</label>
            <select id="ftype2" v-model="form.type">
              <option value="INCOME">收入</option>
              <option value="EXPENSE">支出</option>
            </select>
          </div>
          <div class="field">
            <label for="famount">金额</label>
            <input id="famount" v-model="form.amount" inputmode="decimal" placeholder="例如：1234.56" />
          </div>

          <div class="field span-2">
            <label for="fcat2">分类</label>
            <select id="fcat2" v-model="form.categoryId">
              <option value="" disabled>请选择</option>
              <option v-for="c in filteredCategories" :key="c.id" :value="c.id">{{ c.name }}</option>
            </select>
          </div>

          <div class="field span-2">
            <label for="fdate">发生日期</label>
            <input id="fdate" v-model="form.occurredOn" type="date" />
          </div>

          <div class="field span-2">
            <label for="ftitle">摘要</label>
            <input id="ftitle" v-model="form.title" maxlength="120" placeholder="例如：客户回款 / 房租缴纳" />
          </div>

          <div class="field span-2">
            <label for="fremark">备注（可选）</label>
            <textarea id="fremark" v-model="form.remark" maxlength="500" placeholder="补充说明…"></textarea>
          </div>
        </div>

        <div class="dialog-actions">
          <button class="btn" type="button" :disabled="busy" @click="closeDialog">取消</button>
          <button
            class="btn primary"
            type="button"
            :disabled="busy || !form.title.trim() || !form.categoryId || !form.occurredOn || !form.amount"
            @click="save"
          >
            保存
          </button>
        </div>
      </div>
    </div>
  </div>
</template>
