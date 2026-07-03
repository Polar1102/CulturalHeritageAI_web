<script setup>
import { onBeforeUnmount, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthSession } from '../../stores/authSession'
import avatarUrl from '../../assets/images/default-avatar.svg'
import NavigationBrand from './NavigationBrand.vue'
import NavigationLinks from './NavigationLinks.vue'
import KnowledgeExploreButton from './KnowledgeExploreButton.vue'
import './navigation.css'

const router = useRouter()
const { signOut } = useAuthSession()
const menuOpen = ref(false)

function closeMenu(event) {
  if (!event.target.closest('.user-menu')) menuOpen.value = false
}

function logout() {
  signOut()
  menuOpen.value = false
  router.push('/home')
}

window.addEventListener('click', closeMenu)
onBeforeUnmount(() => window.removeEventListener('click', closeMenu))
</script>

<template>
  <header class="heritage-header heritage-header--user">
    <NavigationBrand />
    <NavigationLinks />
    <div class="heritage-header__actions">
      <KnowledgeExploreButton />
      <div class="user-menu">
        <button
          class="user-menu__trigger"
          type="button"
          :aria-expanded="menuOpen"
          aria-haspopup="menu"
          aria-label="打开用户菜单"
          @click.stop="menuOpen = !menuOpen"
        >
          <img :src="avatarUrl" alt="用户头像" />
          <svg class="user-menu__chevron" viewBox="0 0 12 8" aria-hidden="true"><path d="m1 1.2 5 5 5-5" /></svg>
        </button>
        <Transition name="menu-pop">
          <div v-if="menuOpen" class="user-menu__panel" role="menu">
            <button type="button" role="menuitem" @click="router.push('/profile'); menuOpen = false">个人中心</button>
            <button type="button" role="menuitem" @click="logout">退出登录</button>
          </div>
        </Transition>
      </div>
    </div>
  </header>
</template>
