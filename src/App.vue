<template>
  <AppNavigation />
  <div class="app-content--with-header">
    <router-view />
  </div>
</template>

<script setup>
import AppNavigation from './components/navigation/AppNavigation.vue'
</script>

<style>
.app-content--with-header { padding-top: 78px; }
@media (max-width: 760px) { .app-content--with-header { padding-top: 68px; } }
</style>
