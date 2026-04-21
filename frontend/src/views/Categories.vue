<script setup>
import { computed, onMounted, ref } from 'vue';
import { createCategory, deleteCategory, fetchCategories } from '../api/client';

const loading = ref(true);
const err = ref('');
const items = ref([]);
const name = ref('');
const appliesTo = ref('EXPENSE');
const busy = ref(false);

const income = computed(() => items.value.filter((c) => c.appliesTo === 'INCOME'));
const expense = computed(() => items.value.filter((c) => c.appliesTo === 'EXPENSE'));

async function load() {
  loading.value = true;
  err.value = '';
  try {
    items.value = await fetchCategories();
  } catch (e) {
    err.value = String(e.message || e);
  } finally {
    loading.value = false;
  }
}

async function onCreate() {
  busy.value = true;
  err.value = '';
  try {
    await createCategory({ name: name.value, appliesTo: appliesTo.value });
    name.value = '';
    await load();
  } catch (e) {
    err.value = String(e.message || e);
  } finally {
    busy.value = false;
  }
}

async function onDelete(id) {
  if (!confirm('确定删除该分类？关联流水会被一并删除。')) return;
  busy.value = true;
  err.value = '';
  try {
    await deleteCategory(id);
    await load();
  } catch (e) {
    err.value = String(e.message || e);
  } finally {
    busy.value = false;
  }
}

onMounted(load);
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="h1">收支分类</h1>
        <p class="sub">分类绑定「收入 / 支出」类型；创建流水时会校验匹配关系。</p>
      </div>
      <button class="btn" :disabled="loading || busy" type="button" @click="load">刷新</button>
    </div>

    <p v-if="err" class="error">{{ err }}</p>

    <div class="card soft" style="margin-top: 14px">
      <div style="font-weight: 700; margin-bottom: 10px">新增分类</div>
      <div class="row">
        <div class="field" style="min-width: 240px; flex: 1">
          <label for="cname">名称</label>
          <input id="cname" v-model="name" maxlength="64" placeholder="例如：差旅费" />
        </div>
        <div class="field" style="min-width: 200px">
          <label for="capplies">适用类型</label>
          <select id="capplies" v-model="appliesTo">
            <option value="INCOME">收入</option>
            <option value="EXPENSE">支出</option>
          </select>
        </div>
        <div class="field" style="align-self: end">
          <button class="btn primary" type="button" :disabled="busy || !name.trim()" @click="onCreate">创建</button>
        </div>
      </div>
    </div>

    <div class="grid" style="margin-top: 14px; grid-template-columns: 1fr 1fr; gap: 14px">
      <div class="card">
        <div class="toolbar" style="margin-bottom: 10px">
          <div style="font-weight: 700">收入分类</div>
          <span class="muted" style="font-size: 12px">{{ income.length }} 项</span>
        </div>
        <div v-if="loading" class="muted">加载中…</div>
        <table v-else class="table">
          <thead>
            <tr>
              <th>名称</th>
              <th style="width: 120px"></th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="c in income" :key="c.id">
              <td>{{ c.name }}</td>
              <td>
                <button class="btn danger" type="button" :disabled="busy" @click="onDelete(c.id)">删除</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div class="card">
        <div class="toolbar" style="margin-bottom: 10px">
          <div style="font-weight: 700">支出分类</div>
          <span class="muted" style="font-size: 12px">{{ expense.length }} 项</span>
        </div>
        <div v-if="loading" class="muted">加载中…</div>
        <table v-else class="table">
          <thead>
            <tr>
              <th>名称</th>
              <th style="width: 120px"></th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="c in expense" :key="c.id">
              <td>{{ c.name }}</td>
              <td>
                <button class="btn danger" type="button" :disabled="busy" @click="onDelete(c.id)">删除</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </div>
</template>

<style scoped>
@media (max-width: 900px) {
  .grid[style*='grid-template-columns'] {
    grid-template-columns: 1fr !important;
  }
}
</style>
