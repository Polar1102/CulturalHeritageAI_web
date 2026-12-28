<script setup>
import { defineAsyncComponent, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { request } from '../../api/request'
import { getWorkImage, mapWork } from '../../api/heritage'
import { useAuthSession } from '../../stores/authSession'
const ForceKnowledgeGraph = defineAsyncComponent(() => import('../../components/knowledge/ForceKnowledgeGraph.vue'))

const route = useRoute()
const router = useRouter()
const { isAuthenticated, isExpert, currentUser } = useAuthSession()
const work = ref(null)
const image = ref('')
const comments = ref([])
const favorited = ref(false)
const status = ref('')
const saving = ref(false)
const comment = ref('')
const proposal = ref('')
const graph = ref(null)
const graphMessage = ref('')
let graphController

watch(() => route.params.id, async (id, _, onCleanup) => {
  const controller = new AbortController()
  const { signal } = controller
  onCleanup(() => {
    controller.abort()
    graphController?.abort()
    if (image.value.startsWith('blob:')) URL.revokeObjectURL(image.value)
  })
  status.value = '正在加载作品…'
  work.value = null
  comments.value = []
  proposal.value = ''
  favorited.value = false
  graph.value = null
  graphMessage.value = ''
  try {
    const item = mapWork(await request.get(`/works/${id}/detail`, { signal }))
    const url = await getWorkImage(item, signal)
    if (signal.aborted) {
      if (url.startsWith('blob:')) URL.revokeObjectURL(url)
      return
    }
    image.value = url
    work.value = item
    comments.value = await request.get(`/works/${id}/comments`, { signal })
    if (isAuthenticated.value)
      favorited.value = (await request.get(`/works/${id}/favorite`, { signal })).favorited
  } catch (error) {
    if (!signal.aborted) status.value = error.message
  }
}, { immediate: true })

async function loadGraph() {
  graphController?.abort()
  graphController = new AbortController()
  const { signal } = graphController
  graphMessage.value = '正在加载图谱…'
  try {
    const [row] = await request.get(`/graph/works/${work.value.id}/subgraph`, { signal })
    const data = row?.graph
    if (!data?.nodes?.length) {
      graphMessage.value = '这件作品暂无图谱数据'
      return
    }
    graph.value = {
      title: work.value.title,
      nodes: data.nodes.map((node) => ({
        id: String(node.graph_id ?? node.id),
        name: node.properties?.title || node.properties?.name || node.labels?.[0] || String(node.id),
        description: node.properties?.description,
      })),
      links: data.relationships.map((edge) => ({
        source: String(edge.graph_source ?? edge.source),
        target: String(edge.graph_target ?? edge.target), name: edge.type,
      })),
    }
    graphMessage.value = ''
  } catch {
    if (!signal.aborted) graphMessage.value = '图谱服务暂不可用'
  }
}

async function act(type) {
  if (!isAuthenticated.value)
    return router.push({ name: 'login', query: { redirect: route.fullPath } })
  if (saving.value || !work.value) return
  const id = work.value.id
  saving.value = true
  try {
    if (type === 'favorite') {
      const { action } = await request.post(`/works/${id}/favorite`)
      if (work.value?.id === id) favorited.value = action === 'favorited'
    } else if (type === 'review') {
      if (!proposal.value.trim()) return
      await request.post('/admin/knowledge-reviews', {
        submitterId: currentUser.value.userId,
        entityType: 'work',
        entityId: id,
        proposedContent: JSON.stringify({ description: proposal.value.trim() }),
      })
      if (work.value?.id === id) proposal.value = ''
      ElMessage.success('作品知识修订已提交审核')
    } else {
      if (!comment.value.trim()) return
      await request.post('/comments', { work_id: id, content: comment.value.trim() })
      const rows = await request.get(`/works/${id}/comments`)
      if (work.value?.id === id) {
        comments.value = rows
        comment.value = ''
      }
    }
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <main class="detail-page">
    <div v-if="work" class="detail-backdrop" :style="{ backgroundImage: `url(${image})`, backgroundPosition: work.position }"></div>
    <div class="detail-shell">
      <button class="back-button" type="button" @click="router.push('/gallery')">‹ 返回作品广场</button>

      <p v-if="!work" role="status">{{ status }}</p>
      <section v-if="work" class="work-hero">
        <div class="hero-image"><img :src="image" :style="{ objectPosition: work.position }" :alt="work.title" /></div>
        <div class="hero-copy">
          <span class="eyebrow">HERITAGE WORK · {{ work.tag }}</span>
          <h1>{{ work.title }}</h1>
          <p class="path">{{ work.path }}</p>
          <p class="description">{{ work.description }}</p>
          <p v-if="work.keywords.length">关键词 {{ work.keywords.join(' · ') }}</p>
          <div class="author"><span>{{ work.author.slice(0, 1) }}</span><div><small>作品发布者</small><strong>{{ work.author }}</strong></div></div>
          <div class="hero-actions">
            <button class="collect-button" :class="{ active: favorited }" type="button" :disabled="saving" @click="act('favorite')">{{ favorited ? '★ 已收藏' : '☆ 收藏作品' }}</button>
          </div>
        </div>
      </section>

      <section v-if="work" class="knowledge-section">
        <h2>作品评论</h2>
        <p v-for="item in comments" :key="item.comment_id">{{ item.content }}</p>
        <form @submit.prevent="act('comment')">
          <label>评论 <textarea v-model="comment" maxlength="500" required /></label>
          <button type="submit" :disabled="saving">发表评论</button>
        </form>
      </section>
      <section v-if="work?.visibility === 'public'" class="knowledge-section">
        <h2>知识关系图谱</h2>
        <button type="button" @click="loadGraph">加载作品图谱</button>
        <p v-if="graphMessage" role="status">{{ graphMessage }}</p>
        <ForceKnowledgeGraph v-if="graph" :graph="graph" />
      </section>
      <section v-if="work && isExpert" class="knowledge-section">
        <h2>作品知识修订</h2>
        <form @submit.prevent="act('review')">
          <label>拟修订内容 <textarea v-model="proposal" maxlength="1000" required /></label>
          <button type="submit" :disabled="saving">提交审核</button>
        </form>
      </section>
    </div>
  </main>
</template>

<style scoped>
.detail-page{position:relative;min-height:calc(100vh - 1px);margin-top:-78px;overflow:hidden;color:#ded7cd;background:#080909}.detail-backdrop{position:absolute;inset:0 0 auto 35%;height:620px;opacity:.16;filter:blur(3px) brightness(.55) saturate(.7);background-size:cover;mask-image:linear-gradient(180deg,#000,transparent 92%);pointer-events:none}.detail-page::before{position:absolute;inset:0;background:radial-gradient(circle at 65% 15%,rgba(141,98,48,.09),transparent 28%),linear-gradient(90deg,#080909 15%,transparent 60%);content:''}.detail-shell{position:relative;z-index:1;width:min(calc(100% - 96px),1540px);margin:auto;padding:106px 0 70px}.back-button{margin-bottom:20px;color:#b99c6e;background:transparent;border:0;cursor:pointer}.back-button:hover{color:#e2bd82}.work-hero{min-height:545px;display:grid;grid-template-columns:minmax(450px,1.05fr) minmax(420px,.95fr);gap:64px;align-items:center}.hero-image{height:500px;overflow:hidden;background:#0d0e0e;border:1px solid rgba(212,170,105,.35);border-radius:12px;box-shadow:0 25px 70px rgba(0,0,0,.38)}.hero-image img{width:100%;height:100%;object-fit:cover;filter:brightness(.78) saturate(.86)}.eyebrow,.knowledge-section header span,.graph-copy>span{color:#a6885d;font-size:10px;letter-spacing:3px}.hero-copy h1{margin:18px 0 15px;color:#e1c99f;font-family:'STSong','SimSun',serif;font-size:47px;font-weight:500;letter-spacing:.07em}.path{color:#c6a873;font-size:13px}.description{max-width:580px;margin:25px 0;color:rgba(228,221,210,.63);font-size:15px;line-height:1.9}.author{display:flex;align-items:center;gap:11px}.author>span{width:42px;height:42px;display:grid;place-items:center;color:#21170d;background:#c5ab82;border-radius:50%}.author div{display:grid;gap:3px}.author small{color:rgba(225,218,207,.43);font-size:10px}.author strong{color:#d9cec0;font-size:13px;font-weight:500}.hero-actions{margin-top:32px;display:flex;gap:13px}.hero-actions button,.graph-copy button{height:46px;padding:0 22px;color:#d7b579;background:transparent;border:1px solid rgba(205,163,99,.45);border-radius:7px;cursor:pointer;transition:.25s}.hero-actions .collect-button,.graph-copy button{min-width:140px}.hero-actions button:hover,.hero-actions button.active,.graph-copy button:hover,.graph-copy button.active{color:#17120c;background:#d8b77f;transform:translateY(-2px)}.knowledge-section{margin-top:48px}.knowledge-section>header{display:flex;align-items:flex-end;justify-content:space-between;margin-bottom:20px}.knowledge-section h2,.graph-copy h2{margin:7px 0 0;color:#dec89f;font-family:'STSong','SimSun',serif;font-size:29px;font-weight:500}.knowledge-section header p{color:rgba(226,219,209,.43);font-size:12px}.knowledge-grid{display:grid;grid-template-columns:repeat(2,1fr);gap:18px}.knowledge-grid article{position:relative;min-height:150px;padding:25px;display:grid;grid-template-columns:76px 1fr;gap:20px;align-items:center;background:linear-gradient(135deg,rgba(22,23,22,.94),rgba(11,12,12,.94));border:1px solid rgba(255,255,255,.11);border-radius:9px;transition:.25s}.knowledge-grid article:hover{border-color:rgba(208,166,102,.42);transform:translateY(-3px)}.knowledge-icon{width:68px;height:68px;display:grid;place-items:center;color:#cfb47f;background:radial-gradient(circle at 40% 35%,rgba(70,105,78,.34),rgba(19,31,25,.8));border:1px solid rgba(104,151,118,.3);border-radius:50%;font-size:30px}.knowledge-grid article span{color:#9b835d;font-size:10px}.knowledge-grid h3{margin:8px 0;color:#dfc393;font-size:18px;font-weight:500}.knowledge-grid p{margin:0;color:rgba(224,217,207,.5);font-size:12px;line-height:1.7}.knowledge-grid article>button{position:absolute;top:16px;right:16px;color:#d5aa68;background:transparent;border:0;font-size:23px;cursor:pointer}.knowledge-grid article>button:hover,.knowledge-grid article>button.active{color:#f1be70;transform:scale(1.12)}.graph-section{margin-top:30px;padding:30px 34px;display:grid;grid-template-columns:360px 1fr;align-items:center;gap:25px;background:linear-gradient(120deg,rgba(21,22,21,.95),rgba(10,11,11,.95));border:1px solid rgba(255,255,255,.11);border-radius:10px}.graph-copy p{margin:17px 0;color:rgba(225,218,208,.52);font-size:13px;line-height:1.8}.graph-canvas{position:relative;height:280px}.graph-canvas svg{position:absolute;inset:0;width:100%;height:100%;fill:rgba(45,68,56,.7);stroke:rgba(205,162,96,.5);stroke-width:1.2}.graph-canvas svg circle:first-of-type{fill:rgba(113,54,35,.82);stroke:#bd714e}.node{position:absolute;width:90px;text-align:center;color:#d8c5a3;font-size:12px;transform:translate(-50%,-50%)}.node-0{left:50%;top:50%;color:#edc58c;font-weight:600}.node-1{left:22%;top:23%}.node-2{left:20%;top:76%}.node-3{left:78%;top:23%}.node-4{left:80%;top:76%}
@media(max-width:1000px){.detail-shell{width:calc(100% - 42px);padding-top:96px}.work-hero{grid-template-columns:1fr;gap:30px}.hero-image{height:460px}.knowledge-grid{grid-template-columns:1fr}.graph-section{grid-template-columns:1fr}.graph-copy{text-align:center}.graph-canvas{height:260px}}
@media(max-width:620px){.detail-page{margin-top:-68px}.detail-shell{width:calc(100% - 24px);padding-top:82px}.hero-image{height:360px}.hero-copy h1{font-size:34px}.knowledge-section>header{align-items:flex-start;flex-direction:column}.knowledge-grid article{grid-template-columns:55px 1fr;padding:18px}.knowledge-icon{width:54px;height:54px}.graph-section{padding:22px 12px}.graph-canvas{height:220px}.hero-actions{flex-direction:column}}
</style>
