<template>
  <a class="skip-link" href="#main-content">跳到主要内容</a>
  <AppNavigation />
  <div id="main-content" class="app-content--with-header">
    <router-view />
  </div>
  <p class="sr-only" aria-live="polite" aria-atomic="true">{{ routeAnnouncement }}</p>
</template>

<script setup>
import { nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import AppNavigation from './components/navigation/AppNavigation.vue'

const route = useRoute()
const routeAnnouncement = ref('')
const stopRouteWatch = watch(
  () => route.fullPath,
  async () => {
    await nextTick()
    const main = document.querySelector('#main-content main')
    const heading = main?.querySelector('h1')?.textContent?.trim() || '文遗智识'
    routeAnnouncement.value = `已进入${heading}`
    document.title = `${heading} - 文遗智识`
    if (main) {
      main.setAttribute('tabindex', '-1')
      main.focus({ preventScroll: true })
    }
  },
  { immediate: true, flush: 'post' },
)

onBeforeUnmount(stopRouteWatch)
</script>

<style>
.app-content--with-header { padding-top: 78px; }
.app-content--with-header main:focus { outline: none; }
.skip-link { position: fixed; z-index: 20000; top: 8px; left: 8px; padding: 10px 14px; color: #17120c; background: #e2c18c; border-radius: 5px; transform: translateY(-160%); transition: transform .2s; }
.skip-link:focus { transform: translateY(0); }
@media (max-width: 760px) { .app-content--with-header { padding-top: 68px; } }
</style>
