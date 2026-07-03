<script setup>
import { useRouter } from 'vue-router'
import NavigationBrand from './NavigationBrand.vue'
import NavigationLinks from './NavigationLinks.vue'
import KnowledgeExploreButton from './KnowledgeExploreButton.vue'
import './navigation.css'

const router = useRouter()
</script>

<template>
  <header class="heritage-header heritage-header--guest">
    <NavigationBrand />
    <NavigationLinks />
    <div class="heritage-header__actions">
      <KnowledgeExploreButton />
      <div class="auth-actions" aria-label="账户入口">
        <button class="auth-button auth-button--login" type="button" @click="router.push('/login')">登录</button>
        <button class="auth-button auth-button--register" type="button" @click="router.push('/login?mode=register')">注册</button>
      </div>
    </div>
  </header>
</template>
