<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import avatarUrl from '../../assets/images/default-avatar.svg'
import porcelainBackdrop from '../../assets/images/recognition-porcelain-bg.png'
import { request, resolveApiAssetUrl } from '../../api/request'
import { fromApiCategory, getWorkImage, mapWork, recognitionPayload, recognitionResults, toApiCategory } from '../../api/heritage'
import { ROLE_OPTIONS, useAuthSession } from '../../stores/authSession'
import { useRecognitionSession } from '../../stores/recognitionSession'
import { useModalFocus } from '../../composables/useModalFocus'

const route = useRoute()
const router = useRouter()
const validSections = ['home', 'works', 'history', 'favorites', 'feedback', 'settings']
const activeSection = ref(
  validSections.includes(route.query.section) ? route.query.section : 'home',
)
const clickingSection = ref('')
const showProfileEditor = ref(false)
const showWorkEditor = ref(false)
const profileEditorRoot = ref(null)
const workEditorRoot = ref(null)
const openWorkMenu = ref(null)
const workCategory = ref('all')
const workVisibility = ref('all')
const historyCategory = ref('all')
const historyFeedback = ref('all')
const historySearch = ref('')
const startDate = ref('')
const endDate = ref('')
const favoriteOffset = ref(0)
const favoriteTab = ref('work')
const favoriteSearch = ref('')
const feedbackFilter = ref('all')
const historyPage = ref(1)
const isSettingsEditing = ref(false)
const showIdentityRequest = ref(false)
let menuTimer

useModalFocus(showProfileEditor, profileEditorRoot, () => {
  showProfileEditor.value = false
})
useModalFocus(showWorkEditor, workEditorRoot, () => {
  showWorkEditor.value = false
})

const { currentUser, roleLabel, userRole, isExpert, updateProfile } = useAuthSession()
const { setRecognitionTask } = useRecognitionSession()
const HISTORY_PAGE_SIZE = 4

const profile = reactive({
  name: currentUser.value?.displayName || '',
  role: roleLabel.value,
  email: currentUser.value?.email || '',
  phone: currentUser.value?.phone || '',
  bio: currentUser.value?.bio || '',
})
const profileDraft = reactive({
  name: profile.name,
  bio: profile.bio,
  email: profile.email,
  phone: profile.phone,
})
const workDraft = reactive({ id: null, title: '', category: 'porcelain', description: '' })
const identityRequest = reactive({
  targetRole: 'expert',
  reason: '',
  materialName: '',
  submitted: false,
})

const sections = [
  { id: 'home', label: '个人概览', icon: '⌂', description: '个人数据、最近识读与收藏概览' },
  { id: 'works', label: '我的作品', icon: '♜', description: '管理已发布作品与隐私状态' },
  { id: 'history', label: '识读历史', icon: '◷', description: '查看过去的文物识读和反馈记录' },
  { id: 'favorites', label: '我的收藏', icon: '☆', description: '收藏的器物、纹样和知识卡片' },
  { id: 'feedback', label: '反馈记录', icon: '◌', description: '识读纠错、补充资料及处理进度' },
  { id: 'settings', label: '账号设置', icon: '⚙', description: '账户资料、通知与隐私偏好' },
]

const stats = computed(() => [
  { label: '我的作品', value: myWorks.value.length, icon: '♙', section: 'works' },
  { label: '识读历史', value: historyItems.value.length, icon: '⌗', section: 'history' },
  { label: '我的收藏', value: favoriteCount.value, icon: '☆', section: 'favorites' },
  { label: '反馈记录', value: feedbackCount.value, icon: '▢', section: 'feedback' },
])

const historyItems = ref([])
const myWorks = ref([])
const workFavorites = ref([])
const libraryFavorites = computed(() => workFavorites.value)
const favoriteCount = computed(() => libraryFavorites.value.length)
const libraryFeedbacks = computed(() => historyItems.value.filter((item) => item.type))
const feedbackCount = computed(() => libraryFeedbacks.value.length)
const profileError = ref('')
const images = new Set()
const dataController = new AbortController()
let active = true

async function loadWorks() {
  const rows = await request.get('/works/mine', { signal: dataController.signal })
  const works = rows.map(mapWork)
  if (!active) return
  myWorks.value = works.map((work) => ({ ...work, image: work.visibility === 'public' ? work.imageUrl : '' }))
  await Promise.all(myWorks.value.map(async (work) => {
    if (work.image) return
    const image = await getWorkImage(work, dataController.signal)
    if (image.startsWith('blob:')) {
      if (!active) return URL.revokeObjectURL(image)
      images.add(image)
    }
    work.image = image
  }))
}

async function loadFavorites() {
  const rows = await request.get('/works/favorites', { signal: dataController.signal })
  workFavorites.value = rows.map(mapWork).map((work) => ({ ...work, imageUrl: work.visibility === 'public' ? work.imageUrl : '' }))
}

async function loadHistory() {
  const rows = await request.get(`/users/${currentUser.value.userId}/recognition-history`, { signal: dataController.signal })
  historyItems.value = rows.map((row) => {
    const payload = recognitionPayload(row.results_json)
    const category = ({ 瓷器: 'porcelain', 刺绣: 'embroidery', 脸谱: 'mask', 未知: 'auto' })[payload?.category]
      || fromApiCategory(row.specified_category) || 'auto'
    const results = recognitionResults(payload)
    const path = results[0]?.path || '暂无识读结果'
    const status = { correct: '正确', partial: '部分正确', wrong: '错误' }[row.user_feedback]
    return {
      id: row.task_id, category, results, path, title: path, result: path,
      image: resolveApiAssetUrl(row.image_path), position: 'center', tag: { porcelain: '瓷器', embroidery: '刺绣', mask: '脸谱' }[category] || '自动识读',
      confidence: Math.round(Number(results[0]?.confidence || 0) * 100),
      date: String(row.created_at || '').replace('T', ' '),
      type: row.user_feedback, typeLabel: status, note: row.feedback_text,
      status: status || '未反馈', feedback: status ? 'feedback' : 'unfeedback',
    }
  })
}

onMounted(async () => {
  const outcomes = await Promise.allSettled([loadWorks(), loadFavorites(), loadHistory()])
  if (active && outcomes.some((item) => item.status === 'rejected'))
    profileError.value = '部分个人数据加载失败，请刷新重试。'
})

onBeforeUnmount(() => {
  active = false
  dataController.abort()
  for (const url of images) URL.revokeObjectURL(url)
})

const favoriteWorks = computed(() => libraryFavorites.value.filter((item) => item.type === 'work'))
const rotatedFavorites = computed(() => {
  const list = favoriteWorks.value
  return list.length
    ? list.map((_, index) => list[(index + favoriteOffset.value) % list.length]).slice(0, 5)
    : []
})
const filteredFavorites = computed(() => {
  const query = favoriteSearch.value.trim().toLowerCase()
  return libraryFavorites.value.filter(
    (item) =>
      item.type === favoriteTab.value &&
      (!query ||
        `${item.title} ${item.tag} ${item.summary || item.description || ''}`
          .toLowerCase()
          .includes(query)),
  )
})
const filteredFeedbacks = computed(() =>
  libraryFeedbacks.value.filter(
    (item) => feedbackFilter.value === 'all' || item.type === feedbackFilter.value,
  ),
)
const currentSection = computed(
  () => sections.find((section) => section.id === activeSection.value) || sections[0],
)
const currentRoleOption = computed(
  () => ROLE_OPTIONS.find((item) => item.id === userRole.value) || ROLE_OPTIONS[0],
)
const roleChangeOptions = computed(() => ROLE_OPTIONS.filter((item) => item.id !== userRole.value))
const filteredWorks = computed(() =>
  myWorks.value.filter(
    (item) =>
      (workCategory.value === 'all' || item.category === workCategory.value) &&
      (workVisibility.value === 'all' || item.visibility === workVisibility.value),
  ),
)
const filteredHistory = computed(() =>
  historyItems.value.filter((item) => {
    const matchCategory = historyCategory.value === 'all' || item.category === historyCategory.value
    const matchFeedback = historyFeedback.value === 'all' || item.feedback === historyFeedback.value
    const query = historySearch.value.trim().toLowerCase()
    const day = item.date.slice(0, 10)
    const matchStart = !startDate.value || day >= startDate.value
    const matchEnd = !endDate.value || day <= endDate.value
    return (
      matchCategory &&
      matchFeedback &&
      matchStart &&
      matchEnd &&
      (!query || `${item.title}${item.path}${item.tag}`.toLowerCase().includes(query))
    )
  }),
)
const totalHistoryPages = computed(() =>
  Math.max(1, Math.ceil(filteredHistory.value.length / HISTORY_PAGE_SIZE)),
)
const paginatedHistory = computed(() =>
  filteredHistory.value.slice(
    (historyPage.value - 1) * HISTORY_PAGE_SIZE,
    historyPage.value * HISTORY_PAGE_SIZE,
  ),
)
const historyPageButtons = computed(() =>
  Array.from({ length: totalHistoryPages.value }, (_, index) => index + 1),
)

watch(
  () => route.query.section,
  (section) => {
    activeSection.value = validSections.includes(section) ? section : 'home'
  },
)

watch([currentUser, roleLabel], () => {
  profile.name = currentUser.value?.displayName || profile.name
  profile.email = currentUser.value?.email || profile.email
  profile.phone = currentUser.value?.phone || profile.phone
  profile.bio = currentUser.value?.bio || profile.bio
  profile.role = roleLabel.value
  if (!showProfileEditor.value && !isSettingsEditing.value) syncProfileDraft()
})

watch([historyCategory, historyFeedback, historySearch, startDate, endDate], () => {
  historyPage.value = 1
})

watch(
  userRole,
  () => {
    identityRequest.targetRole = roleChangeOptions.value[0]?.id || 'visitor'
  },
  { immediate: true },
)

watch(totalHistoryPages, (pages) => {
  if (historyPage.value > pages) historyPage.value = pages
})

function activateSection(id) {
  window.clearTimeout(menuTimer)
  clickingSection.value = id
  router.push(id === 'home' ? { name: 'profile' } : { name: 'profile', query: { section: id } })
  menuTimer = window.setTimeout(() => {
    clickingSection.value = ''
  }, 420)
}

function openProfileEditor() {
  syncProfileDraft()
  showProfileEditor.value = true
}

function syncProfileDraft() {
  Object.assign(profileDraft, {
    name: profile.name,
    bio: profile.bio,
    email: profile.email,
    phone: profile.phone,
  })
}

async function applyProfileDraft() {
  if (!profileDraft.name.trim()) return ElMessage.warning('昵称不能为空')
  const payload = {
    name: profileDraft.name.trim(),
    bio: profileDraft.bio.trim(),
    email: profileDraft.email.trim(),
    phone: profileDraft.phone.trim(),
  }
  try {
    if (!await updateProfile({ ...payload, displayName: payload.name })) return false
    Object.assign(profile, payload)
    return true
  } catch (error) {
    ElMessage.error(error.message)
    return false
  }
}

async function saveProfile() {
  if (!await applyProfileDraft()) return
  showProfileEditor.value = false
  ElMessage.success('个人资料已更新')
}

function startSettingsEdit() {
  syncProfileDraft()
  isSettingsEditing.value = true
}

function cancelSettingsEdit() {
  syncProfileDraft()
  isSettingsEditing.value = false
}

async function saveSettingsProfile() {
  if (!await applyProfileDraft()) return
  isSettingsEditing.value = false
  ElMessage.success('账号资料已保存')
}

function changeHistoryPage(page) {
  historyPage.value = Math.min(Math.max(page, 1), totalHistoryPages.value)
}

function handleIdentityMaterial(event) {
  identityRequest.materialName = event.target.files?.[0]?.name || ''
}

function submitIdentityRequest() {
  if (identityRequest.targetRole === 'expert' && !identityRequest.materialName)
    return ElMessage.warning('申请文化专家需要上传图片证明材料')
  if (!identityRequest.reason.trim()) return ElMessage.warning('请填写身份变更原因')
  ElMessage.info('当前后端暂无身份变更申请接口')
}

function editWork(item) {
  Object.assign(workDraft, {
    id: item.id,
    title: item.title,
    category: item.category,
    description: item.description,
  })
  openWorkMenu.value = null
  showWorkEditor.value = true
}

async function saveWork() {
  if (!workDraft.title.trim()) return ElMessage.warning('作品标题不能为空')
  try {
    await request.put(`/works/${workDraft.id}`, {
      title: workDraft.title.trim(), category: toApiCategory(workDraft.category),
      description: workDraft.description.trim(),
    })
    await loadWorks()
    showWorkEditor.value = false
    ElMessage.success('作品信息已保存')
  } catch (error) {
    ElMessage.error(error.message)
  }
}

async function togglePrivacy(item) {
  openWorkMenu.value = null
  try {
    const isPublic = item.visibility === 'private'
    await request.put(`/works/${item.id}`, { is_public: isPublic })
    await loadWorks()
    ElMessage.success(isPublic ? '作品已设为公开' : '作品已设为私密')
  } catch (error) {
    ElMessage.error(error.message)
  }
}

async function deleteWork(item) {
  openWorkMenu.value = null
  try {
    await ElMessageBox.confirm(`确定删除作品“${item.title}”吗？删除后无法恢复。`, '删除作品', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  try {
    await request.delete(`/works/${item.id}`)
    await Promise.all([loadWorks(), loadFavorites()])
    ElMessage.success('作品已删除')
  } catch (error) {
    ElMessage.error(error.message)
  }
}

function rerunRecognition(item) {
  setRecognitionTask({ imageData: item.image, imagePath: new URL(item.image).pathname, category: item.category })
  router.push({ name: 'recognition-analysis' })
}

function openHistoryResult(item) {
  setRecognitionTask({
    imageData: item.image,
    fileName: item.title,
    category: item.category,
    resultCategory: item.category,
    analyzedAt: item.date,
    source: 'history',
    backendTaskId: item.id,
    results: item.results,
  })
  router.push({ name: 'recognition-result', query: { category: item.category } })
}

async function removeFavorite(item) {
  try {
    await request.post(`/works/${item.id}/favorite`)
    await loadFavorites()
    ElMessage.success('已更新收藏')
  } catch (error) {
    ElMessage.error(error.message)
  }
}
</script>

<template>
  <main class="profile-page" @click.self="openWorkMenu = null">
    <p v-if="profileError" class="sr-only" role="alert">{{ profileError }}</p>
    <div
      class="profile-ornament profile-ornament--left"
      :style="{ backgroundImage: `url(${porcelainBackdrop})` }"
      aria-hidden="true"
    ></div>
    <div
      class="profile-ornament profile-ornament--right"
      :style="{ backgroundImage: `url(${tieDyeArtwork})` }"
      aria-hidden="true"
    ></div>

    <div class="profile-layout">
      <aside class="profile-sidebar">
        <section class="identity-panel">
          <img class="profile-avatar" :src="avatarUrl" alt="用户头像" />
          <h1>{{ profile.name }}</h1>
          <span class="profile-role">{{ profile.role }}</span>
          <p>{{ profile.bio }}</p>
          <button class="edit-profile" type="button" @click="openProfileEditor">✎ 编辑资料</button>
        </section>

        <nav class="profile-menu" aria-label="个人中心功能">
          <button
            v-for="section in sections"
            :key="section.id"
            type="button"
            :class="{
              active: activeSection === section.id,
              'is-clicking': clickingSection === section.id,
            }"
            @click="activateSection(section.id)"
          >
            <span class="menu-icon">{{ section.icon }}</span
            ><strong>{{ section.label }}</strong
            ><i v-if="activeSection === section.id"></i>
          </button>
        </nav>
      </aside>

      <section class="profile-content">
        <template v-if="activeSection === 'home'">
          <div class="publish-row">
            <button type="button" @click="router.push('/profile/works/publish')">
              发布作品 <span>＋</span>
            </button>
          </div>
          <section class="stat-cards" aria-label="个人数据概览">
            <button
              v-for="stat in stats"
              :key="stat.label"
              type="button"
              @click="activateSection(stat.section)"
            >
              <span class="stat-symbol">{{ stat.icon }}</span
              ><span
                ><small>{{ stat.label }}</small
                ><strong>{{ stat.value }}</strong></span
              ><i>→</i>
            </button>
          </section>

          <section v-if="isExpert" class="expert-entry">
            <div>
              <span>文化专家权限</span>
              <h2>知识条目管理</h2>
              <p>你可以提交新的知识条目，或修订现有知识卡片内容。</p>
            </div>
            <button
              type="button"
              @click="router.push({ name: 'knowledge-manage' })"
            >
              进入专家工作台 →
            </button>
          </section>

          <section class="profile-block history-block">
            <header>
              <h2>最近识读</h2>
              <button type="button" @click="activateSection('history')">
                查看全部 <span>›</span>
              </button>
            </header>
            <div class="history-preview">
              <article v-for="item in historyItems.slice(0, 3)" :key="item.id">
                <img
                  :src="item.image"
                  :style="{ objectPosition: item.position }"
                  :alt="item.title"
                />
                <div>
                  <span class="tag">{{ item.tag }}</span
                  ><strong>{{ item.title }}</strong>
                </div>
                <div class="confidence">
                  <small>置信度</small><b>{{ item.confidence }}%</b>
                </div>
                <time>{{ item.date }}</time
                ><span class="feedback-status"
                  >{{ item.feedback === 'feedback' ? '已反馈' : '待反馈' }} <i></i
                ></span>
                <button type="button" @click="openHistoryResult(item)">
                  查看结果
                </button>
              </article>
            </div>
          </section>

          <section class="profile-block favorites-block">
            <header>
              <h2>我的收藏</h2>
              <button type="button" @click="activateSection('favorites')">
                查看全部 <span>›</span>
              </button>
            </header>
            <div class="favorite-grid">
              <article
                v-for="item in rotatedFavorites"
                :key="item.id"
                tabindex="0"
                @click="router.push(`/work/${item.id}`)"
                @keydown.enter="router.push(`/work/${item.id}`)"
              >
                <div
                  class="favorite-image"
                  :style="{
                    backgroundImage: `url(${item.imageUrl})`,
                    backgroundPosition: item.position,
                  }"
                ></div>
                <div class="favorite-copy">
                  <span class="tag">{{ item.tag }}</span>
                  <h3>{{ item.title }}</h3>
                  <small>★ 已收藏</small>
                </div>
              </article>
              <button
                v-if="favoriteWorks.length"
                class="carousel-next"
                type="button"
                aria-label="下一组收藏"
                @click="favoriteOffset = (favoriteOffset + 1) % favoriteWorks.length"
              >
                ›
              </button>
            </div>
          </section>
        </template>

        <template v-else-if="activeSection === 'works'">
          <header class="section-heading">
            <div>
              <h2>我的作品</h2>
              <p>管理你上传的瓷器、刺绣与脸谱作品</p>
            </div>
            <button
              class="primary-action"
              type="button"
              @click="router.push('/profile/works/publish')"
            >
              发布作品 <span>＋</span>
            </button>
          </header>
          <div class="filter-bar works-filters">
            <div class="filter-group">
              <button
                v-for="item in [
                  { id: 'all', label: '全部' },
                  { id: 'porcelain', label: '瓷器' },
                  { id: 'embroidery', label: '刺绣' },
                  { id: 'mask', label: '脸谱' },
                ]"
                :key="item.id"
                :class="{ active: workCategory === item.id }"
                type="button"
                @click="workCategory = item.id"
              >
                {{ item.label }}
              </button>
            </div>
            <div class="filter-group visibility-group">
              <button
                v-for="item in [
                  { id: 'all', label: '全部状态' },
                  { id: 'public', label: '公开' },
                  { id: 'private', label: '私密' },
                ]"
                :key="item.id"
                :class="{ active: workVisibility === item.id }"
                type="button"
                @click="workVisibility = item.id"
              >
                {{ item.label }}
              </button>
            </div>
          </div>
          <section class="works-grid" aria-live="polite">
            <article v-for="item in filteredWorks" :key="item.id" class="work-card">
              <div class="work-image-wrap">
                <img
                  :src="item.image"
                  :style="{ objectPosition: item.position }"
                  :alt="item.title"
                />
                <span class="visibility-badge" :class="item.visibility">{{
                  item.visibility === 'public' ? '◎ 公开' : '▣ 私密'
                }}</span>
                <div class="work-actions" @click.stop>
                  <button
                    class="work-menu-trigger"
                    type="button"
                    :aria-expanded="openWorkMenu === item.id"
                    :aria-label="`管理${item.title}`"
                    @click="openWorkMenu = openWorkMenu === item.id ? null : item.id"
                  >
                    •••
                  </button>
                  <Transition name="action-fold">
                    <div v-if="openWorkMenu === item.id" class="work-action-panel">
                      <button type="button" @click="editWork(item)">✎ 编辑作品</button>
                      <button type="button" @click="togglePrivacy(item)">
                        {{ item.visibility === 'public' ? '▣ 设为私密' : '◎ 设为公开' }}
                      </button>
                      <button class="danger" type="button" @click="deleteWork(item)">
                        ⌫ 删除作品
                      </button>
                    </div>
                  </Transition>
                </div>
              </div>
              <div class="work-card-copy">
                <h3>{{ item.title }}</h3>
                <span class="tag">{{ item.tag }}</span>
                <div class="work-stats">
                  <span>◉ {{ item.views }}</span
                  ><span>♡ {{ item.likes }}</span
                  ><span>☆ {{ item.stars }}</span>
                </div>
              </div>
            </article>
          </section>
          <div v-if="filteredWorks.length === 0" class="empty-state">没有符合筛选条件的作品</div>
        </template>

        <template v-else-if="activeSection === 'history'">
          <header class="section-heading history-heading">
            <div>
              <h2>识读历史</h2>
              <p>查看过去图片识读记录与反馈状态</p>
            </div>
          </header>
          <div class="history-toolbar">
            <div class="filter-bar">
              <div class="filter-group">
                <button
                  v-for="item in [
                    { id: 'all', label: '全部' },
                    { id: 'porcelain', label: '瓷器' },
                    { id: 'embroidery', label: '刺绣' },
                    { id: 'mask', label: '脸谱' },
                  ]"
                  :key="item.id"
                  :class="{ active: historyCategory === item.id }"
                  type="button"
                  @click="historyCategory = item.id"
                >
                  {{ item.label }}
                </button>
              </div>
              <div class="filter-group visibility-group">
                <button
                  v-for="item in [
                    { id: 'all', label: '全部状态' },
                    { id: 'feedback', label: '已反馈' },
                    { id: 'unfeedback', label: '未反馈' },
                  ]"
                  :key="item.id"
                  :class="{ active: historyFeedback === item.id }"
                  type="button"
                  @click="historyFeedback = item.id"
                >
                  {{ item.label }}
                </button>
              </div>
            </div>
            <div class="history-searches">
              <label
                >▣ <input v-model="startDate" type="date" aria-label="开始日期" />—<input
                  v-model="endDate"
                  type="date"
                  aria-label="结束日期" /></label
              ><label
                ><input v-model="historySearch" type="search" placeholder="搜索识读内容" />⌕</label
              >
            </div>
          </div>
          <section class="history-list">
            <article v-for="item in paginatedHistory" :key="item.id">
              <img :src="item.image" :style="{ objectPosition: item.position }" :alt="item.title" />
              <div class="history-main">
                <div>
                  <span class="tag">{{ item.tag }}</span>
                  <h3>{{ item.title }}</h3>
                </div>
                <p>Top1 路径：{{ item.path }}</p>
                <time>◷ {{ item.date }}</time>
              </div>
              <div class="history-score">
                <small>置信度</small><strong>{{ item.confidence }}%</strong>
              </div>
              <div class="history-result">
                <span :class="`result-${item.status}`">{{ item.status }} <i></i></span>
                <div>
                  <button type="button" @click="openHistoryResult(item)">
                    查看结果</button
                  ><button type="button" @click="rerunRecognition(item)">重新识读</button
                  ><button class="more" type="button">•••</button>
                </div>
              </div>
            </article>
          </section>
          <div v-if="filteredHistory.length === 0" class="empty-state">
            没有符合筛选条件的识读记录
          </div>
          <nav
            v-if="filteredHistory.length > HISTORY_PAGE_SIZE"
            class="pagination"
            aria-label="历史记录分页"
          >
            <button
              type="button"
              :disabled="historyPage === 1"
              @click="changeHistoryPage(historyPage - 1)"
            >
              ‹
            </button>
            <button
              v-for="page in historyPageButtons"
              :key="page"
              type="button"
              :class="{ active: historyPage === page }"
              @click="changeHistoryPage(page)"
            >
              {{ page }}
            </button>
            <button
              type="button"
              :disabled="historyPage === totalHistoryPages"
              @click="changeHistoryPage(historyPage + 1)"
            >
              ›
            </button>
          </nav>
        </template>

        <template v-else-if="activeSection === 'favorites'">
          <header class="section-heading collection-heading">
            <div>
              <h2>我的收藏</h2>
              <p>收藏的作品、知识卡片与知识图谱</p>
            </div>
          </header>
          <div class="collection-toolbar">
            <nav aria-label="收藏类型">
              <button
                v-for="item in [
                  { id: 'work', label: '作品' },
                  { id: 'knowledge', label: '知识卡片' },
                  { id: 'graph', label: '知识图谱' },
                ]"
                :key="item.id"
                :class="{ active: favoriteTab === item.id }"
                type="button"
                @click="favoriteTab = item.id"
              >
                {{ item.label }}
                <span>{{
                  libraryFavorites.filter((favorite) => favorite.type === item.id).length
                }}</span>
              </button>
            </nav>
            <label
              ><input v-model="favoriteSearch" type="search" placeholder="搜索收藏内容" />⌕</label
            >
          </div>
          <section class="collection-grid" :class="`collection-grid--${favoriteTab}`">
            <article
              v-for="item in filteredFavorites"
              :key="item.key"
              :class="`collection-card collection-card--${item.type}`"
              tabindex="0"
              @click="item.type === 'work' && router.push(`/work/${item.id}`)"
              @keydown.enter="item.type === 'work' && router.push(`/work/${item.id}`)"
            >
              <div
                v-if="item.type === 'work'"
                class="collection-art"
                :style="{
                  backgroundImage: `url(${item.imageUrl})`,
                  backgroundPosition: item.position,
                }"
              ></div>
              <div v-else-if="item.type === 'knowledge'" class="collection-knowledge">
                <span>{{ item.icon }}</span
                ><small>KNOWLEDGE CARD</small>
              </div>
              <div v-else class="collection-graph">
                <span v-for="node in item.nodes?.slice(0, 5)" :key="node">{{ node }}</span
                ><i></i><i></i><i></i><i></i>
              </div>
              <div class="collection-copy">
                <span class="tag">{{ item.tag }}</span>
                <h3>{{ item.title }}</h3>
                <p>{{ item.path || item.summary }}</p>
                <button type="button" aria-label="取消收藏" @click.stop="removeFavorite(item)">
                  ★ <span>取消收藏</span>
                </button>
              </div>
            </article>
          </section>
          <div v-if="filteredFavorites.length === 0" class="empty-state">
            暂无符合条件的收藏内容
          </div>
        </template>

        <template v-else-if="activeSection === 'feedback'">
          <header class="section-heading feedback-heading">
            <div>
              <h2>反馈记录</h2>
              <p>查看你对识读结果提交的正确、部分正确或错误反馈</p>
            </div>
          </header>
          <nav class="feedback-filters" aria-label="反馈类型">
            <button
              v-for="item in [
                { id: 'all', label: '全部' },
                { id: 'correct', label: '正确' },
                { id: 'partial', label: '部分正确' },
                { id: 'wrong', label: '错误' },
              ]"
              :key="item.id"
              :class="{ active: feedbackFilter === item.id }"
              type="button"
              @click="feedbackFilter = item.id"
            >
              {{ item.label }}
            </button>
          </nav>
          <div class="feedback-layout">
            <section class="feedback-list">
              <article v-for="item in filteredFeedbacks" :key="item.id">
                <img
                  :src="item.image"
                  :style="{ objectPosition: item.position }"
                  :alt="item.result"
                />
                <div class="feedback-copy">
                  <small>原识别结果</small>
                  <h3>{{ item.result }}</h3>
                  <div>
                    <span
                      ><small>反馈类型</small
                      ><b :class="`feedback-type feedback-type--${item.type}`">{{
                        item.typeLabel
                      }}</b></span
                    ><span
                      ><small>反馈说明</small>
                      <p>{{ item.note }}</p></span
                    >
                  </div>
                </div>
                <div class="feedback-time">
                  <small>识读时间</small><time>{{ item.date }}</time>
                </div>
                <button
                  type="button"
                  aria-label="查看识读结果"
                  @click="openHistoryResult(item)"
                >
                  ›
                </button>
              </article>
              <button class="load-more" type="button" @click="ElMessage.info('已展示全部反馈记录')">
                加载更多⌄
              </button>
            </section>
            <aside class="feedback-aside">
              <div class="orbit"><i></i><i></i><i></i><span>✓</span></div>
              <h3>反馈将用于模型优化</h3>
              <b></b>
              <p>
                你的反馈将进入模型评估与迭代流程，帮助我们提升识读准确性，让文化遗产的理解更接近真实。
              </p>
              <button type="button" @click="router.push('/ai-generate')">继续智能识读 →</button>
            </aside>
          </div>
        </template>

        <template v-else-if="activeSection === 'settings'">
          <header class="section-heading settings-heading">
            <div>
              <h2>账号设置</h2>
              <p>维护个人资料、账号安全与身份信息</p>
            </div>
          </header>
          <section class="settings-stack">
            <form class="settings-card personal-settings" @submit.prevent="saveSettingsProfile">
              <header>
                <div>
                  <span>PROFILE</span>
                  <h3>个人资料</h3>
                </div>
                <button v-if="!isSettingsEditing" type="button" @click="startSettingsEdit">
                  修改
                </button>
              </header>
              <div class="settings-profile-grid">
                <div class="settings-avatar">
                  <img :src="avatarUrl" alt="用户头像" />
                  <button
                    type="button"
                    :disabled="!isSettingsEditing"
                    @click="ElMessage.info('头像上传接口待后端接入')"
                  >
                    更换头像
                  </button>
                  <small>支持 JPG / PNG，2MB 以内</small>
                </div>
                <label
                  >用户名<input
                    v-model="profileDraft.name"
                    :readonly="!isSettingsEditing"
                    maxlength="16"
                /></label>
                <label
                  >邮箱<input
                    v-model="profileDraft.email"
                    :readonly="!isSettingsEditing"
                    type="email"
                /></label>
                <label class="settings-bio"
                  >个人简介<textarea
                    v-model="profileDraft.bio"
                    :readonly="!isSettingsEditing"
                    rows="3"
                    maxlength="100"
                  ></textarea
                  ><small>{{ profileDraft.bio.length }} / 100</small></label
                >
                <label
                  >手机号<input v-model="profileDraft.phone" :readonly="!isSettingsEditing"
                /></label>
              </div>
              <footer v-if="isSettingsEditing">
                <button type="button" @click="cancelSettingsEdit">取消</button>
                <button type="submit">保存修改 ◎</button>
              </footer>
            </form>

            <section class="settings-card identity-settings">
              <header>
                <div>
                  <span>IDENTITY</span>
                  <h3>身份信息</h3>
                </div>
                <button type="button" @click="showIdentityRequest = !showIdentityRequest">
                  {{ showIdentityRequest ? '收起申请' : '身份变更请求' }}
                </button>
              </header>
              <div class="identity-current">
                <div>
                  <b>{{ currentRoleOption.icon }}</b
                  ><strong>{{ currentRoleOption.label }}</strong
                  ><small>当前固定身份</small>
                </div>
                <p>
                  身份由注册时选择确定，成为用户后不可直接修改；如需变更，请提交身份变更请求并等待审核。
                </p>
                <span v-if="identityRequest.submitted">待审核</span>
              </div>
              <Transition name="action-fold">
                <form
                  v-if="showIdentityRequest"
                  class="identity-request"
                  @submit.prevent="submitIdentityRequest"
                >
                  <fieldset>
                    <legend>申请变更为</legend>
                    <button
                      v-for="role in roleChangeOptions"
                      :key="role.id"
                      type="button"
                      :class="{ active: identityRequest.targetRole === role.id }"
                      @click="identityRequest.targetRole = role.id"
                    >
                      <b>{{ role.icon }}</b
                      ><strong>{{ role.label }}</strong
                      ><small>{{ role.description }}</small>
                    </button>
                  </fieldset>
                  <label v-if="identityRequest.targetRole === 'expert'" class="material-uploader">
                    <span>文化专家证明材料</span>
                    <input type="file" accept="image/*" @change="handleIdentityMaterial" />
                    <small>{{
                      identityRequest.materialName || '请上传图片材料，提交后进入审核'
                    }}</small>
                  </label>
                  <label
                    >申请原因<textarea
                      v-model="identityRequest.reason"
                      rows="3"
                      maxlength="160"
                      placeholder="请说明变更身份的原因或专业背景"
                    ></textarea>
                  </label>
                  <footer><button type="submit">提交审核</button></footer>
                </form>
              </Transition>
            </section>

            <section class="settings-card security-settings">
              <header>
                <div>
                  <span>SECURITY</span>
                  <h3>账号安全</h3>
                </div>
              </header>
              <div>
                <button type="button" @click="ElMessage.info('密码修改接口待后端接入')">
                  <b>▣</b><span>修改密码<small>定期修改密码，保护账号安全</small></span
                  ><i>›</i>
                </button>
                <button type="button" @click="ElMessage.info('邮箱绑定接口待后端接入')">
                  <b>✉</b
                  ><span
                    >绑定邮箱<small>已绑定：{{ profile.email }}</small></span
                  ><i>›</i>
                </button>
                <button
                  type="button"
                  class="danger"
                  @click="ElMessage.info('退出登录流程待后端接入')"
                >
                  <b>↪</b><span>退出登录<small>退出当前账号登录</small></span
                  ><i>›</i>
                </button>
              </div>
            </section>
          </section>
        </template>

        <section v-else class="reserved-page">
          <div class="reserved-icon">{{ currentSection.icon }}</div>
          <span>RESERVED MODULE</span>
          <h2>{{ currentSection.label }}</h2>
          <p>{{ currentSection.description }}</p>
          <div class="reserved-canvas">
            <i></i><i></i><i></i><strong>页面内容已预留</strong
            ><small>后续可直接根据界面示例接入，不影响当前个人主页。</small>
          </div>
          <button type="button" @click="activateSection('home')">返回个人概览</button>
        </section>
      </section>
    </div>

    <Transition name="editor-fade">
      <div v-if="showProfileEditor" class="editor-backdrop" @click.self="showProfileEditor = false">
        <form ref="profileEditorRoot" class="profile-editor" role="dialog" aria-modal="true" aria-labelledby="profile-editor-title" tabindex="-1" @submit.prevent="saveProfile">
          <header>
            <h2 id="profile-editor-title">编辑个人资料</h2>
            <button type="button" aria-label="关闭" @click="showProfileEditor = false">×</button>
          </header>
          <label>昵称<input v-model="profileDraft.name" maxlength="16" /></label
          ><label class="locked-role"
            >注册身份（不可更改）<input :value="profile.role" disabled /><small
              >身份由注册时的选择确定，如需其他身份请注册新账户。</small
            ></label
          ><label
            >个人简介<textarea v-model="profileDraft.bio" rows="4" maxlength="100"></textarea>
          </label>
          <footer>
            <button type="button" @click="showProfileEditor = false">取消</button
            ><button type="submit">保存资料</button>
          </footer>
        </form>
      </div>
    </Transition>
    <Transition name="editor-fade">
      <div v-if="showWorkEditor" class="editor-backdrop" @click.self="showWorkEditor = false">
        <form ref="workEditorRoot" class="profile-editor" role="dialog" aria-modal="true" aria-labelledby="work-editor-title" tabindex="-1" @submit.prevent="saveWork">
          <header>
            <h2 id="work-editor-title">编辑作品</h2>
            <button type="button" aria-label="关闭" @click="showWorkEditor = false">×</button>
          </header>
          <label>作品标题<input v-model="workDraft.title" maxlength="36" /></label
          ><label
            >作品分类<select v-model="workDraft.category">
              <option value="porcelain">瓷器</option>
              <option value="embroidery">刺绣</option>
              <option value="mask">脸谱</option>
            </select></label
          ><label
            >作品说明<textarea v-model="workDraft.description" rows="4" maxlength="240"></textarea>
          </label>
          <footer>
            <button type="button" @click="showWorkEditor = false">取消</button
            ><button type="submit">保存作品</button>
          </footer>
        </form>
      </div>
    </Transition>
  </main>
</template>

<style scoped>
.profile-page {
  position: relative;
  min-height: calc(100vh - 1px);
  margin-top: -78px;
  overflow: hidden;
  color: #ded5c8;
  background:
    radial-gradient(circle at 31% 18%, rgba(113, 80, 42, 0.08), transparent 30%),
    linear-gradient(110deg, #080909, #070808 70%, #0c0b09);
}
.profile-ornament {
  position: absolute;
  opacity: 0.13;
  filter: grayscale(0.2) sepia(0.15) brightness(0.5);
  background-repeat: no-repeat;
  background-size: cover;
  pointer-events: none;
}
.profile-ornament--left {
  left: -220px;
  top: 80px;
  width: 570px;
  height: 850px;
  background-position: 91% center;
  mask-image: linear-gradient(90deg, #000, rgba(0, 0, 0, 0.7) 55%, transparent);
}
.profile-ornament--right {
  right: -170px;
  top: 78px;
  width: 480px;
  height: 480px;
  background-position: 72% 45%;
  mask-image: linear-gradient(270deg, #000, rgba(0, 0, 0, 0.55) 45%, transparent);
}
.profile-layout {
  position: relative;
  z-index: 1;
  width: calc(100% - 96px);
  max-width: 1900px;
  margin: auto;
  padding: 112px 0 42px;
  display: grid;
  grid-template-columns: 310px minmax(0, 1fr);
  gap: 34px;
}
button,
input,
textarea,
select {
  font: inherit;
}
.profile-sidebar {
  height: 796px;
  overflow: hidden;
  background: linear-gradient(145deg, rgba(24, 24, 22, 0.95), rgba(11, 12, 12, 0.97));
  border: 1px solid rgba(204, 163, 103, 0.43);
  border-radius: 11px;
  box-shadow: 0 22px 60px rgba(0, 0, 0, 0.34);
}
.identity-panel {
  height: 360px;
  padding: 34px 28px 22px;
  display: flex;
  align-items: center;
  flex-direction: column;
  text-align: center;
  border-bottom: 1px solid rgba(255, 255, 255, 0.065);
}
.profile-avatar {
  width: 104px;
  height: 104px;
  object-fit: cover;
  border: 2px solid rgba(220, 198, 163, 0.72);
  border-radius: 50%;
  box-shadow:
    0 0 0 6px rgba(255, 255, 255, 0.018),
    0 11px 28px rgba(0, 0, 0, 0.32);
}
.identity-panel h1 {
  margin: 18px 0 8px;
  color: #e1b97c;
  font-family: 'STSong', 'SimSun', serif;
  font-size: 27px;
  font-weight: 500;
  letter-spacing: 0.08em;
}
.profile-role {
  padding: 6px 16px;
  color: #abc5bd;
  background: rgba(42, 91, 77, 0.25);
  border: 1px solid rgba(69, 127, 109, 0.21);
  border-radius: 5px;
  font-size: 13px;
}
.identity-panel p {
  margin: 18px 0;
  color: rgba(224, 219, 211, 0.53);
  font-size: 13px;
  line-height: 1.8;
  white-space: pre-line;
}
.edit-profile {
  width: 142px;
  height: 39px;
  color: #d9b476;
  background: transparent;
  border: 1px solid rgba(207, 161, 94, 0.58);
  border-radius: 7px;
  cursor: pointer;
  transition: 0.25s;
}
.edit-profile:hover {
  color: #17120c;
  background: #d7b47b;
  transform: translateY(-2px);
}
.profile-menu {
  padding: 0 24px;
}
.profile-menu button {
  position: relative;
  width: 100%;
  height: 65px;
  display: flex;
  align-items: center;
  gap: 17px;
  padding: 0 10px;
  color: rgba(231, 226, 219, 0.7);
  background: transparent;
  border: 0;
  border-bottom: 1px solid rgba(255, 255, 255, 0.055);
  font-size: 15px;
  cursor: pointer;
  transition: 0.24s;
}
.profile-menu button:last-child {
  border-bottom: 0;
}
.menu-icon {
  width: 27px;
  color: #d6d2ca;
  font-size: 24px;
}
.profile-menu strong {
  font-weight: 400;
}
.profile-menu button i {
  position: absolute;
  right: 0;
  width: 8px;
  height: 8px;
  background: #d5b176;
  border-radius: 50%;
  box-shadow: 0 0 10px rgba(213, 177, 118, 0.4);
}
.profile-menu button:hover {
  color: #dfb979;
  background: linear-gradient(90deg, rgba(205, 158, 92, 0.08), transparent);
  transform: translateX(4px);
}
.profile-menu button.active,
.profile-menu button.active .menu-icon {
  color: #e3bd80;
}
.profile-menu button.is-clicking {
  animation: menu-click 0.4s ease;
}
@keyframes menu-click {
  45% {
    color: #17120c;
    background: #d7b47c;
    transform: translateX(4px) scale(0.97);
  }
}
.profile-content {
  min-width: 0;
}
.publish-row {
  height: 54px;
  display: flex;
  justify-content: flex-end;
}
.publish-row button,
.primary-action {
  height: 42px;
  padding: 0 24px;
  color: #17120c;
  background: linear-gradient(110deg, #cfad76, #ead3ad);
  border: 1px solid #dec08f;
  border-radius: 7px;
  font-weight: 600;
  cursor: pointer;
  transition: 0.25s;
}
.publish-row button span,
.primary-action span {
  margin-left: 12px;
  font-size: 20px;
}
.publish-row button:hover,
.primary-action:hover {
  transform: translateY(-2px);
  box-shadow: 0 9px 24px rgba(0, 0, 0, 0.3);
}
.stat-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 17px;
}
.stat-cards button {
  height: 112px;
  padding: 0 20px;
  display: grid;
  grid-template-columns: 58px 1fr auto;
  align-items: center;
  text-align: left;
  color: #d7bd92;
  background: linear-gradient(135deg, rgba(24, 24, 22, 0.93), rgba(12, 13, 13, 0.91));
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 9px;
  cursor: pointer;
  transition: 0.28s;
}
.stat-symbol {
  font-size: 42px;
}
.stat-cards small {
  display: block;
  color: #d5b47e;
  font-size: 13px;
}
.stat-cards strong {
  display: block;
  margin-top: 5px;
  color: #dfbb82;
  font-family: Georgia, serif;
  font-size: 34px;
  font-weight: 400;
}
.stat-cards i {
  color: rgba(222, 195, 153, 0.58);
  font-style: normal;
  font-size: 19px;
}
.stat-cards button:hover {
  border-color: rgba(211, 168, 103, 0.52);
  box-shadow: 0 13px 30px rgba(0, 0, 0, 0.26);
  transform: translateY(-5px);
}
.expert-entry {
  min-height: 92px;
  margin-top: 18px;
  padding: 16px 22px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: linear-gradient(100deg, rgba(70, 46, 25, 0.36), rgba(17, 19, 18, 0.92));
  border: 1px solid rgba(212, 170, 103, 0.35);
  border-radius: 9px;
}
.expert-entry span {
  color: #b99561;
  font-size: 9px;
  letter-spacing: 2px;
}
.expert-entry h2 {
  margin: 4px 0;
  color: #dfc08f;
  font-size: 17px;
  font-weight: 500;
}
.expert-entry p {
  margin: 0;
  color: rgba(225, 218, 208, 0.47);
  font-size: 11px;
}
.expert-entry button {
  height: 40px;
  padding: 0 17px;
  color: #d9b477;
  background: transparent;
  border: 1px solid rgba(210, 167, 101, 0.44);
  border-radius: 6px;
  cursor: pointer;
}
.expert-entry button:hover {
  color: #17120c;
  background: #d8b67f;
}
.locked-role input:disabled {
  color: #b8a98f;
  background: rgba(209, 168, 103, 0.06);
  cursor: not-allowed;
}
.locked-role small {
  color: rgba(224, 217, 207, 0.38);
  font-size: 10px;
  line-height: 1.5;
}
.profile-block {
  margin-top: 30px;
}
.profile-block header {
  height: 42px;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 0 7px;
}
.profile-block h2 {
  margin: 0;
  color: #ddd5ca;
  font-size: 17px;
  font-weight: 500;
}
.profile-block header button {
  color: rgba(225, 216, 203, 0.56);
  background: none;
  border: 0;
  cursor: pointer;
}
.profile-block header button:hover {
  color: #dfb77a;
}
.profile-block header span {
  margin-left: 10px;
  font-size: 20px;
}
.history-preview {
  padding: 0 10px;
  background: rgba(15, 16, 16, 0.86);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 9px;
}
.history-preview article {
  min-height: 88px;
  display: grid;
  grid-template-columns: 98px minmax(230px, 1fr) 120px 160px 92px 94px;
  align-items: center;
  gap: 16px;
  padding: 9px 0;
  border-bottom: 1px solid rgba(255, 255, 255, 0.065);
}
.history-preview article:last-child {
  border: 0;
}
.history-preview img {
  width: 98px;
  height: 70px;
  object-fit: cover;
  border-radius: 6px;
  filter: brightness(0.7) saturate(0.8);
}
.history-preview article > div > strong {
  display: block;
  margin-top: 7px;
  overflow: hidden;
  color: #ded8cf;
  font-size: 13px;
  font-weight: 400;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.tag {
  display: inline-block;
  padding: 4px 8px;
  color: #8cb7ac;
  background: rgba(49, 105, 90, 0.19);
  border-radius: 4px;
  font-size: 10px;
}
.confidence {
  display: flex;
  align-items: center;
  gap: 8px;
  color: rgba(223, 216, 206, 0.55);
  font-size: 12px;
}
.confidence b {
  color: #ddd5c9;
  font-size: 14px;
  font-weight: 400;
}
.history-preview time {
  color: rgba(223, 216, 206, 0.55);
  font-size: 12px;
}
.feedback-status {
  color: #6ea991;
  font-size: 12px;
}
.feedback-status i {
  width: 6px;
  height: 6px;
  margin-left: 7px;
  display: inline-block;
  background: currentColor;
  border-radius: 50%;
}
.history-preview article > button {
  height: 38px;
  color: #d3b57f;
  background: transparent;
  border: 1px solid rgba(199, 158, 95, 0.35);
  border-radius: 6px;
  font-size: 12px;
  cursor: pointer;
}
.history-preview article > button:hover {
  color: #17120c;
  background: #d6b57f;
}
.favorite-grid {
  position: relative;
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 16px;
}
.favorite-grid article {
  min-width: 0;
  height: 220px;
  overflow: hidden;
  background: #101111;
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 8px;
  cursor: pointer;
  transition: 0.28s;
}
.favorite-image {
  height: 143px;
  background-repeat: no-repeat;
  background-size: cover;
  filter: brightness(0.67) saturate(0.8);
  transition: 0.4s;
}
.favorite-copy {
  padding: 8px 10px;
}
.favorite-copy .tag {
  float: left;
  margin-right: 7px;
  padding: 3px 6px;
}
.favorite-copy h3 {
  margin: 1px 0 7px;
  overflow: hidden;
  color: #ded8ce;
  font-size: 12px;
  font-weight: 500;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.favorite-copy small {
  color: rgba(226, 218, 207, 0.48);
  font-size: 10px;
}
.favorite-grid article:hover {
  border-color: rgba(211, 168, 103, 0.48);
  box-shadow: 0 14px 28px rgba(0, 0, 0, 0.35);
  transform: translateY(-5px);
}
.favorite-grid article:hover .favorite-image {
  filter: brightness(0.82) saturate(0.95);
  transform: scale(1.04);
}
.carousel-next {
  position: absolute;
  right: -49px;
  top: 83px;
  width: 40px;
  height: 40px;
  color: #dbc08f;
  background: #171716;
  border: 1px solid rgba(214, 175, 111, 0.3);
  border-radius: 50%;
  font-size: 25px;
  cursor: pointer;
}
.section-heading {
  height: 108px;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding-top: 14px;
}
.section-heading h2 {
  margin: 0 0 8px;
  color: #ded2c3;
  font-family: 'STSong', 'SimSun', serif;
  font-size: 38px;
  font-weight: 500;
  letter-spacing: 0.12em;
}
.section-heading p {
  margin: 0;
  color: rgba(226, 218, 207, 0.56);
  font-size: 14px;
}
.primary-action {
  min-width: 174px;
  height: 54px;
  margin-top: 10px;
  font-size: 15px;
}
.filter-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border: 1px solid rgba(255, 255, 255, 0.14);
  border-radius: 9px;
  background: rgba(11, 12, 12, 0.78);
}
.works-filters {
  width: min(100%, 650px);
  height: 52px;
  margin-bottom: 22px;
}
.filter-group {
  height: 100%;
  display: flex;
  align-items: center;
}
.filter-group button {
  position: relative;
  height: 100%;
  min-width: 86px;
  padding: 0 17px;
  color: rgba(229, 222, 211, 0.66);
  background: transparent;
  border: 0;
  cursor: pointer;
  transition: 0.22s;
}
.filter-group button::after {
  position: absolute;
  right: 18px;
  bottom: 0;
  left: 18px;
  height: 2px;
  background: #d2a866;
  content: '';
  opacity: 0;
  transform: scaleX(0.4);
  transition: 0.22s;
}
.filter-group button:hover,
.filter-group button.active {
  color: #e2bb7c;
}
.filter-group button.active::after {
  opacity: 1;
  transform: scaleX(1);
}
.visibility-group {
  border-left: 1px solid rgba(255, 255, 255, 0.09);
}
.works-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}
.work-card {
  min-width: 0;
  overflow: hidden;
  background: linear-gradient(150deg, rgba(18, 19, 19, 0.96), rgba(10, 10, 10, 0.96));
  border: 1px solid rgba(255, 255, 255, 0.15);
  border-radius: 9px;
  transition: 0.28s;
}
.work-card:hover {
  border-color: rgba(207, 164, 101, 0.5);
  box-shadow: 0 16px 35px rgba(0, 0, 0, 0.36);
  transform: translateY(-4px);
}
.work-image-wrap {
  position: relative;
  height: 236px;
  overflow: hidden;
}
.work-image-wrap > img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  filter: brightness(0.68) saturate(0.82);
  transition: 0.4s;
}
.work-card:hover .work-image-wrap > img {
  filter: brightness(0.82) saturate(0.94);
  transform: scale(1.025);
}
.visibility-badge {
  position: absolute;
  top: 12px;
  right: 12px;
  padding: 6px 11px;
  color: #ded8cd;
  background: rgba(8, 9, 9, 0.72);
  border: 1px solid rgba(255, 255, 255, 0.23);
  border-radius: 16px;
  font-size: 11px;
  backdrop-filter: blur(8px);
}
.visibility-badge.private {
  color: #d6c5ab;
}
.work-card-copy {
  position: relative;
  height: 93px;
  padding: 13px 15px;
}
.work-card-copy h3 {
  margin: 0 0 8px;
  overflow: hidden;
  color: #e3ddd3;
  font-size: 15px;
  font-weight: 500;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.work-card-copy .tag {
  padding: 3px 7px;
}
.work-stats {
  position: absolute;
  right: 14px;
  bottom: 14px;
  left: 14px;
  display: flex;
  gap: 16px;
  color: rgba(224, 217, 207, 0.63);
  font-size: 11px;
}
.work-actions {
  position: absolute;
  bottom: 8px;
  left: 8px;
  z-index: 3;
}
.work-menu-trigger {
  width: 38px;
  height: 30px;
  color: #eee7dc;
  background: rgba(7, 8, 8, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 5px;
  font-weight: 700;
  letter-spacing: 2px;
  cursor: pointer;
  backdrop-filter: blur(8px);
}
.work-action-panel {
  position: absolute;
  bottom: 38px;
  left: 0;
  width: 140px;
  padding: 5px;
  background: rgba(18, 18, 17, 0.97);
  border: 1px solid rgba(211, 171, 108, 0.35);
  border-radius: 7px;
  box-shadow: 0 12px 30px rgba(0, 0, 0, 0.45);
  transform-origin: left bottom;
}
.work-action-panel button {
  width: 100%;
  height: 35px;
  padding: 0 10px;
  text-align: left;
  color: #ded5c8;
  background: transparent;
  border: 0;
  border-radius: 4px;
  font-size: 12px;
  cursor: pointer;
}
.work-action-panel button:hover {
  color: #17120c;
  background: #d5b27a;
}
.work-action-panel .danger {
  color: #dc8d82;
}
.action-fold-enter-active,
.action-fold-leave-active {
  transition: 0.18s;
}
.action-fold-enter-from,
.action-fold-leave-to {
  opacity: 0;
  transform: scale(0.75) translateY(8px);
}
.history-heading {
  height: 110px;
}
.history-toolbar {
  display: grid;
  grid-template-columns: minmax(550px, 1fr) auto;
  gap: 24px;
  margin-bottom: 16px;
}
.history-toolbar .filter-bar {
  height: 50px;
}
.history-searches {
  display: flex;
  gap: 12px;
}
.history-searches label {
  height: 50px;
  padding: 0 12px;
  display: flex;
  align-items: center;
  gap: 7px;
  color: #a69479;
  background: rgba(10, 11, 11, 0.78);
  border: 1px solid rgba(255, 255, 255, 0.14);
  border-radius: 8px;
}
.history-searches input {
  width: 118px;
  color: #d9d1c6;
  background: transparent;
  border: 0;
  outline: 0;
  color-scheme: dark;
}
.history-searches label:last-child input {
  width: 180px;
}
.history-searches input::placeholder {
  color: rgba(224, 216, 205, 0.4);
}
.history-list {
  display: grid;
  gap: 7px;
}
.history-list article {
  min-height: 136px;
  padding: 12px;
  display: grid;
  grid-template-columns: 130px minmax(340px, 1fr) 120px 315px;
  align-items: center;
  gap: 20px;
  background: linear-gradient(115deg, rgba(19, 20, 20, 0.94), rgba(10, 11, 11, 0.94));
  border: 1px solid rgba(255, 255, 255, 0.13);
  border-radius: 9px;
  transition: 0.25s;
}
.history-list article:hover {
  border-color: rgba(205, 163, 99, 0.4);
  transform: translateX(3px);
}
.history-list > article > img {
  width: 130px;
  height: 110px;
  object-fit: cover;
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 7px;
  filter: brightness(0.7) saturate(0.8);
}
.history-main > div {
  display: flex;
  align-items: center;
  gap: 12px;
}
.history-main h3 {
  margin: 0;
  color: #e2dcd2;
  font-size: 16px;
  font-weight: 500;
}
.history-main p {
  margin: 12px 0 10px;
  overflow: hidden;
  color: rgba(226, 219, 209, 0.56);
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.history-main time {
  color: rgba(226, 219, 209, 0.54);
  font-size: 12px;
}
.history-score {
  padding-left: 20px;
  border-left: 1px solid rgba(255, 255, 255, 0.07);
}
.history-score small {
  display: block;
  color: rgba(222, 214, 203, 0.5);
  font-size: 12px;
}
.history-score strong {
  display: block;
  margin-top: 8px;
  color: #e1c79c;
  font-family: Georgia, serif;
  font-size: 26px;
  font-weight: 400;
}
.history-result {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-direction: column;
  padding: 10px 0 4px;
  border-left: 1px solid rgba(255, 255, 255, 0.07);
}
.history-result > span {
  align-self: flex-end;
  padding: 7px 10px;
  border-radius: 5px;
  font-size: 12px;
}
.history-result > span i {
  width: 6px;
  height: 6px;
  margin-left: 8px;
  display: inline-block;
  background: currentColor;
  border-radius: 50%;
}
.result-正确 {
  color: #63b192;
  background: rgba(43, 118, 91, 0.18);
}
.result-部分正确 {
  color: #d3a65d;
  background: rgba(135, 91, 32, 0.18);
}
.result-错误 {
  color: #db7368;
  background: rgba(135, 48, 43, 0.18);
}
.result-未反馈 {
  color: #9c9c9a;
  background: rgba(100, 100, 100, 0.12);
}
.history-result > div {
  align-self: flex-end;
  display: flex;
  gap: 8px;
}
.history-result button {
  height: 37px;
  padding: 0 14px;
  color: #d4b275;
  background: transparent;
  border: 1px solid rgba(205, 161, 95, 0.35);
  border-radius: 6px;
  font-size: 12px;
  cursor: pointer;
}
.history-result button:hover {
  color: #16110b;
  background: #d5b27a;
}
.history-result .more {
  border-color: transparent;
  color: #ddd4c8;
  font-weight: 700;
  letter-spacing: 2px;
}
.pagination {
  margin-top: 22px;
  display: flex;
  justify-content: center;
  gap: 10px;
}
.pagination button {
  width: 39px;
  height: 39px;
  color: rgba(228, 221, 211, 0.67);
  background: #0d0e0e;
  border: 1px solid rgba(255, 255, 255, 0.13);
  border-radius: 6px;
  cursor: pointer;
}
.pagination button.active,
.pagination button:hover {
  color: #e2bb7c;
  border-color: rgba(207, 164, 99, 0.45);
}
.pagination span {
  align-self: center;
  color: #8d877e;
}
.empty-state {
  height: 180px;
  display: grid;
  place-items: center;
  color: rgba(224, 216, 205, 0.52);
  border: 1px dashed rgba(211, 170, 106, 0.25);
  border-radius: 9px;
}
.collection-heading,
.feedback-heading {
  height: 112px;
}
.collection-toolbar {
  height: 54px;
  margin-bottom: 22px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}
.collection-toolbar nav {
  height: 100%;
  display: flex;
  gap: 44px;
}
.collection-toolbar nav button {
  position: relative;
  color: rgba(229, 222, 211, 0.64);
  background: transparent;
  border: 0;
  cursor: pointer;
}
.collection-toolbar nav button span {
  margin-left: 5px;
  color: #87745a;
  font-size: 10px;
}
.collection-toolbar nav button::after {
  position: absolute;
  right: 0;
  bottom: -1px;
  left: 0;
  height: 2px;
  background: #d2aa6b;
  content: '';
  opacity: 0;
  transform: scaleX(0.4);
  transition: 0.22s;
}
.collection-toolbar nav button.active {
  color: #dfb978;
}
.collection-toolbar nav button.active::after {
  opacity: 1;
  transform: scaleX(1);
}
.collection-toolbar > label {
  width: 320px;
  height: 40px;
  padding: 0 13px;
  display: flex;
  align-items: center;
  color: #b29a74;
  background: rgba(9, 10, 10, 0.72);
  border: 1px solid rgba(255, 255, 255, 0.14);
  border-radius: 20px;
}
.collection-toolbar input {
  min-width: 0;
  flex: 1;
  color: #ded6ca;
  background: transparent;
  border: 0;
  outline: 0;
}
.collection-toolbar input::placeholder {
  color: rgba(224, 217, 207, 0.38);
}
.collection-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 18px;
}
.collection-card {
  min-width: 0;
  height: 300px;
  overflow: hidden;
  background: linear-gradient(145deg, rgba(20, 21, 20, 0.96), rgba(10, 11, 11, 0.96));
  border: 1px solid rgba(255, 255, 255, 0.14);
  border-radius: 9px;
  cursor: pointer;
  transition: 0.28s;
}
.collection-card:hover {
  border-color: rgba(210, 168, 103, 0.48);
  box-shadow: 0 15px 35px rgba(0, 0, 0, 0.35);
  transform: translateY(-5px);
}
.collection-art {
  height: 190px;
  background-size: cover;
  filter: brightness(0.69) saturate(0.83);
  transition: 0.4s;
}
.collection-card:hover .collection-art {
  filter: brightness(0.83) saturate(0.95);
  transform: scale(1.025);
}
.collection-copy {
  height: 110px;
  padding: 13px 15px;
}
.collection-copy .tag {
  float: left;
  margin-right: 8px;
}
.collection-copy h3 {
  margin: 1px 0 9px;
  overflow: hidden;
  color: #e0d9cf;
  font-size: 15px;
  font-weight: 500;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.collection-copy p {
  margin: 0;
  overflow: hidden;
  color: rgba(224, 217, 207, 0.47);
  font-size: 11px;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.collection-copy > button {
  margin-top: 11px;
  padding: 0;
  color: #e2b36e;
  background: transparent;
  border: 0;
  font-size: 18px;
  cursor: pointer;
}
.collection-copy > button span {
  margin-left: 5px;
  color: rgba(224, 217, 207, 0.43);
  font-size: 10px;
  vertical-align: 2px;
}
.collection-knowledge {
  height: 190px;
  display: grid;
  place-content: center;
  justify-items: center;
  gap: 13px;
  background:
    radial-gradient(circle at 50% 45%, rgba(53, 98, 75, 0.28), transparent 35%),
    linear-gradient(135deg, #111513, #090a0a);
}
.collection-knowledge > span {
  width: 74px;
  height: 74px;
  display: grid;
  place-items: center;
  color: #cdb27e;
  border: 1px solid rgba(119, 158, 128, 0.32);
  border-radius: 50%;
  font-size: 34px;
}
.collection-knowledge small {
  color: #776b59;
  font-size: 9px;
  letter-spacing: 2px;
}
.collection-graph {
  position: relative;
  height: 190px;
  background: radial-gradient(circle at center, rgba(91, 49, 32, 0.4), transparent 25%), #0b0d0c;
}
.collection-graph span {
  position: absolute;
  width: 66px;
  padding: 7px 4px;
  text-align: center;
  color: #c8b38f;
  background: #17201c;
  border: 1px solid rgba(103, 142, 114, 0.3);
  border-radius: 20px;
  font-size: 9px;
}
.collection-graph span:nth-child(1) {
  left: calc(50% - 35px);
  top: 75px;
  color: #e2bd82;
  background: #4b2a20;
  border-color: #a85f43;
}
.collection-graph span:nth-child(2) {
  left: 15px;
  top: 22px;
}
.collection-graph span:nth-child(3) {
  right: 15px;
  top: 22px;
}
.collection-graph span:nth-child(4) {
  left: 20px;
  bottom: 20px;
}
.collection-graph span:nth-child(5) {
  right: 20px;
  bottom: 20px;
}
.collection-graph i {
  position: absolute;
  left: 50%;
  top: 49%;
  width: 42%;
  height: 1px;
  background: rgba(201, 157, 92, 0.35);
  transform-origin: left;
}
.collection-graph i:nth-last-child(4) {
  transform: rotate(-150deg);
}
.collection-graph i:nth-last-child(3) {
  transform: rotate(-30deg);
}
.collection-graph i:nth-last-child(2) {
  transform: rotate(150deg);
}
.collection-graph i:nth-last-child(1) {
  transform: rotate(30deg);
}
.feedback-filters {
  width: 390px;
  height: 46px;
  margin-bottom: 16px;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  border: 1px solid rgba(255, 255, 255, 0.13);
  border-radius: 22px;
}
.feedback-filters button {
  position: relative;
  color: rgba(225, 218, 208, 0.58);
  background: transparent;
  border: 0;
  cursor: pointer;
}
.feedback-filters button + button::before {
  position: absolute;
  left: 0;
  color: #75664f;
  content: '|';
}
.feedback-filters button.active {
  color: #e1b877;
}
.feedback-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 290px;
  gap: 20px;
}
.feedback-list {
  display: grid;
  gap: 7px;
}
.feedback-list > article {
  min-height: 142px;
  padding: 12px;
  display: grid;
  grid-template-columns: 140px minmax(300px, 1fr) 150px 28px;
  align-items: center;
  gap: 20px;
  background: linear-gradient(115deg, rgba(19, 20, 20, 0.95), rgba(10, 11, 11, 0.95));
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 9px;
  transition: 0.25s;
}
.feedback-list > article:hover {
  border-color: rgba(207, 165, 100, 0.42);
  transform: translateX(3px);
}
.feedback-list > article > img {
  width: 140px;
  height: 116px;
  object-fit: cover;
  border-radius: 7px;
  filter: brightness(0.7) saturate(0.8);
}
.feedback-copy > small,
.feedback-time small,
.feedback-copy > div small {
  display: block;
  color: rgba(222, 215, 204, 0.43);
  font-size: 10px;
}
.feedback-copy h3 {
  margin: 7px 0 16px;
  overflow: hidden;
  color: #ddd5ca;
  font-size: 14px;
  font-weight: 500;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.feedback-copy > div {
  display: grid;
  grid-template-columns: 115px 1fr;
  gap: 18px;
}
.feedback-copy > div > span {
  min-width: 0;
}
.feedback-copy b {
  width: max-content;
  margin-top: 6px;
  padding: 5px 9px;
  display: block;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 500;
}
.feedback-type--correct {
  color: #6eb294;
  background: rgba(43, 112, 86, 0.18);
}
.feedback-type--partial {
  color: #daa85d;
  background: rgba(133, 87, 29, 0.19);
}
.feedback-type--wrong {
  color: #dd776d;
  background: rgba(136, 48, 43, 0.2);
}
.feedback-copy p {
  margin: 6px 0 0;
  overflow: hidden;
  color: rgba(226, 219, 209, 0.66);
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.feedback-time {
  display: grid;
  gap: 7px;
}
.feedback-time time {
  color: rgba(225, 218, 208, 0.55);
  font-size: 12px;
}
.feedback-list article > button {
  color: #c6ab7d;
  background: transparent;
  border: 0;
  font-size: 25px;
  cursor: pointer;
}
.load-more {
  height: 38px;
  color: rgba(224, 217, 207, 0.5);
  background: transparent;
  border: 0;
  cursor: pointer;
}
.load-more:hover {
  color: #dbb476;
}
.feedback-aside {
  height: 455px;
  padding: 40px 31px;
  text-align: center;
  background: linear-gradient(150deg, rgba(22, 22, 20, 0.95), rgba(11, 12, 12, 0.96));
  border: 1px solid rgba(255, 255, 255, 0.13);
  border-radius: 9px;
}
.orbit {
  position: relative;
  width: 150px;
  height: 150px;
  margin: auto;
  border: 1px solid rgba(205, 162, 98, 0.12);
  border-radius: 50%;
}
.orbit::before,
.orbit::after {
  position: absolute;
  inset: 23px;
  border: 1px solid rgba(205, 162, 98, 0.16);
  border-radius: 50%;
  content: '';
}
.orbit::after {
  inset: 47px;
}
.orbit span {
  position: absolute;
  top: 54px;
  left: 54px;
  width: 42px;
  height: 42px;
  display: grid;
  place-items: center;
  color: #e0ba7d;
  border: 1px solid rgba(210, 168, 102, 0.65);
  transform: rotate(45deg);
}
.orbit span::first-letter {
  transform: rotate(-45deg);
}
.orbit i {
  position: absolute;
  width: 8px;
  height: 8px;
  background: #d9b378;
  border-radius: 50%;
  box-shadow: 0 0 8px rgba(217, 179, 120, 0.35);
}
.orbit i:nth-child(1) {
  top: 24px;
  right: 28px;
}
.orbit i:nth-child(2) {
  left: 13px;
  bottom: 45px;
  opacity: 0.65;
}
.orbit i:nth-child(3) {
  right: 8px;
  bottom: 56px;
  opacity: 0.8;
}
.feedback-aside h3 {
  margin: 24px 0 10px;
  color: #dfbc83;
  font-size: 20px;
  font-weight: 500;
}
.feedback-aside > b {
  width: 44px;
  height: 1px;
  margin: 0 auto 18px;
  display: block;
  background: #b88c4f;
}
.feedback-aside p {
  margin: 0;
  color: rgba(224, 217, 207, 0.54);
  font-size: 12px;
  line-height: 2;
}
.feedback-aside button {
  margin-top: 24px;
  color: #d5ab6c;
  background: transparent;
  border: 0;
  cursor: pointer;
}
.pagination button:disabled {
  opacity: 0.35;
  cursor: not-allowed;
}
.pagination button:disabled:hover {
  color: rgba(228, 221, 211, 0.67);
  border-color: rgba(255, 255, 255, 0.13);
}
.settings-heading {
  height: 96px;
}
.settings-stack {
  display: grid;
  gap: 16px;
  max-width: 1160px;
}
.settings-card {
  padding: 24px;
  background: linear-gradient(135deg, rgba(22, 23, 22, 0.95), rgba(10, 11, 11, 0.95));
  border: 1px solid rgba(255, 255, 255, 0.13);
  border-radius: 10px;
  box-shadow: 0 22px 55px rgba(0, 0, 0, 0.22);
}
.settings-card > header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}
.settings-card > header span {
  color: #8d7857;
  font-size: 10px;
  letter-spacing: 2px;
}
.settings-card h3 {
  margin: 4px 0 0;
  color: #e0bf88;
  font-size: 20px;
  font-weight: 500;
}
.settings-card > header button,
.settings-card footer button,
.identity-request footer button {
  height: 38px;
  padding: 0 18px;
  color: #d9b476;
  background: transparent;
  border: 1px solid rgba(207, 161, 94, 0.46);
  border-radius: 7px;
  cursor: pointer;
  transition: 0.22s;
}
.settings-card > header button:hover,
.settings-card footer button:hover,
.identity-request footer button:hover {
  color: #17120c;
  background: #d7b47b;
  transform: translateY(-2px);
}
.settings-profile-grid {
  display: grid;
  grid-template-columns: 210px 1fr 1fr;
  gap: 22px 34px;
}
.settings-avatar {
  grid-row: 1/3;
  display: grid;
  justify-items: center;
  align-content: center;
  gap: 12px;
  border-right: 1px solid rgba(255, 255, 255, 0.07);
}
.settings-avatar img {
  width: 104px;
  height: 104px;
  object-fit: cover;
  border: 2px solid rgba(220, 198, 163, 0.72);
  border-radius: 50%;
}
.settings-avatar button {
  color: #d7b476;
  background: transparent;
  border: 0;
  cursor: pointer;
}
.settings-avatar button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
.settings-avatar small,
.identity-current small,
.identity-request small {
  color: rgba(224, 217, 207, 0.43);
  font-size: 11px;
}
.settings-card label {
  position: relative;
  display: grid;
  gap: 8px;
  color: #cfc5b8;
  font-size: 13px;
}
.settings-card input,
.settings-card textarea {
  width: 100%;
  box-sizing: border-box;
  padding: 12px 13px;
  color: #e6ded3;
  background: #090a0a;
  border: 1px solid rgba(255, 255, 255, 0.14);
  border-radius: 7px;
  outline: 0;
}
.settings-card input:read-only,
.settings-card textarea:read-only {
  color: rgba(230, 222, 211, 0.75);
  background: rgba(8, 9, 9, 0.54);
}
.settings-card input:focus,
.settings-card textarea:focus {
  border-color: #caa266;
}
.settings-bio small {
  position: absolute;
  right: 10px;
  bottom: 9px;
  color: rgba(224, 217, 207, 0.38);
}
.personal-settings footer {
  margin-top: 22px;
  display: flex;
  justify-content: center;
  gap: 18px;
}
.personal-settings footer button:last-child {
  min-width: 190px;
  color: #17120c;
  background: linear-gradient(110deg, #cfad76, #ead3ad);
  font-weight: 600;
}
.identity-current {
  display: grid;
  grid-template-columns: 240px 1fr auto;
  align-items: center;
  gap: 22px;
}
.identity-current > div {
  min-height: 82px;
  padding: 16px 20px;
  display: grid;
  grid-template-columns: 42px 1fr;
  align-items: center;
  background: rgba(8, 9, 9, 0.52);
  border: 1px solid rgba(207, 161, 94, 0.25);
  border-radius: 8px;
}
.identity-current b {
  grid-row: 1/3;
  color: #dfba7d;
  font-size: 30px;
  font-weight: 400;
}
.identity-current strong {
  color: #e0d7ca;
  font-weight: 500;
}
.identity-current p {
  margin: 0;
  color: rgba(224, 217, 207, 0.54);
  font-size: 13px;
  line-height: 1.8;
}
.identity-current > span {
  padding: 7px 12px;
  color: #d8ae67;
  background: rgba(141, 91, 36, 0.22);
  border-radius: 5px;
  font-size: 12px;
}
.identity-request {
  margin-top: 20px;
  padding-top: 18px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}
.identity-request fieldset {
  margin: 0 0 16px;
  padding: 0;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  border: 0;
}
.identity-request legend {
  grid-column: 1/-1;
  margin-bottom: 4px;
  color: #cfc4b6;
  font-size: 13px;
}
.identity-request fieldset button {
  height: 82px;
  display: grid;
  place-content: center;
  justify-items: center;
  gap: 5px;
  color: rgba(226, 219, 209, 0.62);
  background: #0a0b0b;
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 8px;
  cursor: pointer;
  transition: 0.22s;
}
.identity-request fieldset button b {
  color: #d4ac70;
  font-size: 24px;
  font-weight: 400;
}
.identity-request fieldset button.active,
.identity-request fieldset button:hover {
  color: #e0bd83;
  border-color: #caa266;
  background: rgba(181, 132, 65, 0.11);
  transform: translateY(-2px);
}
.material-uploader input {
  padding: 10px;
}
.identity-request footer {
  margin-top: 16px;
  text-align: right;
}
.security-settings > div {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}
.security-settings button {
  height: 78px;
  padding: 0 18px;
  display: grid;
  grid-template-columns: 42px 1fr auto;
  align-items: center;
  text-align: left;
  color: #dcd3c7;
  background: rgba(8, 9, 9, 0.54);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 8px;
  cursor: pointer;
}
.security-settings b {
  color: #d1a766;
  font-size: 22px;
  font-weight: 400;
}
.security-settings small {
  display: block;
  margin-top: 4px;
  color: rgba(224, 217, 207, 0.42);
  font-size: 11px;
}
.security-settings i {
  color: #b99b6b;
  font-style: normal;
}
.security-settings .danger b {
  color: #d66e61;
}
.reserved-page {
  min-height: 670px;
  padding: 65px;
  display: flex;
  align-items: center;
  flex-direction: column;
  text-align: center;
  background: rgba(14, 15, 15, 0.88);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 11px;
}
.reserved-icon {
  width: 72px;
  height: 72px;
  display: grid;
  place-items: center;
  color: #ddb777;
  border: 1px solid rgba(213, 170, 104, 0.42);
  border-radius: 50%;
  font-size: 35px;
}
.reserved-page > span {
  margin-top: 22px;
  color: #9c8059;
  font-size: 10px;
  letter-spacing: 2px;
}
.reserved-page h2 {
  margin: 9px 0;
  color: #dfc08f;
  font-size: 27px;
  font-weight: 500;
}
.reserved-page > p {
  margin: 0;
  color: rgba(225, 217, 205, 0.55);
  font-size: 14px;
}
.reserved-canvas {
  width: min(100%, 700px);
  height: 270px;
  margin: 35px 0 25px;
  display: grid;
  place-content: center;
  color: rgba(224, 215, 203, 0.5);
  border: 1px dashed rgba(211, 170, 106, 0.25);
  border-radius: 9px;
}
.reserved-canvas i {
  width: 260px;
  height: 8px;
  margin: 6px auto;
  display: block;
  background: rgba(255, 255, 255, 0.035);
  border-radius: 4px;
}
.reserved-canvas i:nth-child(2) {
  width: 190px;
}
.reserved-canvas i:nth-child(3) {
  width: 225px;
  margin-bottom: 25px;
}
.reserved-canvas small {
  margin-top: 9px;
}
.reserved-page > button {
  height: 40px;
  padding: 0 20px;
  color: #d9b477;
  background: transparent;
  border: 1px solid rgba(210, 167, 101, 0.44);
  border-radius: 7px;
  cursor: pointer;
}
.editor-backdrop {
  position: fixed;
  inset: 0;
  z-index: 12000;
  display: grid;
  place-items: center;
  background: rgba(0, 0, 0, 0.72);
  backdrop-filter: blur(5px);
}
.profile-editor {
  width: min(92vw, 480px);
  padding: 25px;
  color: #ded5c8;
  background: #141413;
  border: 1px solid rgba(211, 170, 105, 0.38);
  border-radius: 11px;
  box-shadow: 0 24px 70px rgba(0, 0, 0, 0.5);
}
.profile-editor header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.profile-editor h2 {
  margin: 0;
  color: #dfbb82;
  font-size: 21px;
}
.profile-editor header button {
  color: #ddd3c5;
  background: none;
  border: 0;
  font-size: 25px;
  cursor: pointer;
}
.profile-editor label {
  margin-top: 18px;
  display: grid;
  gap: 8px;
  color: #c8bdae;
  font-size: 12px;
}
.profile-editor input,
.profile-editor textarea,
.profile-editor select {
  padding: 11px;
  color: #eee6da;
  background: #090909;
  border: 1px solid rgba(255, 255, 255, 0.14);
  border-radius: 6px;
  outline: 0;
}
.profile-editor textarea {
  resize: vertical;
}
.profile-editor input:focus,
.profile-editor textarea:focus,
.profile-editor select:focus {
  border-color: #caa266;
}
.profile-editor footer {
  margin-top: 22px;
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
.profile-editor footer button {
  height: 38px;
  padding: 0 18px;
  color: #ddc49c;
  background: transparent;
  border: 1px solid rgba(207, 167, 104, 0.35);
  border-radius: 6px;
  cursor: pointer;
}
.profile-editor footer button:last-child {
  color: #17120c;
  background: #d7b47b;
}
.editor-fade-enter-active,
.editor-fade-leave-active {
  transition: opacity 0.2s;
}
.editor-fade-enter-from,
.editor-fade-leave-to {
  opacity: 0;
}
@media (min-width: 1800px) {
  .profile-layout {
    grid-template-columns: 330px minmax(0, 1fr);
    gap: 38px;
  }
  .profile-sidebar {
    height: 830px;
  }
  .identity-panel {
    height: 380px;
  }
  .profile-menu button {
    height: 68px;
    font-size: 16px;
  }
  .works-grid {
    gap: 20px;
  }
  .work-image-wrap {
    height: 276px;
  }
  .work-card-copy {
    height: 100px;
  }
  .history-list article {
    grid-template-columns: 145px minmax(380px, 1fr) 135px 340px;
  }
  .history-list > article > img {
    width: 145px;
    height: 116px;
  }
}
@media (max-width: 1450px) {
  .profile-layout {
    width: calc(100% - 48px);
    grid-template-columns: 275px minmax(0, 1fr);
    gap: 24px;
  }
  .profile-sidebar {
    height: 760px;
  }
  .identity-panel {
    height: 335px;
    padding-top: 27px;
  }
  .profile-menu button {
    height: 62px;
  }
  .works-grid {
    grid-template-columns: repeat(3, 1fr);
  }
  .work-image-wrap {
    height: 220px;
  }
  .history-toolbar {
    grid-template-columns: 1fr;
  }
  .history-searches {
    justify-content: flex-end;
  }
  .history-list article {
    grid-template-columns: 105px minmax(260px, 1fr) 95px 280px;
  }
  .history-list > article > img {
    width: 105px;
    height: 95px;
  }
  .history-preview article {
    grid-template-columns: 84px 1fr 90px 120px 78px 82px;
  }
  .history-preview img {
    width: 84px;
  }
  .stat-cards {
    gap: 10px;
  }
  .stat-cards button {
    padding: 0 14px;
    grid-template-columns: 45px 1fr auto;
  }
  .stat-symbol {
    font-size: 34px;
  }
  .favorite-grid {
    gap: 10px;
  }
  .carousel-next {
    right: 8px;
    top: 8px;
  }
}
@media (max-width: 1050px) {
  .profile-page {
    overflow: auto;
  }
  .profile-layout {
    grid-template-columns: 1fr;
    padding-top: 95px;
  }
  .profile-sidebar {
    height: auto;
  }
  .identity-panel {
    height: auto;
  }
  .profile-menu {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    padding-bottom: 18px;
  }
  .profile-menu button {
    border: 0;
  }
  .works-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .history-list article {
    grid-template-columns: 100px minmax(220px, 1fr) 80px;
  }
  .history-list > article > img {
    width: 100px;
  }
  .history-result {
    grid-column: 2/4;
    height: auto;
    align-items: flex-end;
    flex-direction: row;
    border: 0;
  }
  .history-preview article {
    grid-template-columns: 70px 1fr 80px 90px;
  }
  .history-preview img {
    width: 70px;
  }
  .history-preview time,
  .feedback-status {
    display: none;
  }
  .favorite-grid {
    grid-template-columns: repeat(3, 1fr);
  }
  .favorite-grid article:nth-child(n + 4) {
    display: none;
  }
}
@media (max-width: 680px) {
  .profile-page {
    margin-top: -68px;
  }
  .profile-layout {
    width: calc(100% - 24px);
    padding-top: 82px;
  }
  .profile-menu {
    grid-template-columns: repeat(2, 1fr);
  }
  .profile-ornament {
    display: none;
  }
  .publish-row {
    height: 50px;
  }
  .stat-cards {
    grid-template-columns: repeat(2, 1fr);
  }
  .section-heading {
    height: 125px;
  }
  .section-heading h2 {
    font-size: 31px;
  }
  .primary-action {
    min-width: 118px;
    height: 46px;
    padding: 0 13px;
  }
  .works-filters {
    height: auto;
    align-items: stretch;
    flex-direction: column;
  }
  .visibility-group {
    border-top: 1px solid rgba(255, 255, 255, 0.08);
    border-left: 0;
  }
  .filter-group {
    height: 46px;
    overflow: auto;
  }
  .filter-group button {
    min-width: 74px;
    padding: 0 10px;
  }
  .works-grid {
    grid-template-columns: 1fr;
  }
  .work-image-wrap {
    height: 260px;
  }
  .history-searches {
    align-items: stretch;
    flex-direction: column;
  }
  .history-searches label {
    justify-content: space-between;
  }
  .history-searches input {
    width: 38%;
  }
  .history-searches label:last-child input {
    width: 90%;
  }
  .history-toolbar .filter-bar {
    height: auto;
    align-items: stretch;
    flex-direction: column;
  }
  .history-list article {
    grid-template-columns: 82px 1fr;
    gap: 12px;
  }
  .history-list > article > img {
    width: 82px;
    height: 82px;
  }
  .history-main p {
    white-space: normal;
  }
  .history-score {
    grid-column: 1/2;
    padding: 0;
    border: 0;
  }
  .history-result {
    grid-column: 2/3;
    align-items: flex-end;
    flex-direction: column;
    gap: 12px;
  }
  .history-result button {
    padding: 0 9px;
  }
  .history-preview article {
    grid-template-columns: 60px 1fr 72px;
  }
  .history-preview img {
    width: 60px;
    height: 55px;
  }
  .confidence {
    display: none;
  }
  .favorite-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .favorite-grid article:nth-child(3) {
    display: none;
  }
  .reserved-page {
    padding: 35px 18px;
  }
}
@media (max-width: 1450px) {
  .collection-grid {
    grid-template-columns: repeat(3, 1fr);
  }
  .feedback-layout {
    grid-template-columns: minmax(0, 1fr) 250px;
  }
  .feedback-list > article {
    grid-template-columns: 110px minmax(260px, 1fr) 125px 24px;
  }
  .feedback-list > article > img {
    width: 110px;
    height: 96px;
  }
  .feedback-aside {
    padding-inline: 22px;
  }
}
@media (max-width: 1050px) {
  .collection-grid {
    grid-template-columns: repeat(3, 1fr);
  }
  .feedback-layout {
    grid-template-columns: 1fr;
  }
  .feedback-aside {
    height: auto;
    display: grid;
    grid-template-columns: 170px 1fr;
    align-items: center;
    text-align: left;
  }
  .feedback-aside .orbit {
    grid-row: 1/5;
  }
  .feedback-aside > b {
    margin-left: 0;
  }
  .feedback-aside button {
    justify-self: start;
  }
  .feedback-list > article {
    grid-template-columns: 120px minmax(280px, 1fr) 130px 25px;
  }
}
@media (max-width: 680px) {
  .collection-toolbar {
    height: auto;
    align-items: stretch;
    flex-direction: column;
    gap: 12px;
    padding-bottom: 12px;
  }
  .collection-toolbar nav {
    height: 48px;
    gap: 22px;
    overflow: auto;
  }
  .collection-toolbar > label {
    width: 100%;
    box-sizing: border-box;
  }
  .collection-grid {
    grid-template-columns: 1fr;
  }
  .collection-card {
    height: 330px;
  }
  .collection-art,
  .collection-knowledge,
  .collection-graph {
    height: 215px;
  }
  .feedback-filters {
    width: 100%;
  }
  .feedback-list > article {
    grid-template-columns: 86px 1fr;
    gap: 12px;
  }
  .feedback-list > article > img {
    width: 86px;
    height: 86px;
  }
  .feedback-time {
    grid-column: 1/2;
  }
  .feedback-list article > button {
    grid-column: 2/3;
    grid-row: 2;
    justify-self: end;
  }
  .feedback-copy h3 {
    white-space: normal;
  }
  .feedback-copy > div {
    grid-template-columns: 1fr;
  }
  .feedback-aside {
    display: block;
    text-align: center;
  }
  .feedback-aside > b {
    margin-inline: auto;
  }
  .feedback-aside button {
    justify-self: center;
  }
}
@media (prefers-reduced-motion: reduce) {
  .profile-page *,
  .profile-page *::before,
  .profile-page *::after {
    animation: none !important;
    transition: none !important;
  }
}
</style>
