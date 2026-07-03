<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<template>
  <button class="knowledge-entry" type="button" @click="router.push('/knowledge')">
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path d="M19.8 3.9c-4.7.2-8.1 1.8-10.2 4.7-1.7 2.4-2 5.1-1 7.2 2.1 1 4.8.7 7.2-1 2.9-2.1 4.5-5.5 4.7-10.2a.7.7 0 0 0-.7-.7Z" />
      <path d="M4 20c2.6-4.3 5.8-7.3 10-9.4" />
    </svg>
    <span>知识探索</span>
  </button>
</template>
