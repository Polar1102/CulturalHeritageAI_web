import { createRouter, createWebHistory } from 'vue-router'

import LoginView from '../views/login/LoginView.vue'
import HomeView from '../views/home/HomeView.vue'
import AIGenerateView from '../views/ai-generate/AIGenerateView.vue'
import RecognitionResultView from '../views/ai-generate/RecognitionResultView.vue'
import GalleryView from '../views/gallery/GalleryView.vue'
import KnowledgeView from '../views/knowledge/KnowledgeView.vue'
import ProfileView from '../views/profile/ProfileView.vue'
import PublishWorkView from '../views/profile/PublishWorkView.vue'
import WorkDetailView from '../views/work-detail/WorkDetailView.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      redirect: '/home',
    },
    {
      path: '/login',
      name: 'login',
      component: LoginView,
    },
    {
      path: '/home',
      name: 'home',
      component: HomeView,
    },
    {
      path: '/ai-generate',
      name: 'ai-generate',
      component: AIGenerateView,
    },
    {
      path: '/ai-generate/result',
      name: 'recognition-result',
      component: RecognitionResultView,
    },
    {
      path: '/gallery',
      name: 'gallery',
      component: GalleryView,
    },
    {
      path: '/knowledge',
      name: 'knowledge',
      component: KnowledgeView,
    },
    {
      path: '/profile',
      name: 'profile',
      component: ProfileView,
    },
    {
      path: '/profile/works/publish',
      name: 'publish-work',
      component: PublishWorkView,
    },
    {
      path: '/work/:id',
      name: 'work-detail',
      component: WorkDetailView,
    },
  ],
})

export default router
