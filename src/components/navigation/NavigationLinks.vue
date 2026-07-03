<script setup>
import { ref } from 'vue'

const items = [
  { label: '首页', to: '/home' },
  { label: '智能识读', to: '/ai-generate' },
  { label: '作品广场', to: '/gallery' },
  { label: '我的', to: '/profile' },
]

const clickingPath = ref('')
let clickTimer

function playClick(path) {
  window.clearTimeout(clickTimer)
  clickingPath.value = path
  clickTimer = window.setTimeout(() => {
    clickingPath.value = ''
  }, 460)
}
</script>

<template>
  <nav class="heritage-nav__links" aria-label="主导航">
    <router-link
      v-for="item in items"
      :key="item.to"
      :to="item.to"
      :class="{ 'is-clicking': clickingPath === item.to }"
      @click="playClick(item.to)"
    >
      <span>{{ item.label }}</span>
    </router-link>
  </nav>
</template>
