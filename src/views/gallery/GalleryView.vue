<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { request } from '../../api/request'
import { mapWork } from '../../api/heritage'
import { useAuthSession } from '../../stores/authSession'

const route = useRoute()
const router = useRouter()
const keyword = ref('')
const clickedCategory = ref('')
const likedWorks = ref(new Set())
const { isAuthenticated, currentUser } = useAuthSession()
const favorites = ref(new Set())
const pending = new Set()
const isFavorite = (_, id) => favorites.value.has(id)
const loadMessage = ref('正在加载作品…')
let categoryTimer
onBeforeUnmount(() => window.clearTimeout(categoryTimer))

const categories = [
  { id: 'all', label: '全部' },
  { id: 'porcelain', label: '瓷器' },
  { id: 'embroidery', label: '刺绣' },
  { id: 'mask', label: '脸谱' },
  { id: 'latest', label: '最新' },
  { id: 'popular', label: '热门' },
]

const works = ref([])

const activeCategory = computed(() => {
  const category = String(route.query.category || 'all')
  return categories.some(item => item.id === category) ? category : 'all'
})

const page = computed(() => Math.max(1, Number.parseInt(String(route.query.page), 10) || 1))
const hasNext = ref(false)
const visibleWorks = works

watch(() => route.query.keyword, (value) => {
  keyword.value = typeof value === 'string' ? value : ''
}, { immediate: true })

function chooseCategory(id) {
  window.clearTimeout(categoryTimer)
  clickedCategory.value = id
  categoryTimer = window.setTimeout(() => { clickedCategory.value = '' }, 420)
  router.push({ name: 'gallery', query: { keyword: route.query.keyword, category: id === 'all' ? undefined : id } })
}

function submitSearch() {
  router.replace({ name: 'gallery', query: { category: route.query.category, keyword: keyword.value.trim() || undefined } })
}

function changePage(next) {
  router.push({ name: 'gallery', query: { ...route.query, page: next === 1 ? undefined : next } })
}

watch([activeCategory, () => route.query.keyword, page, currentUser], async ([category, query, number], _, onCleanup) => {
  const controller = new AbortController()
  onCleanup(() => controller.abort())
  const { signal } = controller
  works.value = []
  hasNext.value = false
  loadMessage.value = '正在加载作品…'
  try {
    const { items, hasNext: more } = await request.get('/works/public/page', {
      params: {
        sort: category === 'popular' ? 'popular' : 'latest',
        category: ({ porcelain: 'porcelain', embroidery: 'embroidery', mask: 'facepaint' })[category],
        keyword: typeof query === 'string' ? query : '',
        page: number,
      }, signal,
    })
    if (signal.aborted) return
    works.value = items.map(mapWork)
    hasNext.value = more
    favorites.value = new Set(items.filter((item) => item.favorited).map((item) => item.work_id))
    likedWorks.value = new Set(items.filter((item) => item.liked).map((item) => item.work_id))
    loadMessage.value = '没有符合条件的作品'
  } catch (error) {
    if (!signal.aborted) loadMessage.value = error.message
  }
}, { immediate: true })

async function toggleInteraction(id, type) {
  if (!isAuthenticated.value)
    return router.push({ name: 'login', query: { redirect: route.fullPath } })
  const key = `${id}:${type}`
  const userId = currentUser.value?.userId
  if (pending.has(key)) return
  pending.add(key)
  try {
    const { action } = await request.post(`/works/${id}/${type}`)
    if (currentUser.value?.userId !== userId) return
    const state = type === 'like' ? likedWorks : favorites
    const next = new Set(state.value)
    const wasActive = next.has(id)
    if (['liked', 'favorited'].includes(action)) next.add(id)
    else next.delete(id)
    state.value = next
    if (type === 'like' && wasActive !== next.has(id)) {
      const work = works.value.find((item) => item.id === id)
      if (work) work.likes = Math.max(0, work.likes + (next.has(id) ? 1 : -1))
    }
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    pending.delete(key)
  }
}

const toggleLike = (id) => toggleInteraction(id, 'like')
const toggleWorkFavorite = (work) => toggleInteraction(work.id, 'favorite')

</script>

<template>
  <main class="knowledge-square">
    <section class="square-toolbar">
      <nav class="square-categories" aria-label="作品分类">
        <button
          v-for="category in categories"
          :key="category.id"
          type="button"
          :class="{
            active: activeCategory === category.id,
            'is-clicking': clickedCategory === category.id,
          }"
          @click="chooseCategory(category.id)"
        >
          {{ category.label }}
        </button>
      </nav>

      <div class="square-actions">
        <form class="square-search" role="search" @submit.prevent="submitSearch">
          <input v-model="keyword" type="search" placeholder="搜索作品、作者或纹样" aria-label="搜索作品、作者或纹样" />
          <button type="submit" aria-label="提交搜索">
            <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="10.5" cy="10.5" r="6.5" /><path d="m15.5 15.5 5 5" /></svg>
          </button>
        </form>
        <button class="publish-work" type="button" @click="router.push('/profile/works/publish')">发布作品</button>
      </div>
    </section>

    <section class="square-grid" aria-live="polite">
      <article
        v-for="work in visibleWorks"
        :key="work.id"
        class="square-card"
        :class="[work.layout, work.tone]"
        tabindex="0"
        @click="router.push(`/work/${work.id}`)"
        @keydown.enter="router.push(`/work/${work.id}`)"
      >
        <div class="square-card__image" :style="{ backgroundImage: `url(${work.imageUrl})`, backgroundPosition: work.position }"></div>
        <div class="square-card__shade"></div>
        <div class="square-card__meta">
          <div class="square-card__title"><h2>{{ work.title }}</h2><span>{{ work.tag }}</span></div>
          <div class="square-card__footer">
            <span class="author-avatar">{{ work.author.slice(0, 1) }}</span>
            <small>{{ work.author }}</small>
            <button
              class="favorite-button"
              type="button"
              :class="{ collected: isFavorite('work', work.id) }"
              :aria-label="isFavorite('work', work.id) ? '取消收藏' : '收藏作品'"
              @click.stop="toggleWorkFavorite(work)"
            >
              {{ isFavorite('work', work.id) ? '★' : '☆' }}
            </button>
            <button
              class="like-button"
              type="button"
              :class="{ liked: likedWorks.has(work.id) }"
              :aria-label="likedWorks.has(work.id) ? '取消喜欢' : '喜欢作品'"
              @click.stop="toggleLike(work.id)"
            >
              {{ likedWorks.has(work.id) ? '♥' : '♡' }} {{ work.likes }}
            </button>
          </div>
        </div>
      </article>

      <div v-if="!visibleWorks.length" class="square-empty">
        <strong>{{ loadMessage }}</strong>
        <button type="button" @click="router.push({ name: 'gallery' })">查看全部作品</button>
      </div>
    </section>
    <nav v-if="page > 1 || hasNext" class="square-pagination" aria-label="作品分页">
      <button type="button" :disabled="page <= 1" @click="changePage(page - 1)">上一页</button>
      <span>第 {{ page }} 页</span>
      <button type="button" :disabled="!hasNext" @click="changePage(page + 1)">下一页</button>
    </nav>
  </main>
</template>

<style scoped>
.square-pagination { display: flex; justify-content: center; align-items: center; gap: 16px; margin-top: 24px; }
.knowledge-square {
  min-height: calc(100vh - 78px);
  padding: 24px clamp(28px, 4.3vw, 72px) 28px;
  color: #e5ded3;
  background:
    radial-gradient(circle at 82% 13%, rgba(126,91,45,.055), transparent 29%),
    #090909;
}

.square-toolbar {
  max-width: 1536px;
  height: 74px;
  margin: auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 35px;
}

.square-categories { height: 100%; display: flex; align-items: center; gap: 42px; }
.square-categories button {
  position: relative;
  padding: 0;
  color: rgba(232,227,218,.76);
  background: transparent;
  border: 0;
  font-family: inherit;
  font-size: 17px;
  cursor: pointer;
  transition: color .27s ease, transform .27s ease, text-shadow .27s ease;
}
.square-categories button::after { content: ''; position: absolute; left: 50%; bottom: -15px; width: 0; height: 2px; background: #d8ad6f; transform: translateX(-50%); transition: width .3s ease; }
.square-categories button:hover { color: #e4bc80; text-shadow: 0 0 13px rgba(216,173,111,.18); transform: translateY(-2px); }
.square-categories button.active { color: #e2b775; font-weight: 600; }
.square-categories button.active::after { width: 36px; }
.square-categories button.is-clicking { animation: category-pulse .4s ease; }
@keyframes category-pulse { 45% { color: #19130c; text-shadow: none; transform: scale(.92); } 55% { background: #d8b47e; } }

.square-actions { display: flex; align-items: center; gap: 20px; }
.square-search { width: 310px; height: 46px; display: flex; align-items: center; overflow: hidden; background: rgba(5,5,5,.72); border: 1px solid rgba(210,210,210,.22); border-radius: 10px; transition: border-color .25s ease, box-shadow .25s ease; }
.square-search:focus-within { border-color: rgba(215,174,111,.72); box-shadow: 0 0 0 3px rgba(215,174,111,.06); }
.square-search input { min-width: 0; height: 100%; flex: 1; padding: 0 18px; color: #e2ddd5; background: transparent; border: 0; outline: 0; font: inherit; }
.square-search input::placeholder { color: rgba(218,214,207,.42); }
.square-search input::-webkit-search-cancel-button { display: none; }
.square-search button { width: 50px; height: 100%; display: grid; place-items: center; color: #cbb792; background: transparent; border: 0; cursor: pointer; }
.square-search svg { width: 21px; fill: none; stroke: currentColor; stroke-linecap: round; stroke-width: 1.5; }
.publish-work { width: 134px; height: 46px; color: #19130d; background: linear-gradient(110deg,#cfaf7a,#ead6b3); border: 1px solid #dfc395; border-radius: 8px; font-family: inherit; font-size: 16px; font-weight: 600; cursor: pointer; transition: transform .25s ease, box-shadow .25s ease, background .25s ease; }
.publish-work:hover { background: #f0d8ae; box-shadow: 0 9px 25px rgba(0,0,0,.32), 0 0 19px rgba(224,192,141,.12); transform: translateY(-3px); }
.publish-work:active { transform: scale(.96); }

.square-grid {
  max-width: 1536px;
  margin: 0 auto;
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  grid-auto-flow: dense;
  grid-auto-rows: 223px;
  gap: 16px;
}

.square-card {
  position: relative;
  min-width: 0;
  overflow: hidden;
  background: #101111;
  border: 1px solid rgba(255,255,255,.075);
  border-radius: 9px;
  cursor: pointer;
  box-shadow: 0 9px 26px rgba(0,0,0,.22);
  transition: border-color .3s ease, box-shadow .3s ease, transform .32s cubic-bezier(.2,.8,.2,1);
}
.square-card.tall { grid-row: span 2; }
.square-card__image { position: absolute; inset: 0; background-repeat: no-repeat; background-size: cover; transition: transform .55s ease, filter .4s ease; }
.square-card.warm .square-card__image { filter: sepia(.34) saturate(.72) brightness(.77); }
.square-card.soft .square-card__image { filter: grayscale(.12) brightness(.7); }
.square-card.deep .square-card__image { filter: saturate(.68) contrast(1.13) brightness(.57); }
.square-card__shade { position: absolute; inset: 0; background: linear-gradient(180deg, transparent 53%, rgba(3,3,3,.28) 67%, rgba(3,3,3,.96) 100%); }
.square-card__meta { position: absolute; inset: auto 16px 14px; }
.square-card__title { display: flex; align-items: center; gap: 10px; }
.square-card h2 { margin: 0; overflow: hidden; color: #f0ebe4; font-size: 16px; font-weight: 600; text-overflow: ellipsis; white-space: nowrap; }
.square-card__title span { flex: none; padding: 4px 8px; color: rgba(226,215,197,.72); background: rgba(132,116,92,.18); border-radius: 5px; font-size: 10px; }
.square-card__footer { margin-top: 11px; display: flex; align-items: center; color: rgba(225,220,212,.6); }
.author-avatar { width: 23px; height: 23px; display: grid; place-items: center; color: #2a2118; background: #c7b291; border-radius: 50%; font-size: 9px; }
.square-card__footer small { margin-left: 7px; font-size: 11px; }
.square-card__footer button { padding: 3px; color: rgba(235,231,225,.65); background: transparent; border: 0; font-family: inherit; font-size: 12px; cursor: pointer; transition: color .22s ease, transform .22s ease; }
.square-card__footer .favorite-button { margin-left: auto; color: #d8ad6f; font-size: 18px; line-height: 1; }
.square-card__footer .like-button { margin-left: 8px; }
.square-card__footer button:hover,.square-card__footer button.liked,.square-card__footer button.collected { color: #efbd72; transform: scale(1.1); }
.square-card:hover { z-index: 2; border-color: rgba(215,174,111,.42); box-shadow: 0 18px 42px rgba(0,0,0,.42), 0 0 0 1px rgba(215,174,111,.04); transform: translateY(-6px); }
.square-card:hover .square-card__image { filter: brightness(.9) saturate(1.04); transform: scale(1.045); }
.square-card:active { transform: translateY(-2px) scale(.985); }
.square-empty { grid-column: 1/-1; min-height: 300px; display: grid; place-content: center; justify-items: center; gap: 18px; color: rgba(234,227,216,.58); border: 1px dashed rgba(213,173,111,.25); border-radius: 10px; }
.square-empty button { padding: 10px 17px; color: #17120c; background: #d8b67f; border: 0; border-radius: 7px; cursor: pointer; }

@media (max-width: 1180px) {
  .square-toolbar { height: auto; padding-block: 18px; align-items: stretch; flex-direction: column; }
  .square-actions { justify-content: flex-end; }
  .square-grid { grid-template-columns: repeat(3,1fr); }
}
@media (max-width: 760px) {
  .knowledge-square { padding-inline: 15px; }
  .square-categories { gap: 27px; overflow-x: auto; padding-bottom: 16px; }
  .square-actions { align-items: stretch; flex-direction: column; }
  .square-search,.publish-work { width: 100%; }
  .square-grid { grid-template-columns: repeat(2,1fr); grid-auto-rows: 190px; gap: 10px; }
  .square-card.tall { grid-row: span 1; }
}
@media (max-width: 440px) { .square-grid { grid-template-columns: 1fr; }.square-card { min-height: 230px; } }
@media (prefers-reduced-motion: reduce) { .knowledge-square *, .knowledge-square *::before, .knowledge-square *::after { animation: none !important; transition: none !important; } }
</style>
