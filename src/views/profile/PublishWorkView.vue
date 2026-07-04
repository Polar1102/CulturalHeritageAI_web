<script setup>
import { computed, onBeforeUnmount, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import porcelainBackdrop from '../../assets/images/recognition-porcelain-bg.png'

const router = useRouter()
const fileInput = ref(null)
const previewUrl = ref('')
const selectedFile = ref(null)
const isDragging = ref(false)
const submitting = ref(false)
const form = reactive({ title: '', category: 'porcelain', description: '', visibility: 'public', tags: '' })
const categoryLabel = computed(() => ({ porcelain: '瓷器', embroidery: '刺绣', mask: '脸谱' })[form.category])

function selectFile(file) {
  if (!file) return
  if (!file.type.startsWith('image/')) return ElMessage.warning('请选择图片文件')
  if (file.size > 10 * 1024 * 1024) return ElMessage.warning('图片大小不能超过 10MB')
  if (previewUrl.value) URL.revokeObjectURL(previewUrl.value)
  selectedFile.value = file
  previewUrl.value = URL.createObjectURL(file)
  if (!form.title) form.title = file.name.replace(/\.[^.]+$/, '')
}

function handleDrop(event) {
  isDragging.value = false
  selectFile(event.dataTransfer.files?.[0])
}

function submitWork() {
  if (!selectedFile.value) return ElMessage.warning('请先上传作品图片')
  if (!form.title.trim()) return ElMessage.warning('请填写作品标题')
  submitting.value = true
  window.setTimeout(() => {
    submitting.value = false
    ElMessage.success(`“${form.title.trim()}”已发布`)
    router.push({ name: 'profile', query: { section: 'works' } })
  }, 550)
}

onBeforeUnmount(() => {
  if (previewUrl.value) URL.revokeObjectURL(previewUrl.value)
})
</script>

<template>
  <main class="publish-page">
    <div class="publish-ornament" :style="{ backgroundImage: `url(${porcelainBackdrop})` }" aria-hidden="true"></div>
    <section class="publish-shell">
      <header class="publish-heading">
        <button type="button" @click="router.push({ name: 'profile', query: { section: 'works' } })">‹ 返回我的作品</button>
        <div><span>CREATE A WORK</span><h1>发布作品</h1><p>分享器物、刺绣与脸谱背后的工艺和故事</p></div>
      </header>

      <form class="publish-form" @submit.prevent="submitWork">
        <section class="upload-column">
          <div class="upload-zone" :class="{ dragging: isDragging, filled: previewUrl }" @dragover.prevent="isDragging = true" @dragleave.prevent="isDragging = false" @drop.prevent="handleDrop" @click="fileInput?.click()">
            <input ref="fileInput" hidden type="file" accept="image/*" @change="selectFile($event.target.files?.[0])" />
            <img v-if="previewUrl" :src="previewUrl" alt="作品预览" />
            <div v-else><strong>⇩</strong><h2>拖入一张作品图片</h2><p>支持 JPG、PNG、WebP，文件不超过 10MB</p><button type="button">选择图片</button></div>
            <span v-if="previewUrl" class="replace-tip">点击更换图片</span>
          </div>
          <div class="upload-note"><span>图片建议</span><p>主体清晰完整、光线自然，推荐横向比例 4:3 或 16:9。</p></div>
        </section>

        <section class="form-column">
          <label><span>作品标题 <i>*</i></span><input v-model="form.title" maxlength="36" placeholder="为作品取一个名字" /><small>{{ form.title.length }}/36</small></label>
          <label><span>作品分类 <i>*</i></span><div class="category-options"><button v-for="item in [{id:'porcelain',label:'瓷器',icon:'♙'},{id:'embroidery',label:'刺绣',icon:'✣'},{id:'mask',label:'脸谱',icon:'◉'}]" :key="item.id" :class="{ active: form.category === item.id }" type="button" @click="form.category = item.id"><b>{{ item.icon }}</b>{{ item.label }}</button></div></label>
          <label><span>作品说明</span><textarea v-model="form.description" rows="5" maxlength="240" :placeholder="`介绍这件${categoryLabel}作品的题材、纹样与创作背景`"></textarea><small>{{ form.description.length }}/240</small></label>
          <label><span>关键词</span><input v-model="form.tags" maxlength="40" placeholder="使用空格分隔，如：青花 缠枝莲 清代" /></label>
          <fieldset><legend>公开范围</legend><label><input v-model="form.visibility" type="radio" value="public" /><span><b>公开</b><small>作品会展示在作品广场</small></span></label><label><input v-model="form.visibility" type="radio" value="private" /><span><b>私密</b><small>仅自己可见，可稍后改为公开</small></span></label></fieldset>
          <footer><button type="button" @click="router.push({ name: 'profile', query: { section: 'works' } })">保存并退出</button><button type="submit" :disabled="submitting">{{ submitting ? '发布中…' : '确认发布' }} <span>→</span></button></footer>
        </section>
      </form>
    </section>
  </main>
</template>

<style scoped>
.publish-page{position:relative;min-height:calc(100vh - 1px);margin-top:-78px;overflow:hidden;color:#ded5c8;background:radial-gradient(circle at 65% 18%,rgba(130,92,43,.08),transparent 28%),#080909}.publish-ornament{position:absolute;right:-260px;bottom:-300px;width:760px;height:930px;opacity:.1;filter:brightness(.5) sepia(.1);background-size:cover;background-position:75% center;mask-image:linear-gradient(270deg,#000,rgba(0,0,0,.7) 55%,transparent);pointer-events:none}.publish-shell{position:relative;z-index:1;width:min(calc(100% - 96px),1500px);margin:auto;padding:112px 0 55px}.publish-heading{height:124px;display:grid;grid-template-columns:200px 1fr;align-items:start}.publish-heading>button{width:max-content;margin-top:8px;color:#b89a6b;background:transparent;border:0;cursor:pointer}.publish-heading>button:hover{color:#e0bc82}.publish-heading>div{text-align:center;padding-right:200px}.publish-heading span{color:#937a57;font-size:10px;letter-spacing:3px}.publish-heading h1{margin:8px 0 4px;color:#e3c898;font-family:'STSong','SimSun',serif;font-size:40px;font-weight:500;letter-spacing:.14em}.publish-heading p{margin:0;color:rgba(227,220,210,.5);font-size:13px}.publish-form{display:grid;grid-template-columns:minmax(420px,1.05fr) minmax(430px,.95fr);gap:42px;padding:32px;background:linear-gradient(135deg,rgba(22,22,20,.96),rgba(11,12,12,.96));border:1px solid rgba(206,164,100,.3);border-radius:12px;box-shadow:0 25px 70px rgba(0,0,0,.32)}.upload-zone{position:relative;height:600px;display:grid;place-items:center;overflow:hidden;text-align:center;background:rgba(5,6,6,.7);border:1px dashed rgba(210,168,103,.5);border-radius:9px;cursor:pointer;transition:.25s}.upload-zone:hover,.upload-zone.dragging{border-color:#d8b579;background:rgba(211,169,104,.045)}.upload-zone>div strong{display:block;color:#d9b377;font-size:63px;font-weight:300}.upload-zone h2{margin:15px 0 9px;color:#dac5a3;font-family:'STSong','SimSun',serif;font-size:27px;font-weight:400}.upload-zone p{color:rgba(225,217,206,.5);font-size:12px}.upload-zone>div button{width:140px;height:42px;margin-top:20px;color:#dcb879;background:rgba(184,134,65,.16);border:1px solid rgba(210,166,100,.54);border-radius:6px}.upload-zone>img{width:100%;height:100%;object-fit:contain;background:#050606}.replace-tip{position:absolute;right:15px;bottom:15px;padding:7px 12px;color:#e7d4b6;background:rgba(0,0,0,.68);border-radius:5px;font-size:11px}.upload-note{margin-top:14px;padding:13px 16px;display:flex;gap:15px;background:rgba(255,255,255,.025);border-radius:7px}.upload-note span{color:#cda86f;font-size:12px;white-space:nowrap}.upload-note p{margin:0;color:rgba(225,218,208,.46);font-size:11px;line-height:1.6}.form-column{padding:5px 12px}.form-column>label{position:relative;margin-bottom:23px;display:grid;gap:9px}.form-column>label>span,.form-column legend{color:#d7cbb9;font-size:13px}.form-column i{color:#bd765d;font-style:normal}.form-column input,.form-column textarea{padding:13px;color:#eee6da;background:#090a0a;border:1px solid rgba(255,255,255,.14);border-radius:6px;outline:0;resize:vertical}.form-column input:focus,.form-column textarea:focus{border-color:#c99f60}.form-column label>small{position:absolute;right:10px;bottom:10px;color:rgba(222,214,203,.34);font-size:10px}.category-options{display:grid;grid-template-columns:repeat(3,1fr);gap:10px}.category-options button{height:70px;display:flex;align-items:center;justify-content:center;gap:9px;color:rgba(226,219,209,.6);background:#0a0b0b;border:1px solid rgba(255,255,255,.13);border-radius:7px;cursor:pointer;transition:.22s}.category-options button b{color:#c7a36b;font-size:22px;font-weight:400}.category-options button:hover,.category-options button.active{color:#e2bf86;border-color:#c89f61;background:rgba(188,139,70,.09);transform:translateY(-2px)}fieldset{margin:4px 0 25px;padding:0;border:0}.form-column legend{margin-bottom:10px}.form-column fieldset label{height:58px;margin-bottom:8px;padding:0 14px;display:flex;align-items:center;gap:12px;background:#0a0b0b;border:1px solid rgba(255,255,255,.11);border-radius:6px;cursor:pointer}.form-column fieldset input{accent-color:#caa363}.form-column fieldset span{display:grid}.form-column fieldset b{color:#d9cdbb;font-size:13px;font-weight:400}.form-column fieldset small{margin-top:3px;color:rgba(224,216,205,.43);font-size:10px}.form-column footer{display:flex;justify-content:flex-end;gap:12px}.form-column footer button{height:46px;padding:0 24px;color:#d5b785;background:transparent;border:1px solid rgba(204,162,98,.35);border-radius:7px;cursor:pointer}.form-column footer button:last-child{min-width:145px;color:#17120c;background:linear-gradient(110deg,#d0ad74,#ead1a8);font-weight:600}.form-column footer button:last-child span{margin-left:13px}.form-column footer button:hover{transform:translateY(-2px)}.form-column footer button:disabled{opacity:.55;cursor:wait}
@media(max-width:1050px){.publish-shell{width:calc(100% - 44px);padding-top:100px}.publish-heading>div{padding-right:0}.publish-form{grid-template-columns:1fr}.upload-zone{height:480px}.form-column{padding:0}}
@media(max-width:620px){.publish-page{margin-top:-68px}.publish-shell{width:calc(100% - 24px);padding-top:82px}.publish-heading{height:150px;grid-template-columns:1fr}.publish-heading>div{text-align:left}.publish-heading h1{font-size:32px}.publish-form{padding:16px;gap:25px}.upload-zone{height:330px}.category-options button{height:58px}.form-column footer button{padding:0 13px}}
@media(prefers-reduced-motion:reduce){.publish-page *{transition:none!important}}
</style>
