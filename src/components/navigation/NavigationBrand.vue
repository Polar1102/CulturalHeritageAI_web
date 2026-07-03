<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<template>
  <button class="heritage-brand" type="button" aria-label="返回首页" @click="router.push('/home')">
    <svg class="heritage-brand__mark" viewBox="0 0 42 42" aria-hidden="true">
      <path d="M21 2.8 36.7 12v18L21 39.2 5.3 30V12Z" />
      <path d="M21 8.8 31.6 15v12L21 33.2 10.4 27V15Z" />
      <path d="m21 13.2 6.8 4v7.7l-6.8 4-6.8-4v-7.7Z" />
      <path d="M21 13.2v15.7M14.2 17.2l13.6 7.7M27.8 17.2l-13.6 7.7" />
    </svg>
    <span>文遗智识</span>
  </button>
</template>
