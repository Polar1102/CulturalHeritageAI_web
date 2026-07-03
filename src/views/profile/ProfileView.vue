<script setup>
import { computed, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import avatarUrl from '../../assets/images/default-avatar.svg'
import porcelainVase from '../../assets/images/porcelain-vase.png'
import porcelainBackdrop from '../../assets/images/recognition-porcelain-bg.png'
import maskArtwork from '../../assets/images/home-hero-mask.png'
import tieDyeArtwork from '../../assets/images/tie-dye-demo.png'

const router = useRouter()
const activeSection = ref('home')
const clickingSection = ref('')
const showEditor = ref(false)
const publishInput = ref(null)
const favoriteOffset = ref(0)
let menuTimer

const profile = reactive({
  name: '墨染青花',
  role: '设计师 / 研究者',
  bio: '热爱传统纹样与器物之美，\n探索文化遗产背后的故事与智慧。',
})
const draft = reactive({ name: '', role: '', bio: '' })

const sections = [
  { id: 'home', label: '我的主页', icon: '⌂', description: '个人数据、最近识读与收藏概览' },
  { id: 'history', label: '识读历史', icon: '◷', description: '完整的文物识读任务与反馈记录' },
  { id: 'favorites', label: '我的收藏', icon: '☆', description: '收藏的器物、纹样和知识卡片' },
  { id: 'works', label: '我的作品', icon: '▱', description: '已发布作品与草稿管理空间' },
  { id: 'feedback', label: '反馈记录', icon: '◌', description: '识读纠错、补充资料及处理进度' },
  { id: 'settings', label: '账号设置', icon: '⚙', description: '账户资料、通知与隐私偏好' },
]

const stats = [
  { label: '我的作品', value: 24, icon: '♙', section: 'works' },
  { label: '识读历史', value: 128, icon: '⌗', section: 'history' },
  { label: '我的收藏', value: 56, icon: '☆', section: 'favorites' },
  { label: '反馈记录', value: 18, icon: '▢', section: 'feedback' },
]

const histories = [
  { id: 1, image: porcelainVase, tag: '瓷器', title: '清代 / 景德镇窑 / 青花 / 梅瓶 / 缠枝莲纹', confidence: '86%', date: '2024-05-18 14:32', status: '已反馈' },
  { id: 2, image: tieDyeArtwork, tag: '刺绣', title: '清代 / 苏绣 / 花鸟纹 / 局部', confidence: '82%', date: '2024-05-17 10:11', status: '待反馈' },
  { id: 3, image: maskArtwork, tag: '脸谱', title: '京剧脸谱 / 关羽 / 整脸', confidence: '91%', date: '2024-05-16 16:45', status: '已反馈' },
]

const favorites = [
  { id: 401, image: maskArtwork, tag: '脸谱', title: '京剧脸谱 · 关羽整脸', date: '2024-05-10', position: '20% 50%' },
  { id: 402, image: porcelainVase, tag: '瓷器', title: '清青花缠枝莲纹盘', date: '2024-05-08', position: '50% 72%' },
  { id: 403, image: tieDyeArtwork, tag: '刺绣', title: '苏绣 · 百鸟朝凤（局部）', date: '2024-05-06', position: '77% 40%' },
  { id: 404, image: porcelainBackdrop, tag: '瓷器', title: '清青花云龙纹瓶', date: '2024-05-05', position: '93% 45%' },
  { id: 405, image: tieDyeArtwork, tag: '刺绣', title: '云纹绣片', date: '2024-05-03', position: '25% 70%' },
]

const rotatedFavorites = computed(() => favorites.map((_, index) => favorites[(index + favoriteOffset.value) % favorites.length]))
const currentSection = computed(() => sections.find(section => section.id === activeSection.value) || sections[0])

function activateSection(id) {
  window.clearTimeout(menuTimer)
  activeSection.value = id
  clickingSection.value = id
  menuTimer = window.setTimeout(() => { clickingSection.value = '' }, 420)
}

function openEditor() {
  Object.assign(draft, profile)
  showEditor.value = true
}

function saveProfile() {
  if (!draft.name.trim()) return ElMessage.warning('昵称不能为空')
  Object.assign(profile, { name: draft.name.trim(), role: draft.role.trim(), bio: draft.bio.trim() })
  showEditor.value = false
  ElMessage.success('个人资料已更新')
}

function publishWork(event) {
  const file = event.target.files?.[0]
  if (file) ElMessage.success(`已选择待发布作品：${file.name}`)
  event.target.value = ''
}
</script>

<template>
  <main class="profile-page">
    <div class="profile-ornament profile-ornament--left" :style="{ backgroundImage: `url(${porcelainBackdrop})` }" aria-hidden="true"></div>
    <div class="profile-ornament profile-ornament--right" :style="{ backgroundImage: `url(${tieDyeArtwork})` }" aria-hidden="true"></div>

    <div class="profile-layout">
      <aside class="profile-sidebar">
        <section class="identity-panel">
          <img class="profile-avatar" :src="avatarUrl" alt="用户头像" />
          <h1>{{ profile.name }}</h1>
          <span class="profile-role">{{ profile.role }}</span>
          <p>{{ profile.bio }}</p>
          <button class="edit-profile" type="button" @click="openEditor"><span>♧</span> 编辑资料</button>
        </section>

        <nav class="profile-menu" aria-label="个人中心功能">
          <button
            v-for="section in sections"
            :key="section.id"
            type="button"
            :class="{ active: activeSection === section.id, 'is-clicking': clickingSection === section.id }"
            @click="activateSection(section.id)"
          >
            <span class="menu-icon">{{ section.icon }}</span>
            <strong>{{ section.label }}</strong>
            <i v-if="activeSection === section.id"></i>
          </button>
        </nav>
      </aside>

      <section class="profile-content">
        <div class="publish-row">
          <input ref="publishInput" hidden type="file" accept="image/*" @change="publishWork" />
          <button type="button" @click="publishInput?.click()">发布作品 <span>＋</span></button>
        </div>

        <template v-if="activeSection === 'home'">
          <section class="stat-cards" aria-label="个人数据概览">
            <button v-for="stat in stats" :key="stat.label" type="button" @click="activateSection(stat.section)">
              <span class="stat-symbol">{{ stat.icon }}</span>
              <span><small>{{ stat.label }}</small><strong>{{ stat.value }}</strong></span>
              <i>→</i>
            </button>
          </section>

          <section class="profile-block history-block">
            <header><h2>最近识读</h2><button type="button" @click="activateSection('history')">查看全部 <span>›</span></button></header>
            <div class="history-table">
              <article v-for="item in histories" :key="item.id">
                <img :src="item.image" :alt="item.title" />
                <div class="history-title"><span>{{ item.tag }}</span><strong>{{ item.title }}</strong></div>
                <div class="confidence"><small>置信度</small><b>{{ item.confidence }}</b></div>
                <time>{{ item.date }}</time>
                <span class="feedback-status" :class="{ pending: item.status === '待反馈' }">{{ item.status }} <i></i></span>
                <button type="button" @click="ElMessage.info(`正在打开：${item.title}`)">查看结果</button>
              </article>
            </div>
          </section>

          <section class="profile-block favorites-block">
            <header><h2>我的收藏</h2><button type="button" @click="activateSection('favorites')">查看全部 <span>›</span></button></header>
            <div class="favorite-grid">
              <article v-for="item in rotatedFavorites" :key="item.id" tabindex="0" @click="router.push(`/work/${item.id}`)" @keydown.enter="router.push(`/work/${item.id}`)">
                <div class="favorite-image" :style="{ backgroundImage: `url(${item.image})`, backgroundPosition: item.position }"></div>
                <div class="favorite-copy"><span>{{ item.tag }}</span><h3>{{ item.title }}</h3><small>收藏于 {{ item.date }}</small></div>
              </article>
              <button class="carousel-next" type="button" aria-label="下一组收藏" @click="favoriteOffset = (favoriteOffset + 1) % favorites.length">›</button>
            </div>
          </section>
        </template>

        <section v-else class="reserved-page">
          <div class="reserved-icon">{{ currentSection.icon }}</div>
          <span>RESERVED MODULE</span>
          <h2>{{ currentSection.label }}</h2>
          <p>{{ currentSection.description }}</p>
          <div class="reserved-canvas">
            <i></i><i></i><i></i>
            <strong>页面内容已预留</strong>
            <small>后续可直接根据界面示例接入，不影响当前个人主页。</small>
          </div>
          <button type="button" @click="activateSection('home')">返回我的主页</button>
        </section>
      </section>
    </div>

    <Transition name="editor-fade">
      <div v-if="showEditor" class="editor-backdrop" @click.self="showEditor = false">
        <form class="profile-editor" @submit.prevent="saveProfile">
          <header><h2>编辑个人资料</h2><button type="button" aria-label="关闭" @click="showEditor = false">×</button></header>
          <label>昵称<input v-model="draft.name" maxlength="16" /></label>
          <label>身份标签<input v-model="draft.role" maxlength="24" /></label>
          <label>个人简介<textarea v-model="draft.bio" rows="4" maxlength="100"></textarea></label>
          <footer><button type="button" @click="showEditor = false">取消</button><button type="submit">保存资料</button></footer>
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
  color: #dfd6c9;
  background:
    radial-gradient(circle at 32% 20%, rgba(114,81,42,.055), transparent 28%),
    linear-gradient(110deg,#090909,#080808 68%,#0c0b09);
}
.profile-ornament { position: absolute; opacity: .12; filter: grayscale(.3) sepia(.15) brightness(.52); background-repeat: no-repeat; background-size: cover; pointer-events: none; }
.profile-ornament--left { left: -210px; top: 70px; width: 560px; height: 850px; background-position: 91% center; mask-image: linear-gradient(90deg,#000 0,rgba(0,0,0,.72) 55%,transparent); }
.profile-ornament--right { right: -160px; top: 78px; width: 460px; height: 470px; background-position: 72% 45%; mask-image: linear-gradient(270deg,#000 0,rgba(0,0,0,.58) 44%,transparent); }
.profile-layout { position: relative; z-index: 1; width: calc(100% - 112px); max-width: 1900px; margin: 0 auto; padding: 108px 0 38px; display: grid; grid-template-columns: 330px minmax(0,1fr); gap: 30px; }
button,input,textarea { font: inherit; }

.profile-sidebar { height: 796px; overflow: hidden; background: linear-gradient(145deg,rgba(23,23,21,.94),rgba(12,13,13,.96)); border: 1px solid rgba(204,163,103,.45); border-radius: 12px; box-shadow: 0 22px 60px rgba(0,0,0,.33); }
.identity-panel { height: 395px; padding: 35px 30px 24px; display: flex; align-items: center; flex-direction: column; text-align: center; border-bottom: 1px solid rgba(255,255,255,.065); }
.profile-avatar { width: 106px; height: 106px; object-fit: cover; border: 2px solid rgba(220,198,163,.72); border-radius: 50%; box-shadow: 0 0 0 6px rgba(255,255,255,.018),0 11px 28px rgba(0,0,0,.32); }
.identity-panel h1 { margin: 21px 0 8px; color: #e1b97c; font-family:'STSong','SimSun',serif; font-size: 27px; font-weight: 500; letter-spacing: .08em; }
.profile-role { padding: 6px 17px; color: #abc5bd; background: rgba(42,91,77,.25); border: 1px solid rgba(69,127,109,.21); border-radius: 5px; font-size: 13px; }
.identity-panel p { margin: 20px 0; color: rgba(224,219,211,.53); font-size: 13px; line-height: 1.8; white-space: pre-line; }
.edit-profile { width: 144px; height: 40px; color: #d9b476; background: transparent; border: 1px solid rgba(207,161,94,.58); border-radius: 7px; cursor: pointer; transition: color .25s ease,background .25s ease,transform .25s ease; }
.edit-profile span { margin-right: 8px; }
.edit-profile:hover { color:#17120c;background:#d7b47b;transform:translateY(-2px); }
.profile-menu { padding: 0 28px; }
.profile-menu button { position: relative; width:100%; height:60px; display:flex; align-items:center; gap:18px; padding:0 10px; color:rgba(231,226,219,.7); background:transparent; border:0; border-bottom:1px solid rgba(255,255,255,.055); font-size:15px; cursor:pointer; transition:color .24s ease,background .24s ease,transform .24s ease; }
.profile-menu button:last-child { border-bottom:0; }
.menu-icon { width:26px; color:#d6d2ca; font-size:23px; font-weight:300; }
.profile-menu strong { font-weight:400; }
.profile-menu button i { position:absolute; right:0; width:8px; height:8px; background:#d5b176; border-radius:50%; box-shadow:0 0 10px rgba(213,177,118,.4); }
.profile-menu button:hover { color:#dfb979; background:linear-gradient(90deg,rgba(205,158,92,.08),transparent); transform:translateX(4px); }
.profile-menu button.active { color:#e3bd80; }
.profile-menu button.active .menu-icon { color:#e3bd80; }
.profile-menu button.is-clicking { animation:menu-click .4s ease; }
@keyframes menu-click { 45% { color:#17120c;background:#d7b47c;transform:translateX(4px) scale(.97); } }

.profile-content { min-width:0; }
.publish-row { height:56px; display:flex; justify-content:flex-end; }
.publish-row button { width:132px;height:40px;color:#17120c;background:linear-gradient(110deg,#cfad76,#ead3ad);border:1px solid #dec08f;border-radius:7px;font-weight:600;cursor:pointer;transition:.25s; }
.publish-row button span { margin-left:10px;font-size:20px;font-weight:300; }
.publish-row button:hover { transform:translateY(-2px);box-shadow:0 9px 24px rgba(0,0,0,.3); }
.stat-cards { display:grid;grid-template-columns:repeat(4,1fr);gap:17px; }
.stat-cards button { height:110px;padding:0 20px;display:grid;grid-template-columns:58px 1fr auto;align-items:center;text-align:left;color:#d7bd92;background:linear-gradient(135deg,rgba(24,24,22,.93),rgba(12,13,13,.91));border:1px solid rgba(255,255,255,.12);border-radius:9px;cursor:pointer;transition:border-color .28s ease,transform .28s ease,box-shadow .28s ease; }
.stat-symbol { font-size:42px;font-weight:300; }
.stat-cards small { display:block;color:#d5b47e;font-size:13px; }
.stat-cards strong { display:block;margin-top:5px;color:#dfbb82;font-family:Georgia,serif;font-size:33px;font-weight:400; }
.stat-cards i { color:rgba(222,195,153,.58);font-style:normal;font-size:19px;transition:transform .25s; }
.stat-cards button:hover { border-color:rgba(211,168,103,.52);box-shadow:0 13px 30px rgba(0,0,0,.26);transform:translateY(-5px); }
.stat-cards button:hover i { transform:translateX(4px); }

.profile-block { margin-top:30px; }
.profile-block header { height:42px;display:flex;align-items:flex-start;justify-content:space-between;padding:0 7px; }
.profile-block h2 { margin:0;color:#ddd5ca;font-size:17px;font-weight:500; }
.profile-block header button { padding:0;color:rgba(225,216,203,.56);background:none;border:0;cursor:pointer; }
.profile-block header button:hover { color:#dfb77a; }
.profile-block header span { margin-left:11px;font-size:21px; }
.history-table { padding:0 10px;background:rgba(15,16,16,.86);border:1px solid rgba(255,255,255,.1);border-radius:9px; }
.history-table article { min-height:89px;display:grid;grid-template-columns:98px minmax(260px,1fr) 140px 170px 105px 98px;align-items:center;gap:16px;padding:9px 0;border-bottom:1px solid rgba(255,255,255,.065); }
.history-table article:last-child { border-bottom:0; }
.history-table img { width:98px;height:70px;object-fit:cover;object-position:center;border:1px solid rgba(255,255,255,.15);border-radius:6px;filter:brightness(.7) saturate(.8); }
.history-title { min-width:0; }
.history-title span,.favorite-copy>span { display:inline-block;padding:4px 8px;color:#8cb7ac;background:rgba(49,105,90,.19);border-radius:4px;font-size:10px; }
.history-title strong { display:block;margin-top:8px;overflow:hidden;color:#ded8cf;font-size:13px;font-weight:400;text-overflow:ellipsis;white-space:nowrap; }
.confidence { display:flex;align-items:center;gap:9px;color:rgba(223,216,206,.55);font-size:12px; }.confidence b{color:#ddd5c9;font-size:14px;font-weight:400}.history-table time{color:rgba(223,216,206,.55);font-size:12px}.feedback-status{color:#6ea991;font-size:12px}.feedback-status.pending{color:#d0a45e}.feedback-status i{width:6px;height:6px;margin-left:8px;display:inline-block;background:currentColor;border-radius:50%}.history-table article>button{height:38px;color:#d3b57f;background:transparent;border:1px solid rgba(199,158,95,.35);border-radius:6px;font-size:12px;cursor:pointer;transition:.22s}.history-table article>button:hover{color:#17120c;background:#d6b57f}

.favorite-grid { position:relative;display:grid;grid-template-columns:repeat(5,1fr);gap:17px; }
.favorite-grid article { min-width:0;height:219px;overflow:hidden;background:#101111;border:1px solid rgba(255,255,255,.12);border-radius:8px;cursor:pointer;transition:transform .28s ease,border-color .28s ease,box-shadow .28s ease; }
.favorite-image { height:142px;background-repeat:no-repeat;background-size:cover;filter:brightness(.67) saturate(.8);transition:transform .45s ease,filter .35s ease; }
.favorite-copy { padding:8px 10px; }
.favorite-copy>span { float:left;margin-right:7px;padding:3px 6px;color:#a9c3bc;font-size:9px; }
.favorite-copy h3 { margin:1px 0 7px;overflow:hidden;color:#ded8ce;font-size:12px;font-weight:500;text-overflow:ellipsis;white-space:nowrap; }
.favorite-copy small { color:rgba(226,218,207,.48);font-size:10px; }
.favorite-grid article:hover { border-color:rgba(211,168,103,.48);box-shadow:0 14px 28px rgba(0,0,0,.35);transform:translateY(-5px); }
.favorite-grid article:hover .favorite-image { filter:brightness(.82) saturate(.95);transform:scale(1.04); }
.carousel-next { position:absolute;right:-52px;top:82px;width:40px;height:40px;color:#dbc08f;background:#171716;border:1px solid rgba(214,175,111,.3);border-radius:50%;font-size:25px;cursor:pointer;transition:.25s; }.carousel-next:hover{color:#16110b;background:#d8b67f;transform:translateX(3px)}

.reserved-page { min-height:670px;padding:65px;display:flex;align-items:center;flex-direction:column;text-align:center;background:rgba(14,15,15,.88);border:1px solid rgba(255,255,255,.1);border-radius:11px; }
.reserved-icon { width:72px;height:72px;display:grid;place-items:center;color:#ddb777;border:1px solid rgba(213,170,104,.42);border-radius:50%;font-size:35px; }
.reserved-page>span { margin-top:22px;color:#9c8059;font-size:10px;letter-spacing:2px; }.reserved-page h2{margin:9px 0;color:#dfc08f;font-size:27px;font-weight:500}.reserved-page>p{margin:0;color:rgba(225,217,205,.55);font-size:14px}.reserved-canvas{width:min(100%,700px);height:270px;margin:35px 0 25px;display:grid;place-content:center;color:rgba(224,215,203,.5);border:1px dashed rgba(211,170,106,.25);border-radius:9px;background:rgba(255,255,255,.012)}.reserved-canvas i{width:260px;height:8px;margin:6px auto;display:block;background:rgba(255,255,255,.035);border-radius:4px}.reserved-canvas i:nth-child(2){width:190px}.reserved-canvas i:nth-child(3){width:225px;margin-bottom:25px}.reserved-canvas strong{font-weight:400}.reserved-canvas small{margin-top:9px}.reserved-page>button{height:40px;padding:0 20px;color:#d9b477;background:transparent;border:1px solid rgba(210,167,101,.44);border-radius:7px;cursor:pointer}.reserved-page>button:hover{color:#17120c;background:#d8b67f}

.editor-backdrop { position:fixed;inset:0;z-index:12000;display:grid;place-items:center;background:rgba(0,0,0,.7);backdrop-filter:blur(5px); }
.profile-editor { width:min(92vw,480px);padding:25px;color:#ded5c8;background:#141413;border:1px solid rgba(211,170,105,.38);border-radius:11px;box-shadow:0 24px 70px rgba(0,0,0,.5); }
.profile-editor header { display:flex;align-items:center;justify-content:space-between }.profile-editor h2{margin:0;color:#dfbb82;font-size:21px}.profile-editor header button{color:#ddd3c5;background:none;border:0;font-size:25px;cursor:pointer}.profile-editor label{margin-top:18px;display:grid;gap:8px;color:#c8bdaE;font-size:12px}.profile-editor input,.profile-editor textarea{padding:11px;color:#eee6da;background:#090909;border:1px solid rgba(255,255,255,.14);border-radius:6px;outline:0;resize:vertical}.profile-editor input:focus,.profile-editor textarea:focus{border-color:#caa266}.profile-editor footer{margin-top:22px;display:flex;justify-content:flex-end;gap:10px}.profile-editor footer button{height:38px;padding:0 18px;color:#ddc49c;background:transparent;border:1px solid rgba(207,167,104,.35);border-radius:6px;cursor:pointer}.profile-editor footer button:last-child{color:#17120c;background:#d7b47b}.editor-fade-enter-active,.editor-fade-leave-active{transition:opacity .2s}.editor-fade-enter-from,.editor-fade-leave-to{opacity:0}

@media(min-width:1800px){.profile-layout{grid-template-columns:350px minmax(0,1fr);gap:36px}.profile-sidebar{height:840px}.identity-panel{height:410px;padding-top:40px}.profile-avatar{width:116px;height:116px}.identity-panel h1{font-size:30px}.profile-menu button{height:65px;font-size:17px}.publish-row{height:62px}.publish-row button{width:148px;height:46px;font-size:16px}.stat-cards{gap:20px}.stat-cards button{height:130px;padding:0 25px;grid-template-columns:68px 1fr auto}.stat-symbol{font-size:48px}.stat-cards small{font-size:15px}.stat-cards strong{font-size:39px}.profile-block{margin-top:34px}.profile-block header{height:48px}.profile-block h2{font-size:20px}.history-table article{min-height:100px;grid-template-columns:112px minmax(320px,1fr) 150px 185px 115px 110px}.history-table img{width:112px;height:80px}.history-title strong{font-size:15px}.confidence,.history-table time,.feedback-status{font-size:14px}.favorite-grid{gap:20px}.favorite-grid article{height:250px}.favorite-image{height:165px}.favorite-copy h3{font-size:14px}.favorite-copy small{font-size:12px}}

@media(max-width:1400px){.profile-layout{width:calc(100% - 48px);grid-template-columns:280px minmax(0,1fr)}.history-table article{grid-template-columns:84px minmax(210px,1fr) 90px 125px 85px 82px}.history-table img{width:84px}.stat-cards{gap:10px}.stat-cards button{padding-inline:14px;grid-template-columns:45px 1fr auto}.stat-symbol{font-size:34px}.favorite-grid{gap:10px}.carousel-next{right:8px;top:8px}}
@media(max-width:1050px){.profile-page{overflow:auto}.profile-layout{grid-template-columns:1fr;padding-top:90px}.profile-sidebar{height:auto}.identity-panel{height:auto}.profile-menu{display:grid;grid-template-columns:repeat(3,1fr);padding-bottom:18px}.profile-menu button{border:0}.profile-content{margin-top:0}.history-table article{grid-template-columns:70px 1fr 80px 90px}.history-table img{width:70px}.history-table time,.feedback-status{display:none}.favorite-grid{grid-template-columns:repeat(3,1fr)}.favorite-grid article:nth-child(n+4){display:none}}
@media(max-width:680px){.profile-layout{width:calc(100% - 24px);margin-left:12px}.profile-menu{grid-template-columns:repeat(2,1fr)}.stat-cards{grid-template-columns:repeat(2,1fr)}.history-table article{grid-template-columns:60px 1fr 72px;padding-block:8px}.history-table img{width:60px;height:55px}.confidence{display:none}.favorite-grid{grid-template-columns:repeat(2,1fr)}.favorite-grid article:nth-child(3){display:none}.reserved-page{padding:35px 18px}.profile-ornament{display:none}}
@media(prefers-reduced-motion:reduce){.profile-page *, .profile-page *::before, .profile-page *::after{animation:none!important;transition:none!important}}
</style>
