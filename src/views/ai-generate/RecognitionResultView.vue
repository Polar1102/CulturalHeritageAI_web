<script setup>
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getRecognitionResult, resolveHeritageImage } from '../../data/heritageContent'
import { useUserLibrary } from '../../stores/userLibrary'

const route = useRoute()
const router = useRouter()
const { isFavorite, toggleFavorite, submitFeedback } = useUserLibrary()
const result = computed(() => getRecognitionResult(String(route.query.category || 'porcelain')))
const showFeedback = ref(false)
const feedback = reactive({ type: 'correct', note: '' })
const feedbackOptions = [
  { id: 'correct', label: '正确', hint: '结果与图片相符' },
  { id: 'partial', label: '部分正确', hint: '部分字段需修正' },
  { id: 'wrong', label: '错误', hint: '主要判断有误' },
]

function collect(item, type) {
  const added = toggleFavorite(item, type)
  ElMessage.success(added ? '已加入“我的收藏”' : '已取消收藏')
}

function sendFeedback() {
  if (feedback.type !== 'correct' && !feedback.note.trim()) return ElMessage.warning('请补充需要修正的内容')
  const option = feedbackOptions.find((item) => item.id === feedback.type)
  const { created } = submitFeedback({
    sourceId: result.value.id,
    imageKey: result.value.imageKey,
    position: result.value.position,
    category: result.value.category,
    tag: result.value.tag,
    result: result.value.path.replaceAll('›', '/'),
    type: feedback.type,
    typeLabel: option.label,
    note: feedback.note.trim() || '确认识读结果准确。',
  })
  showFeedback.value = false
  ElMessage.success(created ? '反馈已提交，反馈记录新增 1 条' : '本次识读的反馈已更新')
}
</script>

<template>
  <main class="result-page">
    <div class="result-art" :style="{ backgroundImage: `url(${resolveHeritageImage(result.imageKey)})`, backgroundPosition: result.position }"></div>
    <div class="result-shell">
      <header class="result-heading"><button type="button" @click="router.push('/ai-generate')">‹ 重新识读</button><div><span>AI RECOGNITION RESULT</span><h1>识读结果</h1></div><button type="button" @click="showFeedback = true">反馈结果</button></header>

      <section class="result-overview">
        <img :src="resolveHeritageImage(result.imageKey)" :style="{ objectPosition: result.position }" :alt="result.title" />
        <div class="overview-copy"><span class="tag">{{ result.tag }}</span><h2>{{ result.title }}</h2><p class="path">{{ result.path }}</p><p>{{ result.summary }}</p><div class="confidence"><span>模型置信度</span><strong>{{ result.confidence }}%</strong><i><b :style="{ width: `${result.confidence}%` }"></b></i></div></div>
      </section>

      <div class="result-columns">
        <section class="result-cards">
          <header><span>KNOWLEDGE CARDS</span><h2>知识卡片</h2></header>
          <article v-for="card in result.cards" :key="card.id"><div class="card-icon">{{ card.icon }}</div><div><small>{{ card.tag }}</small><h3>{{ card.title }}</h3><p>{{ card.summary }}</p></div><button :class="{ active: isFavorite('knowledge', card.id) }" type="button" @click="collect(card, 'knowledge')">{{ isFavorite('knowledge', card.id) ? '★' : '☆' }}</button></article>
        </section>

        <section class="result-graph">
          <header><div><span>KNOWLEDGE GRAPH</span><h2>{{ result.graph.title }}</h2></div><button :class="{ active: isFavorite('graph', result.graph.id) }" type="button" @click="collect(result.graph, 'graph')">{{ isFavorite('graph', result.graph.id) ? '★ 已收藏' : '☆ 收藏图谱' }}</button></header>
          <div class="graph-canvas"><svg viewBox="0 0 600 330" aria-hidden="true"><path d="M300 165 115 75M300 165 95 255M300 165 485 75M300 165 505 255" /><circle cx="300" cy="165" r="62" /><circle cx="115" cy="75" r="45" /><circle cx="95" cy="255" r="45" /><circle cx="485" cy="75" r="45" /><circle cx="505" cy="255" r="45" /></svg><span v-for="(node,index) in result.graph.nodes" :key="node" :class="`node node-${index}`">{{ node }}</span></div>
        </section>
      </div>
    </div>

    <Transition name="fade">
      <div v-if="showFeedback" class="feedback-backdrop" @click.self="showFeedback = false">
        <form class="feedback-dialog" @submit.prevent="sendFeedback"><header><div><span>HELP US IMPROVE</span><h2>反馈识读结果</h2></div><button type="button" @click="showFeedback = false">×</button></header><p>请选择本次结果的准确程度。提交后会立即出现在个人中心的“反馈记录”。</p><div class="feedback-options"><label v-for="item in feedbackOptions" :key="item.id" :class="{ active: feedback.type === item.id }"><input v-model="feedback.type" type="radio" :value="item.id" /><span><b>{{ item.label }}</b><small>{{ item.hint }}</small></span></label></div><label class="note-label"><span>补充说明</span><textarea v-model="feedback.note" rows="4" maxlength="160" placeholder="指出需要修正的分类、年代、纹样或人物信息"></textarea></label><footer><button type="button" @click="showFeedback = false">取消</button><button type="submit">提交反馈</button></footer></form>
      </div>
    </Transition>
  </main>
</template>

<style scoped>
.result-page{position:relative;min-height:calc(100vh - 1px);margin-top:-78px;overflow:hidden;color:#dfd7cc;background:#080909}.result-art{position:absolute;top:78px;right:-4%;width:46%;height:520px;opacity:.15;filter:brightness(.5) saturate(.7);background-size:cover;mask-image:linear-gradient(270deg,#000 20%,transparent);pointer-events:none}.result-shell{position:relative;z-index:1;width:min(calc(100% - 96px),1540px);margin:auto;padding:105px 0 55px}.result-heading{height:95px;display:grid;grid-template-columns:1fr auto 1fr;align-items:start}.result-heading>div{text-align:center}.result-heading>div span,.result-cards header span,.result-graph header span,.feedback-dialog header span{color:#977d58;font-size:9px;letter-spacing:2.5px}.result-heading h1{margin:7px 0;color:#e0c38f;font-family:'STSong','SimSun',serif;font-size:34px;font-weight:500;letter-spacing:.12em}.result-heading>button{width:max-content;margin-top:15px;color:#c5a46e;background:transparent;border:0;cursor:pointer}.result-heading>button:last-child{justify-self:end;height:38px;padding:0 18px;border:1px solid rgba(209,166,101,.45);border-radius:6px}.result-heading>button:hover{color:#f0c982}.result-overview{min-height:270px;padding:20px;display:grid;grid-template-columns:300px 1fr;gap:34px;background:linear-gradient(115deg,rgba(22,23,22,.94),rgba(10,11,11,.94));border:1px solid rgba(255,255,255,.11);border-radius:11px}.result-overview>img{width:300px;height:230px;object-fit:cover;border-radius:8px;filter:brightness(.75) saturate(.84)}.overview-copy{padding:8px 15px}.tag{display:inline-block;padding:4px 9px;color:#8db6a9;background:rgba(42,100,84,.2);border-radius:4px;font-size:10px}.overview-copy h2{margin:12px 0 7px;color:#dfc08d;font-size:25px;font-weight:500}.overview-copy>.path{color:#c9aa78;font-size:12px}.overview-copy>p{color:rgba(225,218,208,.57);font-size:13px;line-height:1.8}.confidence{margin-top:20px;display:grid;grid-template-columns:95px 60px 1fr;align-items:center;gap:12px;color:rgba(225,218,207,.5);font-size:11px}.confidence strong{color:#e0c08c;font-family:Georgia,serif;font-size:22px;font-weight:400}.confidence>i{height:4px;overflow:hidden;background:rgba(255,255,255,.08);border-radius:2px}.confidence>i b{height:100%;display:block;background:linear-gradient(90deg,#8a6740,#e0bd83)}.result-columns{margin-top:20px;display:grid;grid-template-columns:.9fr 1.1fr;gap:20px}.result-cards,.result-graph{padding:24px;background:rgba(15,16,16,.9);border:1px solid rgba(255,255,255,.1);border-radius:10px}.result-cards header,.result-graph header{height:58px}.result-cards h2,.result-graph h2{margin:6px 0;color:#dcc296;font-size:21px;font-weight:500}.result-cards article{position:relative;min-height:115px;margin-top:10px;padding:16px;display:grid;grid-template-columns:62px 1fr;gap:15px;align-items:center;background:rgba(255,255,255,.025);border:1px solid rgba(255,255,255,.08);border-radius:7px}.card-icon{width:56px;height:56px;display:grid;place-items:center;color:#cfb57f;background:rgba(47,83,62,.25);border:1px solid rgba(106,148,117,.26);border-radius:50%;font-size:25px}.result-cards small{color:#927a57}.result-cards h3{margin:5px 0;color:#dfc494;font-size:16px;font-weight:500}.result-cards p{margin:0;color:rgba(224,217,207,.5);font-size:11px;line-height:1.6}.result-cards article>button{position:absolute;top:12px;right:12px;color:#cda76b;background:none;border:0;font-size:21px;cursor:pointer}.result-cards article>button.active{color:#f0bd70}.result-graph header{height:58px;display:flex;justify-content:space-between}.result-graph header button{height:34px;color:#caa568;background:transparent;border:1px solid rgba(205,162,97,.35);border-radius:5px;cursor:pointer}.result-graph header button.active{color:#18120c;background:#d5b179}.graph-canvas{position:relative;height:330px}.graph-canvas svg{position:absolute;inset:0;width:100%;height:100%;fill:rgba(42,70,56,.72);stroke:rgba(207,164,98,.52);stroke-width:1.2}.graph-canvas svg circle:first-of-type{fill:rgba(111,52,34,.85);stroke:#bd714e}.node{position:absolute;width:90px;text-align:center;color:#d9c5a3;font-size:12px;transform:translate(-50%,-50%)}.node-0{left:50%;top:50%;color:#efc48a;font-weight:600}.node-1{left:19%;top:23%}.node-2{left:16%;top:77%}.node-3{left:81%;top:23%}.node-4{left:84%;top:77%}.feedback-backdrop{position:fixed;inset:0;z-index:12000;display:grid;place-items:center;background:rgba(0,0,0,.75);backdrop-filter:blur(6px)}.feedback-dialog{width:min(92vw,580px);padding:27px;color:#ddd4c7;background:#141413;border:1px solid rgba(210,168,103,.4);border-radius:11px;box-shadow:0 25px 70px rgba(0,0,0,.55)}.feedback-dialog header{display:flex;justify-content:space-between}.feedback-dialog h2{margin:6px 0 0;color:#dfbd85;font-size:23px}.feedback-dialog header>button{color:#ddd3c5;background:none;border:0;font-size:25px;cursor:pointer}.feedback-dialog>p{color:rgba(225,218,208,.52);font-size:12px;line-height:1.7}.feedback-options{display:grid;grid-template-columns:repeat(3,1fr);gap:9px;margin:20px 0}.feedback-options label{height:70px;padding:0 12px;display:flex;align-items:center;gap:9px;background:#090a0a;border:1px solid rgba(255,255,255,.12);border-radius:7px;cursor:pointer}.feedback-options label.active{border-color:#caa063;background:rgba(184,132,66,.08)}.feedback-options input{accent-color:#caa363}.feedback-options span{display:grid;gap:3px}.feedback-options b{color:#ddcfbb;font-size:13px}.feedback-options small{color:rgba(221,214,203,.42);font-size:9px}.note-label{display:grid;gap:8px;color:#cfc1ac;font-size:12px}.note-label textarea{padding:12px;color:#eee5d8;background:#090a0a;border:1px solid rgba(255,255,255,.14);border-radius:6px;outline:0;resize:vertical}.note-label textarea:focus{border-color:#caa063}.feedback-dialog footer{margin-top:20px;display:flex;justify-content:flex-end;gap:10px}.feedback-dialog footer button{height:39px;padding:0 18px;color:#d5b47d;background:transparent;border:1px solid rgba(205,162,98,.35);border-radius:6px;cursor:pointer}.feedback-dialog footer button:last-child{color:#17120c;background:#d8b57c}.fade-enter-active,.fade-leave-active{transition:opacity .2s}.fade-enter-from,.fade-leave-to{opacity:0}
@media(max-width:900px){.result-shell{width:calc(100% - 36px);padding-top:94px}.result-overview{grid-template-columns:220px 1fr}.result-overview>img{width:220px}.result-columns{grid-template-columns:1fr}}
@media(max-width:620px){.result-page{margin-top:-68px}.result-shell{width:calc(100% - 24px);padding-top:78px}.result-heading{height:130px;grid-template-columns:1fr auto}.result-heading>div{grid-row:2;grid-column:1/3}.result-overview{grid-template-columns:1fr}.result-overview>img{width:100%;height:240px}.overview-copy{padding-inline:0}.confidence{grid-template-columns:82px 50px 1fr}.result-cards,.result-graph{padding:16px}.feedback-options{grid-template-columns:1fr}.feedback-options label{height:55px}}
</style>
