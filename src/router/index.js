import { createRouter, createWebHistory } from 'vue-router'

import { useAuthSession } from '../stores/authSession'
import { useRecognitionSession } from '../stores/recognitionSession'

const LoginView = () => import('../views/login/LoginView.vue')
const HomeView = () => import('../views/home/HomeView.vue')
const AIGenerateView = () => import('../views/ai-generate/AIGenerateView.vue')
const RecognitionResultView = () => import('../views/ai-generate/RecognitionResultView.vue')
const RecognitionAnalysisView = () => import('../views/ai-generate/RecognitionAnalysisView.vue')
const KnowledgeCardView = () => import('../views/ai-generate/KnowledgeCardView.vue')
const KnowledgeGraphView = () => import('../views/ai-generate/KnowledgeGraphView.vue')
const GalleryView = () => import('../views/gallery/GalleryView.vue')
const KnowledgeView = () => import('../views/knowledge/KnowledgeView.vue')
const ProfileView = () => import('../views/profile/ProfileView.vue')
const PublishWorkView = () => import('../views/profile/PublishWorkView.vue')
const WorkDetailView = () => import('../views/work-detail/WorkDetailView.vue')
const StatusView = () => import('../views/system/StatusView.vue')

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
      meta: { requiresRecognitionResult: true },
    },
    {
      path: '/ai-generate/analyzing',
      name: 'recognition-analysis',
      component: RecognitionAnalysisView,
      meta: { requiresRecognitionTask: true },
    },
    {
      path: '/ai-generate/result/knowledge-card',
      name: 'recognition-card',
      component: KnowledgeCardView,
      meta: { requiresRecognitionResult: true },
    },
    {
      path: '/ai-generate/result/knowledge-graph',
      name: 'recognition-graph',
      component: KnowledgeGraphView,
      meta: { requiresRecognitionResult: true },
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
      path: '/knowledge/manage',
      name: 'knowledge-manage',
      component: KnowledgeView,
      meta: { requiresAuth: true, roles: ['expert', 'admin'] },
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
    {
      path: '/forbidden',
      name: 'forbidden',
      component: StatusView,
      props: { status: 403 },
    },
    {
      path: '/:pathMatch(.*)*',
      name: 'not-found',
      component: StatusView,
      props: { status: 404 },
    },
  ],
})

router.beforeEach((to) => {
  const { isAuthenticated, userRole } = useAuthSession()
  const { currentTask, hasRunnableTask, hasRecognitionResult } = useRecognitionSession()
  if (to.meta.requiresAuth && !isAuthenticated.value) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (Array.isArray(to.meta.roles) && !to.meta.roles.includes(userRole.value)) {
    return { name: 'forbidden', query: { from: to.fullPath } }
  }
  if (to.meta.requiresRecognitionTask) {
    if (hasRecognitionResult.value) {
      return {
        name: 'recognition-result',
        query: { category: currentTask.value.resultCategory },
      }
    }
    if (!hasRunnableTask.value) {
      return { name: 'ai-generate', query: { reason: 'missing-task' } }
    }
    if (!isAuthenticated.value) {
      return { name: 'login', query: { redirect: to.fullPath } }
    }
  }
  if (to.meta.requiresRecognitionResult && !hasRecognitionResult.value) {
    return hasRunnableTask.value
      ? { name: 'recognition-analysis' }
      : { name: 'ai-generate', query: { reason: 'missing-result' } }
  }
})

export default router
