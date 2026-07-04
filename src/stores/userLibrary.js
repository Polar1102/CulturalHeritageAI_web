import { computed, reactive, watch } from 'vue'
import { galleryWorks, knowledgeCards, knowledgeGraphs } from '../data/heritageContent'

const STORAGE_KEY = 'cultural-heritage-user-library-v1'

function asFavorite(item, type = item.type || 'work') {
  return { ...item, type, key: `${type}:${item.id}` }
}

const defaultFavorites = [
  asFavorite(galleryWorks[0]),
  asFavorite(galleryWorks[1]),
  asFavorite(galleryWorks[2]),
  asFavorite(galleryWorks[3]),
  asFavorite(knowledgeCards.porcelain[0], 'knowledge'),
  asFavorite(knowledgeGraphs.mask, 'graph'),
]

const defaultFeedbacks = [
  { id: 'feedback-1', sourceId: 'history-1', imageKey: 'porcelainVase', position: 'center 62%', category: 'porcelain', tag: '瓷器', result: '瓷器 / 清代 / 景德镇窑 / 青花 / 缠枝莲纹梅瓶', type: 'correct', typeLabel: '正确', note: '分类准确，纹样与年代判断符合。', submittedAt: '2024-05-18 14:32' },
  { id: 'feedback-2', sourceId: 'history-2', imageKey: 'tieDyeArtwork', position: 'center', category: 'embroidery', tag: '刺绣', result: '刺绣 / 苏绣 / 花鸟纹 / 清代', type: 'partial', typeLabel: '部分正确', note: '工艺判断正确，年代应为民国时期。', submittedAt: '2024-05-17 10:11' },
  { id: 'feedback-3', sourceId: 'history-3', imageKey: 'maskArtwork', position: '22% 50%', category: 'mask', tag: '脸谱', result: '脸谱 / 京剧脸谱 / 关羽 / 整脸', type: 'wrong', typeLabel: '错误', note: '此脸谱应为“张飞”，并非关羽。', submittedAt: '2024-05-16 16:45' },
  { id: 'feedback-4', sourceId: 'history-4', imageKey: 'porcelainBackdrop', position: '78% 52%', category: 'porcelain', tag: '瓷器', result: '瓷器 / 明代 / 景德镇窑 / 青花 / 花卉纹碗', type: 'correct', typeLabel: '正确', note: '确认无误。', submittedAt: '2024-05-15 09:22' },
]

function loadState() {
  try {
    const saved = JSON.parse(localStorage.getItem(STORAGE_KEY))
    if (Array.isArray(saved?.favorites) && Array.isArray(saved?.feedbacks)) return saved
  } catch {
    // 本地缓存损坏时回到演示初始数据。
  }
  return { favorites: defaultFavorites, feedbacks: defaultFeedbacks }
}

const state = reactive(loadState())

watch(state, (value) => {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(value))
}, { deep: true })

function isFavorite(type, id) {
  return state.favorites.some((item) => item.key === `${type}:${id}`)
}

function toggleFavorite(item, type = item.type || 'work') {
  const key = `${type}:${item.id}`
  const index = state.favorites.findIndex((favorite) => favorite.key === key)
  if (index >= 0) {
    state.favorites.splice(index, 1)
    return false
  }
  state.favorites.unshift(asFavorite(item, type))
  return true
}

function submitFeedback(payload) {
  const index = state.feedbacks.findIndex((item) => item.sourceId === payload.sourceId)
  const entry = {
    id: index >= 0 ? state.feedbacks[index].id : `feedback-${Date.now()}`,
    submittedAt: new Date().toLocaleString('zh-CN', { hour12: false }).replaceAll('/', '-'),
    ...payload,
  }
  if (index >= 0) {
    state.feedbacks.splice(index, 1, entry)
    return { created: false, entry }
  }
  state.feedbacks.unshift(entry)
  return { created: true, entry }
}

export function useUserLibrary() {
  return {
    favorites: computed(() => state.favorites),
    feedbacks: computed(() => state.feedbacks),
    favoriteCount: computed(() => state.favorites.length),
    feedbackCount: computed(() => state.feedbacks.length),
    isFavorite,
    toggleFavorite,
    submitFeedback,
  }
}
