import { createRouter, createWebHistory } from 'vue-router'

import LoginView from '../views/login/LoginView.vue'
import HomeView from '../views/home/HomeView.vue'
import AIGenerateView from '../views/ai-generate/AIGenerateView.vue'
import RecognitionResultView from '../views/ai-generate/RecognitionResultView.vue'
import RecognitionAnalysisView from '../views/ai-generate/RecognitionAnalysisView.vue'
import KnowledgeCardView from '../views/ai-generate/KnowledgeCardView.vue'
import KnowledgeGraphView from '../views/ai-generate/KnowledgeGraphView.vue'
import GalleryView from '../views/gallery/GalleryView.vue'
import KnowledgeView from '../views/knowledge/KnowledgeView.vue'
import ProfileView from '../views/profile/ProfileView.vue'
import PublishWorkView from '../views/profile/PublishWorkView.vue'
import WorkDetailView from '../views/work-detail/WorkDetailView.vue'
import { useAuthSession } from '../stores/authSession'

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
      path: '/ai-generate/analyzing',
      name: 'recognition-analysis',
      component: RecognitionAnalysisView,
    },
    {
      path: '/ai-generate/result/knowledge-card',
      name: 'recognition-card',
      component: KnowledgeCardView,
    },
    {
      path: '/ai-generate/result/knowledge-graph',
      name: 'recognition-graph',
      component: KnowledgeGraphView,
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
      meta: { requiresAuth: true },
    },
    {
      path: '/profile/works/publish',
      name: 'publish-work',
      component: PublishWorkView,
      meta: { requiresAuth: true },
    },
    {
      path: '/work/:id',
      name: 'work-detail',
      component: WorkDetailView,
    },
  ],
})

router.beforeEach((to) => {
  const { isAuthenticated } = useAuthSession()
  if (to.meta.requiresAuth && !isAuthenticated.value) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
})

export default router
