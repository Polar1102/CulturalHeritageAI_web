<script setup>
import { computed, onBeforeUnmount, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import maskArtwork from '../../assets/images/home-hero-mask.png'
import porcelainArtwork from '../../assets/images/recognition-porcelain-bg.png'
import embroideryArtwork from '../../assets/images/tie-dye-demo.png'
import { useAuthSession } from '../../stores/authSession'
import { useModalFocus } from '../../composables/useModalFocus'
import { request } from '../../api/request'

const route = useRoute()
const { isExpert } = useAuthSession()
const query = ref(typeof route.query.q === 'string' ? route.query.q : '')
const activeTopic = ref(inferTopic(query.value))
const isSearching = ref(false)
const searchResults = ref([])
const searchMessage = ref('')
const showEntryEditor = ref(false)
const entryEditor = ref(null)
const editingEntryId = ref('')
const ENTRY_STORAGE_KEY = 'heritage-expert-knowledge-entries-v1'
const expertEntries = ref(loadExpertEntries())
const entryDraft = reactive({ title: '', type: '知识卡片', text: '' })
let searchController

const relatedSearches = [
  { text: '找一件清代景德镇窑的青花龙纹瓷器', topic: 'porcelain' },
  { text: '刺绣中的云纹和瓷器中的云纹寓意一样吗？', topic: 'embroidery' },
  { text: '有哪些红色脸谱代表忠勇人物？', topic: 'mask' },
]

const topicData = reactive({
  mask: {
    image: maskArtwork,
    prompt: '试试：红色脸谱为什么象征忠勇？',
    card: { icon: '▥', title: '红色脸谱的象征意义', type: '知识卡片', score: '98%', text: '红色在传统文化中多象征忠诚、勇武与正义，常用于表现性格刚烈、赤胆忠心的英雄形象。' },
    work: { image: maskArtwork, title: '清代 关羽红色整脸谱', type: '文物作品', score: '95%', text: '清代京剧脸谱，关羽所用，红底黑眉，表现忠勇无畏、义薄云天之神韵。' },
    concept: { icon: '♧', title: '忠勇', type: '文化概念', score: '92%', text: '儒家文化与历史叙事中推崇的品格，强调忠诚与勇敢并重，多见于英雄人物塑造。' },
    summary: '红色脸谱在中国传统戏曲中多象征忠诚与勇武，突出人物的刚烈正直与英雄气概。典型代表如关羽，其脸谱常以红色整脸呈现，体现“忠勇双全”的品格与义薄云天的形象。',
    tags: ['红色', '脸谱', '关羽', '忠勇', '整脸'],
    graph: { center: '红色脸谱', top: '京剧脸谱', left: '关羽', right: '忠勇', bottomLeft: '整脸', bottom: '相关作品', bottomRight: '传统文化', topEdge: '属于', leftEdge: '代表人物', rightEdge: '象征', bottomEdge: '实例' },
  },
  porcelain: {
    image: porcelainArtwork,
    prompt: '试试：青花瓷上的缠枝莲纹有何寓意？',
    card: { icon: '♙', title: '青花瓷的时代特征', type: '知识卡片', score: '97%', text: '青花瓷以钴料绘饰、釉下烧成，元明清时期逐渐形成鲜明的器形、发色与纹样风格。' },
    work: { image: porcelainArtwork, title: '清代 景德镇窑青花梅瓶', type: '文物作品', score: '96%', text: '器形端庄，青花发色沉静，以缠枝花卉纹构成连续装饰，体现清代景德镇制瓷技艺。' },
    concept: { icon: '❋', title: '缠枝莲', type: '文化概念', score: '93%', text: '枝蔓连绵不断、花叶循环相生，寄托生生不息、富贵绵长与吉祥延续的寓意。' },
    summary: '青花瓷以白地蓝花为主要视觉特征。清代景德镇窑在胎釉、器形与纹样组织上日臻成熟，缠枝莲、云龙与花鸟纹既是装饰，也是吉祥观念与礼制文化的载体。',
    tags: ['青花', '瓷器', '景德镇', '缠枝莲', '清代'],
    graph: { center: '青花瓷器', top: '清代瓷器', left: '景德镇', right: '吉祥纹样', bottomLeft: '梅瓶', bottom: '相关作品', bottomRight: '制瓷工艺', topEdge: '属于', leftEdge: '产地', rightEdge: '装饰', bottomEdge: '实例' },
  },
  embroidery: {
    image: embroideryArtwork,
    prompt: '试试：刺绣中的云纹象征什么？',
    card: { icon: '▧', title: '传统刺绣的纹样语言', type: '知识卡片', score: '96%', text: '刺绣以针法、丝线与底料共同塑造纹样，不同地域形成苏绣、粤绣、蜀绣等特色体系。' },
    work: { image: embroideryArtwork, title: '苏绣 云纹花鸟纹局部', type: '文物作品', score: '94%', text: '以细密针脚表现花鸟层次，并以云纹组织背景，形成含蓄典雅、虚实相生的画面。' },
    concept: { icon: '☁', title: '云纹', type: '文化概念', score: '91%', text: '云气流转象征祥瑞、高升与天地相通，在刺绣和瓷器上会因材质与用途呈现不同形态。' },
    summary: '传统刺绣不仅记录针法，也承载纹样寓意。云纹常表达祥瑞与高升，花鸟纹寄托自然和谐与生活祝愿；相同纹样进入瓷器、织物等不同媒介后，会形成各自的构图节奏。',
    tags: ['刺绣', '苏绣', '云纹', '祥瑞', '花鸟'],
    graph: { center: '传统刺绣', top: '苏绣技艺', left: '云纹', right: '祥瑞', bottomLeft: '针法', bottom: '相关作品', bottomRight: '织物文化', topEdge: '技艺', leftEdge: '典型纹样', rightEdge: '寓意', bottomEdge: '实例' },
  },
})

expertEntries.value.filter((entry) => entry.isOverride && topicData[entry.topic]).forEach((entry) => {
  Object.assign(topicData[entry.topic].card, { title: entry.title, type: entry.type, text: entry.text })
})

const current = computed(() => topicData[activeTopic.value])
const currentExpertEntries = computed(() => expertEntries.value.filter((item) => item.topic === activeTopic.value && !item.isOverride))

function loadExpertEntries() {
  try {
    const saved = JSON.parse(window.localStorage.getItem(ENTRY_STORAGE_KEY))
    return Array.isArray(saved) ? saved : []
  } catch {
    return []
  }
}

function persistExpertEntries() {
  window.localStorage.setItem(ENTRY_STORAGE_KEY, JSON.stringify(expertEntries.value))
}

function inferTopic(text) {
  if (/瓷|青花|景德镇|梅瓶|龙纹/.test(text)) return 'porcelain'
  if (/绣|苏绣|粤绣|云纹|织物/.test(text)) return 'embroidery'
  return 'mask'
}

async function search(text = query.value, forcedTopic = '') {
  const value = text.trim() || current.value.prompt.replace('试试：', '')
  query.value = value
  isSearching.value = true
  searchController?.abort()
  searchController = new AbortController()
  const { signal } = searchController
  activeTopic.value = forcedTopic || inferTopic(value)
  searchResults.value = []
  searchMessage.value = '正在查询知识库…'
  try {
    searchResults.value = await request.get('/search/knowledge', { params: { q: value }, signal })
    searchMessage.value = searchResults.value.length ? '' : '知识库未找到匹配结果'
  } catch {
    if (!signal.aborted) searchMessage.value = '知识库检索暂不可用，请稍后重试'
  } finally {
    if (!signal.aborted) isSearching.value = false
  }
}

function openResult(title) {
  ElMessage.info(`“${title}”详情将在知识库接口接入后开放`)
}

function openEntryEditor(entry = null) {
  if (!isExpert.value) return ElMessage.warning('仅文化专家可以提交或修改知识条目')
  editingEntryId.value = entry?.id || ''
  Object.assign(entryDraft, entry ? { title: entry.title, type: entry.type, text: entry.text } : { title: '', type: '知识卡片', text: '' })
  showEntryEditor.value = true
}

function closeEntryEditor() {
  showEntryEditor.value = false
}

useModalFocus(showEntryEditor, entryEditor, closeEntryEditor)

function editCurrentCard() {
  openEntryEditor({ id: `builtin-${activeTopic.value}`, title: current.value.card.title, type: current.value.card.type, text: current.value.card.text })
}

function saveEntry() {
  if (!entryDraft.title.trim() || !entryDraft.text.trim()) return ElMessage.warning('请完整填写条目标题与内容')
  if (editingEntryId.value.startsWith('builtin-')) {
    Object.assign(current.value.card, { title: entryDraft.title.trim(), type: entryDraft.type, text: entryDraft.text.trim() })
    const savedOverride = expertEntries.value.find((item) => item.id === editingEntryId.value)
    const override = { id: editingEntryId.value, topic: activeTopic.value, isOverride: true, title: entryDraft.title.trim(), type: entryDraft.type, text: entryDraft.text.trim(), author: '文化专家' }
    if (savedOverride) Object.assign(savedOverride, override)
    else expertEntries.value.push(override)
    persistExpertEntries()
    ElMessage.success('当前知识条目已修改')
  } else if (editingEntryId.value) {
    const entry = expertEntries.value.find((item) => item.id === editingEntryId.value)
    if (entry) Object.assign(entry, { title: entryDraft.title.trim(), type: entryDraft.type, text: entryDraft.text.trim() })
    persistExpertEntries()
    ElMessage.success('知识条目已更新')
  } else {
    expertEntries.value.unshift({ id: `entry-${Date.now()}`, topic: activeTopic.value, title: entryDraft.title.trim(), type: entryDraft.type, text: entryDraft.text.trim(), author: '文化专家' })
    persistExpertEntries()
    ElMessage.success('知识条目已提交')
  }
  closeEntryEditor()
}

onBeforeUnmount(() => searchController?.abort())
</script>

<template>
  <main class="explore-page">
    <div
      class="explore-hero-art"
      :class="`explore-hero-art--${activeTopic}`"
      :style="{ backgroundImage: `url(${current.image})` }"
      aria-hidden="true"
    ></div>

    <section class="explore-shell">
      <header class="explore-hero">
        <h1>探索器物背后的关系</h1>
        <p>用一句话搜索作品、纹样、工艺、人物与文化寓意</p>

        <form class="explore-search" role="search" @submit.prevent="search()">
          <input v-model="query" type="search" :placeholder="current.prompt" aria-label="知识探索搜索" />
          <button type="submit" :disabled="isSearching" aria-label="开始搜索">
            <svg v-if="!isSearching" viewBox="0 0 28 28" aria-hidden="true"><circle cx="12" cy="12" r="8" /><path d="m18 18 7 7" /></svg>
            <span v-else class="search-spinner"></span>
          </button>
        </form>

        <div class="related-searches" aria-label="相关搜索">
          <button v-for="item in relatedSearches" :key="item.text" type="button" @click="search(item.text, item.topic)">
            <span>→</span>{{ item.text }}
          </button>
        </div>
      </header>

      <section v-if="isExpert" class="expert-toolbar">
        <div><span>文化专家工作台</span><p>示例知识条目保存在当前浏览器。知识库检索结果来自后端。</p></div>
        <div><button type="button" @click="editCurrentCard">修改本地示例</button><button type="button" @click="openEntryEditor()">＋ 新建本地条目</button></div>
      </section>

      <section v-if="isExpert && currentExpertEntries.length" class="expert-entry-list">
        <article v-for="entry in currentExpertEntries" :key="entry.id"><span>{{ entry.type }}</span><div><h3>{{ entry.title }}</h3><p>{{ entry.text }}</p></div><button type="button" @click="openEntryEditor(entry)">编辑</button></article>
      </section>

      <section v-if="searchMessage || searchResults.length" class="result-stack" aria-live="polite" style="height: auto">
        <p v-if="searchMessage">{{ searchMessage }}</p>
        <article v-for="item in searchResults" :key="`${item.entityType}:${item.entityId}`">
          <h2 v-if="item.entityType !== 'work'">{{ item.name }}</h2>
          <h2 v-else><RouterLink :to="`/work/${item.entityId}`">{{ item.name }}</RouterLink></h2>
          <p>{{ item.description }}</p>
          <p v-if="item.culturalMeaning">{{ item.culturalMeaning }}</p>
        </article>
      </section>
      <p v-if="!searchMessage && !searchResults.length">本地知识示例</p>
      <section v-if="!searchMessage && !searchResults.length" class="explore-results" aria-label="本地知识示例">
        <div class="result-stack">
          <section class="result-group">
            <h2>— 知识卡片</h2>
            <button class="knowledge-result" type="button" @click="openResult(current.card.title)">
              <span class="result-icon">{{ current.card.icon }}</span>
              <span class="result-copy"><strong>{{ current.card.title }}</strong><i>{{ current.card.type }}</i><small>{{ current.card.text }}</small></span>
              <span class="result-score">相关度 <b>{{ current.card.score }}</b></span>
            </button>
          </section>

          <section class="result-group">
            <h2>— 相关作品</h2>
            <button class="knowledge-result" type="button" @click="openResult(current.work.title)">
              <span class="result-thumb" :style="{ backgroundImage: `url(${current.work.image})` }"></span>
              <span class="result-copy"><strong>{{ current.work.title }}</strong><i>{{ current.work.type }}</i><small>{{ current.work.text }}</small></span>
              <span class="result-score">相关度 <b>{{ current.work.score }}</b></span>
            </button>
          </section>

          <section class="result-group">
            <h2>— 文化概念</h2>
            <button class="knowledge-result" type="button" @click="openResult(current.concept.title)">
              <span class="result-icon concept">{{ current.concept.icon }}</span>
              <span class="result-copy"><strong>{{ current.concept.title }}</strong><i>{{ current.concept.type }}</i><small>{{ current.concept.text }}</small></span>
              <span class="result-score">相关度 <b>{{ current.concept.score }}</b></span>
            </button>
          </section>
        </div>

        <aside class="insight-panel">
          <section class="smart-summary">
            <h2><span>✦</span> 智能摘要</h2>
            <p>{{ current.summary }}</p>
            <div><span v-for="tag in current.tags" :key="tag">{{ tag }}</span></div>
          </section>

          <section class="knowledge-graph">
            <header><h2>— 知识关系图谱</h2><button type="button" @click="ElMessage.info('完整图谱将在数据库接入后开放')">查看完整图谱 ›</button></header>
            <div class="graph-canvas">
              <svg viewBox="0 0 560 270" preserveAspectRatio="none" aria-hidden="true">
                <path d="M280 135 280 42M280 135 105 135M280 135 455 135M280 135 112 232M280 135 280 235M280 135 454 232" />
              </svg>
              <span class="edge-label edge-top">{{ current.graph.topEdge }}</span>
              <span class="edge-label edge-left">{{ current.graph.leftEdge }}</span>
              <span class="edge-label edge-right">{{ current.graph.rightEdge }}</span>
              <span class="edge-label edge-bottom">{{ current.graph.bottomEdge }}</span>
              <button class="graph-node center" type="button"><b>✿</b><span>{{ current.graph.center }}</span></button>
              <button class="graph-node top" type="button"><b>♙</b><span>{{ current.graph.top }}</span></button>
              <button class="graph-node left" type="button"><b>♟</b><span>{{ current.graph.left }}</span></button>
              <button class="graph-node right" type="button"><b>♢</b><span>{{ current.graph.right }}</span></button>
              <button class="graph-node bottom-left" type="button"><b>♧</b><span>{{ current.graph.bottomLeft }}</span></button>
              <button class="graph-node bottom" type="button"><b>♜</b><span>{{ current.graph.bottom }}</span></button>
              <button class="graph-node bottom-right" type="button"><b>▥</b><span>{{ current.graph.bottomRight }}</span></button>
            </div>
          </section>
        </aside>
      </section>
    </section>

    <Transition name="entry-fade">
      <div v-if="showEntryEditor" class="entry-backdrop" @click.self="closeEntryEditor">
        <form ref="entryEditor" class="entry-editor" role="dialog" aria-modal="true" aria-labelledby="entry-editor-title" tabindex="-1" @submit.prevent="saveEntry"><header><div><span>EXPERT EDITOR</span><h2 id="entry-editor-title">{{ editingEntryId ? '修改知识条目' : '提交知识条目' }}</h2></div><button type="button" aria-label="关闭知识条目编辑器" @click="closeEntryEditor">×</button></header><label>条目标题<input v-model="entryDraft.title" maxlength="40" placeholder="请输入准确、清晰的知识条目名称" /></label><label>条目类型<select v-model="entryDraft.type"><option>知识卡片</option><option>文化概念</option><option>工艺条目</option><option>人物条目</option></select></label><label>专业解读<textarea v-model="entryDraft.text" rows="6" maxlength="300" placeholder="请填写可核验的专业知识内容"></textarea></label><p>提交人身份：文化专家 · 身份由注册账户确定</p><footer><button type="button" @click="closeEntryEditor">取消</button><button type="submit">{{ editingEntryId ? '保存修改' : '提交条目' }}</button></footer></form>
      </div>
    </Transition>
  </main>
</template>

<style scoped>
.explore-page {
  position: relative;
  min-height: 100vh;
  margin-top: -78px;
  overflow: hidden;
  color: #ded3c4;
  background:
    radial-gradient(circle at 37% 17%, rgba(111,79,40,.06), transparent 27%),
    #080808;
}
.explore-hero-art { position:absolute;z-index:0;right:0;top:78px;width:850px;height:410px;background-repeat:no-repeat;background-size:cover;background-position:center;filter:brightness(.65) saturate(.72);mask-image:linear-gradient(90deg,transparent 0,rgba(0,0,0,.66) 27%,#000 58%),linear-gradient(180deg,#000 0,#000 74%,transparent 100%);mask-composite:intersect;opacity:.9;transition:background-image .45s ease,filter .45s ease; }
.explore-hero-art--mask { background-position:19% 52%;transform:scaleX(-1); }
.explore-hero-art--porcelain { background-position:91% 44%;filter:brightness(.56) saturate(.62); }
.explore-hero-art--embroidery { background-position:48% 53%;filter:brightness(.42) saturate(.58) sepia(.12); }
.explore-shell { position:relative;z-index:1;width:calc(100% - 112px);max-width:1900px;margin:0 auto;padding-top:78px; }
.explore-hero { height:400px;padding:61px 0 0 32px; }
.explore-hero h1 { margin:0;color:#ddc8aa;font-family:'STSong','SimSun',serif;font-size:49px;font-weight:400;letter-spacing:.04em;text-shadow:0 3px 20px rgba(0,0,0,.5); }
.explore-hero>p { margin:10px 0 25px;color:rgba(225,218,207,.63);font-size:17px;letter-spacing:.03em; }
.explore-search { width:760px;height:78px;display:flex;align-items:center;overflow:hidden;background:linear-gradient(90deg,rgba(22,22,21,.92),rgba(11,12,12,.88));border:1px solid #d4ab6d;border-radius:13px;box-shadow:0 13px 34px rgba(0,0,0,.28),inset 0 0 22px rgba(216,171,104,.025);transition:border-color .25s ease,box-shadow .25s ease; }
.explore-search:focus-within { border-color:#edc688;box-shadow:0 0 0 3px rgba(213,171,104,.07),0 15px 36px rgba(0,0,0,.35); }
.explore-search input { min-width:0;height:100%;flex:1;padding:0 29px;color:#e2d9cd;background:transparent;border:0;outline:0;font:inherit;font-size:17px; }
.explore-search input::placeholder { color:rgba(222,216,206,.42); }.explore-search input::-webkit-search-cancel-button{display:none}
.explore-search button { width:58px;height:52px;margin-right:12px;display:grid;place-items:center;color:#17120c;background:linear-gradient(135deg,#ceb07f,#e5cfa8);border:0;border-radius:10px;cursor:pointer;transition:transform .25s ease,background .25s ease,box-shadow .25s ease; }
.explore-search button:hover { background:#efd7ad;box-shadow:0 8px 22px rgba(0,0,0,.27);transform:translateY(-2px); }.explore-search button:active{transform:scale(.95)}.explore-search button:disabled{cursor:wait;opacity:.75}
.explore-search svg{width:28px;fill:none;stroke:currentColor;stroke-linecap:round;stroke-width:2}.search-spinner{width:23px;height:23px;border:2px solid rgba(22,17,11,.28);border-top-color:#17120c;border-radius:50%;animation:spin .7s linear infinite}@keyframes spin{to{transform:rotate(360deg)}}
.related-searches { width:760px;margin-top:12px;display:grid; }
.related-searches button { height:40px;display:flex;align-items:center;gap:16px;text-align:left;color:rgba(226,218,207,.64);background:transparent;border:0;border-bottom:1px solid rgba(255,255,255,.035);font-family:inherit;font-size:14px;cursor:pointer;transition:color .24s ease,transform .24s ease; }
.related-searches button span{color:#d7b071;font-size:18px}.related-searches button:hover{color:#dfb87b;transform:translateX(6px)}

.explore-results { display:grid;grid-template-columns:minmax(0,1.35fr) minmax(560px,1fr);gap:30px;align-items:start;transition:opacity .2s ease,transform .2s ease; }
.explore-results.is-updating{opacity:.45;transform:translateY(5px)}
.result-stack { height:435px;padding:16px 31px 20px;background:rgba(11,12,12,.82);border:1px solid rgba(255,255,255,.075);border-radius:11px;box-shadow:0 18px 50px rgba(0,0,0,.24); }
.result-group h2 { height:29px;margin:0;color:#d7c4a5;font-size:15px;font-weight:400; }
.knowledge-result { width:100%;height:94px;padding:0 20px;display:grid;grid-template-columns:76px minmax(0,1fr) 108px;align-items:center;gap:16px;text-align:left;color:#ded7cc;background:linear-gradient(110deg,rgba(29,30,28,.9),rgba(16,17,17,.88));border:1px solid rgba(255,255,255,.095);border-radius:9px;cursor:pointer;transition:border-color .27s ease,transform .27s ease,box-shadow .27s ease; }
.result-icon,.result-thumb { width:64px;height:64px;display:grid;place-items:center;color:#ccb891;background:radial-gradient(circle at 45% 38%,rgba(92,119,88,.3),rgba(24,35,28,.7));border:1px solid rgba(122,156,119,.28);border-radius:50%;font-size:32px; }
.result-icon.concept{color:#85aaa3;background:radial-gradient(circle at 45% 38%,rgba(50,113,105,.29),rgba(13,35,33,.75));border-color:rgba(68,130,120,.42)}
.result-thumb { background-size:cover;background-position:center;filter:brightness(.68) saturate(.8); }
.result-copy { min-width:0;display:block; }.result-copy strong{display:inline-block;color:#e0c8a2;font-size:17px;font-weight:500}.result-copy i{margin-left:11px;padding:4px 8px;color:#d2bd9e;background:rgba(129,105,72,.18);border-radius:5px;font-size:10px;font-style:normal}.result-copy small{margin-top:7px;display:block;overflow:hidden;color:rgba(223,217,208,.56);font-size:12px;text-overflow:ellipsis;white-space:nowrap}.result-score{justify-self:end;color:#d5bd94;font-size:12px}.result-score b{margin-left:7px;color:#e4bd7b;font-size:15px;font-weight:500}.knowledge-result:hover{border-color:rgba(216,173,105,.48);box-shadow:0 10px 25px rgba(0,0,0,.26);transform:translateY(-3px)}.knowledge-result:active{transform:scale(.99)}

.insight-panel { height:484px;margin-top:-39px;overflow:hidden;background:rgba(16,17,17,.9);border:1px solid rgba(255,255,255,.11);border-radius:13px;box-shadow:0 24px 65px rgba(0,0,0,.38);backdrop-filter:blur(12px); }
.smart-summary { height:185px;padding:20px 25px;border-bottom:1px solid rgba(255,255,255,.06); }
.smart-summary h2,.knowledge-graph h2 { margin:0;color:#dfc6a1;font-size:17px;font-weight:500; }.smart-summary h2 span{margin-right:8px}.smart-summary p{margin:12px 0 10px;color:rgba(225,218,208,.64);font-size:12px;line-height:1.75}.smart-summary>div{display:flex;gap:10px}.smart-summary>div span{min-width:69px;padding:6px 10px;text-align:center;color:#d8c6aa;background:rgba(112,84,47,.14);border:1px solid rgba(199,155,91,.3);border-radius:6px;font-size:11px}.smart-summary>div span:nth-child(3){background:rgba(48,100,83,.19);border-color:rgba(78,132,113,.28)}
.knowledge-graph { padding:17px 21px 0; }.knowledge-graph header{display:flex;align-items:center;justify-content:space-between}.knowledge-graph header button{color:rgba(225,216,204,.55);background:none;border:0;font-size:11px;cursor:pointer}.knowledge-graph header button:hover{color:#dfb779}
.graph-canvas { position:relative;height:250px;margin-top:3px; }.graph-canvas>svg{position:absolute;inset:0;width:100%;height:100%;overflow:visible;fill:none;stroke:rgba(192,147,81,.58);stroke-width:1}.graph-canvas>svg path{vector-effect:non-scaling-stroke}.graph-node{position:absolute;width:70px;height:70px;padding:0;display:flex;align-items:center;flex-direction:column;justify-content:center;gap:2px;color:#dec9a6;background:#171916;border:1px solid rgba(205,160,94,.42);border-radius:50%;font-family:inherit;cursor:pointer;box-shadow:0 7px 18px rgba(0,0,0,.22);transition:transform .24s ease,background .24s ease}.graph-node b{font-size:24px;font-weight:400}.graph-node span{max-width:74px;font-size:10px;white-space:nowrap}.graph-node:hover{background:#2a2117;transform:scale(1.07)}.graph-node.center{left:calc(50% - 39px);top:92px;width:78px;height:78px;color:#efb18d;background:#3a1f19;border-color:#a8573e}.graph-node.top{left:calc(50% - 34px);top:3px;color:#a9c5e6;background:#162537;border-color:#42658a}.graph-node.left{left:22px;top:91px;color:#a9d0c0;background:#142923;border-color:#3e7564}.graph-node.right{right:22px;top:91px}.graph-node.bottom-left{left:33px;bottom:2px;color:#e09c86;background:#351c18;border-color:#93513c}.graph-node.bottom{left:calc(50% - 34px);bottom:0;color:#abd3c6;background:#142a25;border-color:#407566}.graph-node.bottom-right{right:31px;bottom:2px;color:#afc8e6;background:#172439;border-color:#486689}.edge-label{position:absolute;color:#b9a07a;font-size:10px;background:#111;padding:1px 5px}.edge-top{left:51%;top:75px}.edge-left{left:26%;top:116px}.edge-right{right:25%;top:116px}.edge-bottom{left:51%;bottom:73px}
.expert-toolbar{min-height:62px;margin:-26px 0 18px;padding:12px 18px;display:flex;align-items:center;justify-content:space-between;background:linear-gradient(100deg,rgba(83,52,25,.42),rgba(17,18,18,.94));border:1px solid rgba(211,169,103,.35);border-radius:9px}.expert-toolbar span{color:#dfb979;font-size:13px}.expert-toolbar p{margin:4px 0 0;color:rgba(224,217,207,.45);font-size:10px}.expert-toolbar>div:last-child{display:flex;gap:9px}.expert-toolbar button{height:37px;padding:0 14px;color:#d4b176;background:transparent;border:1px solid rgba(207,165,100,.4);border-radius:6px;cursor:pointer}.expert-toolbar button:last-child{color:#17120c;background:#d7b47b}.expert-entry-list{margin-bottom:16px;display:grid;gap:7px}.expert-entry-list article{min-height:74px;padding:12px 16px;display:grid;grid-template-columns:90px 1fr 60px;align-items:center;gap:16px;background:rgba(17,18,18,.9);border:1px solid rgba(255,255,255,.09);border-radius:7px}.expert-entry-list article>span{padding:5px 8px;text-align:center;color:#bca171;background:rgba(146,105,51,.13);border-radius:4px;font-size:10px}.expert-entry-list h3{margin:0;color:#ddc397;font-size:14px;font-weight:500}.expert-entry-list p{margin:4px 0 0;overflow:hidden;color:rgba(224,217,207,.48);font-size:10px;text-overflow:ellipsis;white-space:nowrap}.expert-entry-list button{color:#d3aa6b;background:transparent;border:0;cursor:pointer}.entry-backdrop{position:fixed;inset:0;z-index:12000;display:grid;place-items:center;background:rgba(0,0,0,.76);backdrop-filter:blur(6px)}.entry-editor{width:min(92vw,560px);padding:28px;color:#ddd4c7;background:#151514;border:1px solid rgba(210,168,103,.4);border-radius:11px;box-shadow:0 25px 70px rgba(0,0,0,.55)}.entry-editor header{display:flex;justify-content:space-between}.entry-editor header span{color:#937953;font-size:9px;letter-spacing:2px}.entry-editor h2{margin:6px 0 0;color:#dfbd85;font-size:24px;font-weight:500}.entry-editor header>button{color:#ddd3c5;background:none;border:0;font-size:25px;cursor:pointer}.entry-editor label{margin-top:18px;display:grid;gap:8px;color:#cfc1ad;font-size:12px}.entry-editor input,.entry-editor select,.entry-editor textarea{padding:12px;color:#eee5d8;background:#090a0a;border:1px solid rgba(255,255,255,.14);border-radius:6px;outline:0;resize:vertical}.entry-editor input:focus,.entry-editor select:focus,.entry-editor textarea:focus{border-color:#caa063}.entry-editor>p{color:rgba(224,217,207,.38);font-size:10px}.entry-editor footer{display:flex;justify-content:flex-end;gap:10px}.entry-editor footer button{height:39px;padding:0 18px;color:#d5b47d;background:transparent;border:1px solid rgba(205,162,98,.35);border-radius:6px;cursor:pointer}.entry-editor footer button:last-child{color:#17120c;background:#d8b57c}.entry-fade-enter-active,.entry-fade-leave-active{transition:opacity .2s}.entry-fade-enter-from,.entry-fade-leave-to{opacity:0}

@media(min-width:1800px){.explore-hero-art{width:1040px;height:470px}.explore-hero{height:440px;padding-top:70px}.explore-hero h1{font-size:58px}.explore-hero>p{margin-top:14px;font-size:20px}.explore-search,.related-searches{width:920px}.explore-search{height:86px}.explore-search input{font-size:20px}.related-searches button{min-height:44px;font-size:16px}.result-stack{height:500px;padding:20px 36px 24px}.result-group h2{height:33px;font-size:18px}.knowledge-result{height:112px;grid-template-columns:86px minmax(0,1fr) 120px}.result-icon,.result-thumb{width:72px;height:72px}.result-copy strong{font-size:20px}.result-copy small{font-size:14px}.result-score{font-size:14px}.insight-panel{height:560px;margin-top:-42px}.smart-summary{height:215px;padding:27px 31px}.smart-summary h2,.knowledge-graph h2{font-size:20px}.smart-summary p{font-size:14px;line-height:1.85}.smart-summary>div span{padding:7px 14px;font-size:13px}.knowledge-graph{padding:22px 27px 0}.graph-canvas{height:300px}.graph-node{width:78px;height:78px}.graph-node.center{width:88px;height:88px;left:calc(50% - 44px);top:105px}.graph-node.top{left:calc(50% - 39px)}.graph-node.bottom{left:calc(50% - 39px)}}

@media(max-width:1400px){.explore-shell{width:calc(100% - 48px)}.explore-results{grid-template-columns:1fr}.result-stack{height:auto}.insight-panel{height:484px;margin-top:0}.explore-page{overflow:auto}.explore-hero-art{width:62%}}
@media(max-width:760px){.explore-page{margin-top:-68px}.explore-shell{width:calc(100% - 28px);padding-top:68px}.explore-hero{height:430px;padding:45px 0 0}.explore-hero h1{font-size:38px}.explore-hero>p{font-size:14px}.explore-search,.related-searches{width:100%}.explore-search{height:66px}.related-searches button{height:auto;min-height:44px;font-size:12px}.explore-hero-art{top:68px;width:100%;height:340px;opacity:.38}.knowledge-result{height:auto;min-height:105px;grid-template-columns:58px 1fr}.result-icon,.result-thumb{width:52px;height:52px}.result-score{display:none}.insight-panel{height:auto}.smart-summary{height:auto}.smart-summary>div{flex-wrap:wrap}.graph-canvas{transform:scale(.86);transform-origin:center top}.result-stack{padding-inline:14px}.expert-toolbar{align-items:stretch;flex-direction:column;gap:12px}.expert-toolbar>div:last-child{display:grid;grid-template-columns:1fr 1fr}.expert-entry-list article{grid-template-columns:72px 1fr}.expert-entry-list button{grid-column:2;justify-self:end}}
@media(prefers-reduced-motion:reduce){.explore-page *, .explore-page *::before, .explore-page *::after{animation:none!important;transition:none!important}}
</style>
