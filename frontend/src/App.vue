<script setup>
import { RouterLink, RouterView } from 'vue-router';
</script>

<template>
  <div class="layout">
    <aside class="sidebar">
      <div class="brand">
        <div class="brand-mark">财</div>
        <div class="brand-text">
          <div class="brand-title">公司财务</div>
          <div class="brand-sub">内存演示版 · 无数据库</div>
        </div>
      </div>

      <nav class="nav">
        <RouterLink class="nav-item" to="/">概览</RouterLink>
        <RouterLink class="nav-item" to="/transactions">收支流水</RouterLink>
        <RouterLink class="nav-item" to="/categories">收支分类</RouterLink>
        <RouterLink class="nav-item" to="/budgets">预算管理</RouterLink>
      </nav>

      <div class="sidebar-foot">
        <div class="hint">数据仅存于服务端进程内存，重启后恢复示例数据。</div>
      </div>
    </aside>

    <main class="main">
      <RouterView />
    </main>
  </div>
</template>
