import { createRouter, createWebHistory } from 'vue-router';
import Dashboard from '../views/Dashboard.vue';
import Transactions from '../views/Transactions.vue';
import Categories from '../views/Categories.vue';
import Budgets from '../views/Budgets.vue';

const routes = [
  { path: '/', name: 'dashboard', component: Dashboard, meta: { title: '概览' } },
  { path: '/transactions', name: 'transactions', component: Transactions, meta: { title: '收支流水' } },
  { path: '/categories', name: 'categories', component: Categories, meta: { title: '收支分类' } },
  { path: '/budgets', name: 'budgets', component: Budgets, meta: { title: '预算管理' } }
];

const router = createRouter({
  history: createWebHistory(),
  routes
});

router.afterEach((to) => {
  const base = '公司财务';
  document.title = to.meta.title ? `${to.meta.title} · ${base}` : base;
});

export default router;
