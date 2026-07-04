<script setup>
import { onBeforeUnmount, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import porcelainBackground from '../../assets/images/recognition-porcelain-bg.png'
import { useRecognitionSession } from '../../stores/recognitionSession'

const categories = [
  { id: 'auto', label: '自动判断' },
  { id: 'porcelain', label: '瓷器' },
  { id: 'embroidery', label: '刺绣' },
  { id: 'mask', label: '脸谱' },
]

const router = useRouter()
const { setRecognitionTask } = useRecognitionSession()

const fileInput = ref(null)
const selectedCategory = ref('auto')
const clickingCategory = ref('')
const previewUrl = ref('')
const selectedFileName = ref('')
const isDragging = ref(false)
const recognizing = ref(false)
let categoryTimer
let recognitionTimer

function selectCategory(id) {
  window.clearTimeout(categoryTimer)
  selectedCategory.value = id
  clickingCategory.value = id
  categoryTimer = window.setTimeout(() => {
    clickingCategory.value = ''
  }, 420)
}

function openFileDialog() {
  fileInput.value?.click()
}

function acceptFile(file) {
  if (!file) return
  if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
    ElMessage.warning('请选择 JPG、PNG 或 WebP 图片')
    return
  }
  if (file.size > 12 * 1024 * 1024) {
    ElMessage.warning('图片大小不能超过 12MB')
    return
  }
  const reader = new FileReader()
  reader.addEventListener('load', () => {
    previewUrl.value = String(reader.result || '')
    selectedFileName.value = file.name
  }, { once: true })
  reader.readAsDataURL(file)
}

function onFileChange(event) {
  acceptFile(event.target.files?.[0])
}

function onDrop(event) {
  isDragging.value = false
  acceptFile(event.dataTransfer.files?.[0])
}

function startRecognition() {
  if (!previewUrl.value) {
    ElMessage.warning('请选择文物照片')
    return
  }
  if (recognizing.value) return
  recognizing.value = true
  const category = selectedCategory.value
  setRecognitionTask({ imageData: previewUrl.value, fileName: selectedFileName.value, category })
  recognitionTimer = window.setTimeout(() => {
    recognizing.value = false
    router.push({ name: 'recognition-analysis' })
  }, 260)
}

onBeforeUnmount(() => {
  window.clearTimeout(categoryTimer)
  window.clearTimeout(recognitionTimer)
})
</script>

<template>
  <main class="recognition-page" :style="{ backgroundImage: `url(${porcelainBackground})` }">
    <div class="recognition-page__veil" aria-hidden="true"></div>

    <div class="recognition-layout">
      <section
        class="upload-stage"
        :class="{ 'is-dragging': isDragging, 'has-preview': previewUrl }"
        aria-labelledby="upload-title"
        @dragover.prevent="isDragging = true"
        @dragleave.prevent="isDragging = false"
        @drop.prevent="onDrop"
      >
        <span class="stage-corner stage-corner--tl" aria-hidden="true"></span>
        <span class="stage-corner stage-corner--tr" aria-hidden="true"></span>
        <span class="stage-corner stage-corner--bl" aria-hidden="true"></span>
        <span class="stage-corner stage-corner--br" aria-hidden="true"></span>

        <img v-if="previewUrl" class="upload-stage__preview" :src="previewUrl" alt="待识读文物预览" />
        <div class="upload-stage__inner">
          <svg class="upload-stage__icon" viewBox="0 0 92 94" aria-hidden="true">
            <path d="M46 7v35M32 29l14 14 14-14" />
            <path d="M20 48h17l6 9h9l6-9h14l9 11v24H11V59Z" />
          </svg>
          <h1 id="upload-title">{{ previewUrl ? '已选择文物图片' : '拖入一张文物图片' }}</h1>
          <p>{{ previewUrl ? '可以重新选择图片，或在右侧设置预期品类' : '支持瓷器、刺绣、脸谱图片，建议主体清晰完整' }}</p>
          <input ref="fileInput" hidden type="file" accept="image/jpeg,image/png,image/webp" @change="onFileChange" />
          <button class="choose-file" type="button" @click="openFileDialog">
            <span>{{ previewUrl ? '重新选择' : '选择图片' }}</span>
          </button>
        </div>
      </section>

      <aside class="parameters-card" aria-labelledby="parameters-title">
        <div class="parameters-card__body">
          <div class="parameters-card__heading">
            <svg viewBox="0 0 28 28" aria-hidden="true">
              <path d="M3 7h8M17 7h8M14 4v6M3 14h14M23 14h2M20 11v6M3 21h3M12 21h13M9 18v6" />
            </svg>
            <h2 id="parameters-title">识读参数</h2>
          </div>

          <p class="parameters-card__label">预期品类，可不选</p>
          <div class="category-options" role="radiogroup" aria-label="预期品类">
            <button
              v-for="category in categories"
              :key="category.id"
              type="button"
              role="radio"
              :aria-checked="selectedCategory === category.id"
              :class="{
                'is-selected': selectedCategory === category.id,
                'is-clicking': clickingCategory === category.id,
              }"
              @click="selectCategory(category.id)"
            >
              {{ category.label }}
            </button>
          </div>

          <button class="recognize-button" :class="{ 'is-unavailable': !previewUrl }" type="button" :disabled="recognizing" :aria-disabled="!previewUrl" @click="startRecognition">
            <span>{{ recognizing ? '正在识读…' : '开始识读' }}</span>
            <svg viewBox="0 0 30 18" aria-hidden="true"><path d="M2 9h25M20 2l7 7-7 7" /></svg>
          </button>

          <div class="result-flow" aria-label="识读结果流程">
            <div>
              <span class="flow-icon">
                <svg viewBox="0 0 28 28" aria-hidden="true"><path d="M14 2.5 24 7v14l-10 4.5L4 21V7Z" /><path d="M10 13c2-3 6-3 8 0-2 3-6 3-8 0Z" /><circle cx="14" cy="13" r="1.6" /></svg>
              </span>
              <strong>识别结果</strong>
            </div>
            <span class="flow-arrow">→</span>
            <div>
              <span class="flow-icon">
                <svg viewBox="0 0 28 28" aria-hidden="true"><rect x="4" y="3" width="20" height="22" rx="2" /><path d="M9 9h10M9 14h4M17 14h2M9 19h10" /></svg>
              </span>
              <strong>知识卡片</strong>
            </div>
            <span class="flow-arrow">→</span>
            <div>
              <span class="flow-icon">
                <svg viewBox="0 0 28 28" aria-hidden="true"><circle cx="7" cy="8" r="3" /><circle cx="21" cy="7" r="3" /><circle cx="14" cy="21" r="3" /><path d="m10 9 8-1M9 11l4 7M19 10l-4 8" /></svg>
              </span>
              <strong>关联图谱</strong>
            </div>
          </div>
        </div>

        <button class="history-button" type="button" @click="router.push({ name: 'profile', query: { section: 'history' } })">
          <span>查看识读历史</span><b>›</b>
        </button>
      </aside>
    </div>
  </main>
</template>

<style scoped>
.recognition-page {
  position: relative;
  min-height: 100vh;
  margin-top: -78px;
  overflow: hidden;
  color: #d9c6a8;
  background-color: #050505;
  background-repeat: no-repeat;
  background-position: center;
  background-size: cover;
}

.recognition-page__veil {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(circle at 67% 56%, rgba(117,84,43,.1), transparent 31%),
    linear-gradient(90deg, rgba(0,0,0,.34), transparent 55%, rgba(0,0,0,.05));
  pointer-events: none;
}

.recognition-layout {
  position: relative;
  z-index: 1;
  width: calc(100% - 112px);
  max-width: 1900px;
  margin: 0 auto;
  padding-top: 151px;
  display: grid;
  grid-template-columns: minmax(0, 2.05fr) minmax(430px, 1fr);
  gap: 36px;
}

.upload-stage {
  position: relative;
  height: clamp(703px, 72vh, 780px);
  overflow: hidden;
  background:
    radial-gradient(circle at 50% 44%, rgba(175,135,81,.06), transparent 29%),
    linear-gradient(135deg, rgba(28,27,24,.9), rgba(8,9,9,.86));
  border: 1px solid rgba(207,164,100,.78);
  border-radius: 14px;
  box-shadow: inset 0 0 60px rgba(203,157,92,.025), 0 18px 50px rgba(0,0,0,.22);
  transition: border-color .3s ease, box-shadow .3s ease, background-color .3s ease;
}

.upload-stage::after {
  content: '';
  position: absolute;
  inset: 9px;
  border: 1px dashed rgba(191,147,84,.09);
  border-radius: 8px;
  pointer-events: none;
}

.upload-stage.is-dragging {
  border-color: #e0bc83;
  box-shadow: inset 0 0 90px rgba(208,164,99,.11), 0 0 0 4px rgba(202,158,94,.08);
}

.stage-corner {
  position: absolute;
  z-index: 3;
  width: 13px;
  height: 13px;
  border-color: #d6ad70;
  border-style: solid;
  opacity: .82;
}

.stage-corner--tl { top: 12px; left: 12px; border-width: 2px 0 0 2px; }
.stage-corner--tr { top: 12px; right: 12px; border-width: 2px 2px 0 0; }
.stage-corner--bl { bottom: 12px; left: 12px; border-width: 0 0 2px 2px; }
.stage-corner--br { right: 12px; bottom: 12px; border-width: 0 2px 2px 0; }

.upload-stage__preview {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  opacity: .19;
  filter: grayscale(.35) brightness(.45);
}

.upload-stage__inner {
  position: relative;
  z-index: 2;
  height: 100%;
  display: flex;
  align-items: center;
  flex-direction: column;
  padding-top: clamp(194px, 22vh, 240px);
  text-align: center;
}

.upload-stage__icon {
  width: 90px;
  height: 90px;
  fill: none;
  stroke: #d2aa75;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 2.6;
  filter: drop-shadow(0 0 10px rgba(208,164,103,.08));
  transition: transform .35s ease, filter .35s ease;
}

.upload-stage:hover .upload-stage__icon { transform: translateY(-5px); filter: drop-shadow(0 7px 12px rgba(208,164,103,.14)); }

.upload-stage h1 {
  margin: 24px 0 12px;
  color: #d6b58b;
  font-family: 'STSong', 'SimSun', serif;
  font-size: 34px;
  font-weight: 400;
  letter-spacing: .06em;
}

.upload-stage p {
  margin: 0;
  color: rgba(220,214,205,.57);
  font-size: 18px;
  letter-spacing: .03em;
}

.choose-file {
  position: relative;
  width: 218px;
  height: 64px;
  margin-top: 31px;
  overflow: hidden;
  color: #f0dfc2;
  background: linear-gradient(110deg, rgba(109,82,47,.88), rgba(144,108,62,.72));
  border: 1px solid rgba(211,170,108,.55);
  border-radius: 10px;
  font-family: inherit;
  font-size: 18px;
  letter-spacing: .06em;
  cursor: pointer;
  box-shadow: inset 0 1px 0 rgba(255,255,255,.09), 0 8px 22px rgba(0,0,0,.22);
  transition: color .28s ease, background .28s ease, transform .28s ease, box-shadow .28s ease;
}

.choose-file::before {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(110deg, transparent 22%, rgba(255,255,255,.22), transparent 72%);
  transform: translateX(-130%);
  transition: transform .58s ease;
}

.choose-file span { position: relative; }
.choose-file:hover { color: #17120c; background: #d9bd91; transform: translateY(-3px); box-shadow: 0 12px 26px rgba(0,0,0,.34), 0 0 20px rgba(211,170,108,.1); }
.choose-file:hover::before { transform: translateX(130%); }
.choose-file:active { transform: translateY(0) scale(.97); }

.parameters-card {
  height: clamp(515px, 55vh, 610px);
  margin-top: clamp(78px, 9vh, 98px);
  overflow: hidden;
  background: rgba(17,18,18,.81);
  border: 1px solid rgba(217,217,217,.1);
  border-radius: 13px;
  box-shadow: 0 24px 70px rgba(0,0,0,.42), inset 0 1px 0 rgba(255,255,255,.025);
  backdrop-filter: blur(15px);
  display: flex;
  flex-direction: column;
}

.parameters-card__body { min-height: 0; padding: 38px 29px 28px; flex: 1; }

.parameters-card__heading { display: flex; align-items: center; gap: 13px; }
.parameters-card__heading svg { width: 27px; fill: none; stroke: #c69a5e; stroke-linecap: round; stroke-width: 1.6; }
.parameters-card h2 { margin: 0; color: #d5ad75; font-size: 23px; font-weight: 500; letter-spacing: .04em; }
.parameters-card__label { margin: 32px 0 20px; color: rgba(232,228,220,.7); font-size: 16px; }

.category-options {
  height: 72px;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  overflow: hidden;
  background: rgba(4,4,4,.52);
  border: 1px solid rgba(214,214,214,.24);
  border-radius: 10px;
}

.category-options button {
  position: relative;
  color: rgba(233,229,222,.68);
  background: transparent;
  border: 0;
  border-right: 1px solid rgba(255,255,255,.035);
  font-family: inherit;
  font-size: 16px;
  cursor: pointer;
  transition: color .27s ease, background .27s ease, text-shadow .27s ease, transform .22s ease;
}

.category-options button:last-child { border-right: 0; }
.category-options button::after { content: ''; position: absolute; inset: 0; border: 1px solid transparent; border-radius: 8px; pointer-events: none; transition: border-color .28s ease, box-shadow .28s ease; }
.category-options button:hover { color: #e2bd82; background: rgba(202,154,88,.07); text-shadow: 0 0 13px rgba(214,171,106,.22); transform: translateY(-2px); }
.category-options button.is-selected { color: #dcba85; background: linear-gradient(90deg, rgba(104,75,38,.22), rgba(23,20,16,.12)); font-weight: 600; }
.category-options button.is-selected::after { border-color: rgba(207,160,94,.72); box-shadow: inset 0 0 18px rgba(204,156,91,.055), 0 0 15px rgba(204,156,91,.045); }
.category-options button.is-clicking { animation: category-click .4s cubic-bezier(.2,.8,.2,1); }

@keyframes category-click {
  0% { transform: scale(1); }
  42% { color: #18130d; background: #d7b786; transform: scale(.94); }
  100% { transform: scale(1); }
}

.recognize-button {
  width: 100%;
  height: 70px;
  margin-top: 47px;
  padding: 0 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 135px;
  color: #17120c;
  background: linear-gradient(105deg, #c6a46f, #e6cfaa 55%, #d3ae75);
  border: 1px solid #dfbf8c;
  border-radius: 9px;
  font-family: inherit;
  font-size: 19px;
  font-weight: 600;
  letter-spacing: .04em;
  cursor: pointer;
  box-shadow: inset 0 1px 0 rgba(255,255,255,.36), 0 10px 24px rgba(0,0,0,.2);
  transition: color .3s ease, background .3s ease, box-shadow .3s ease, transform .3s ease;
}

.recognize-button svg { width: 29px; fill: none; stroke: currentColor; stroke-linecap: round; stroke-linejoin: round; stroke-width: 1.6; transition: transform .3s ease; }
.recognize-button:hover { color: #eed8b3; background: #16130f; box-shadow: inset 0 0 0 1px rgba(210,170,108,.65), 0 13px 30px rgba(0,0,0,.38); transform: translateY(-3px); }
.recognize-button:hover svg { transform: translateX(6px); }
.recognize-button:active { transform: scale(.98); }
.recognize-button:disabled { opacity: .72; cursor: wait; }
.recognize-button.is-unavailable { color: rgba(218,207,190,.37); background: linear-gradient(105deg,#38342e,#4a4339); border-color: rgba(222,191,143,.16); box-shadow: none; cursor: not-allowed; }
.recognize-button.is-unavailable:hover { color: rgba(218,207,190,.37); background: linear-gradient(105deg,#38342e,#4a4339); box-shadow: none; transform: none; }

.result-flow { margin-top: 49px; display: flex; align-items: center; justify-content: space-between; color: #c9a16a; }
.result-flow > div { display: flex; align-items: center; gap: 9px; white-space: nowrap; }
.result-flow strong { font-size: 14px; font-weight: 500; }
.flow-icon { width: 34px; height: 34px; display: grid; place-items: center; border: 1px solid rgba(202,157,94,.72); border-radius: 9px; }
.flow-icon svg { width: 24px; fill: none; stroke: currentColor; stroke-linecap: round; stroke-linejoin: round; stroke-width: 1.35; }
.flow-arrow { color: rgba(206,165,105,.62); font-size: 20px; }

.history-button {
  width: 100%;
  height: 62px;
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  color: #dcc49e;
  background: rgba(14,14,14,.76);
  border: 0;
  border-top: 1px solid rgba(255,255,255,.075);
  font-family: inherit;
  font-size: 16px;
  cursor: pointer;
  transition: color .25s ease, background .25s ease;
}

.history-button b { font-size: 23px; font-weight: 300; transition: transform .25s ease; }
.history-button:hover { color: #f0d5aa; background: rgba(205,159,95,.07); }
.history-button:hover b { transform: translateX(5px); }

@media (min-width: 1800px) {
  .upload-stage__icon { width: 104px; height: 104px; }
  .upload-stage h1 { margin-top: 28px; font-size: 40px; }
  .upload-stage p { font-size: 20px; }
  .choose-file { width: 240px; height: 70px; margin-top: 36px; font-size: 20px; }
  .parameters-card__body { padding: 46px 36px 30px; }
  .parameters-card__heading svg { width: 31px; }
  .parameters-card h2 { font-size: 28px; }
  .parameters-card__label { margin-top: 36px; font-size: 18px; }
  .category-options { height: 78px; }
  .category-options button { font-size: 18px; }
  .recognize-button { height: 78px; margin-top: 52px; font-size: 22px; }
  .result-flow { margin-top: 54px; }
  .result-flow strong { font-size: 16px; }
  .flow-icon { width: 38px; height: 38px; }
  .history-button { height: 68px; font-size: 18px; }
}

@media (max-width: 1400px) and (min-width: 1181px) {
  .recognize-button { gap: 82px; }
  .result-flow { gap: 5px; }
  .result-flow > div { gap: 5px; }
  .result-flow strong { font-size: 12px; }
  .flow-icon { width: 30px; height: 30px; }
  .flow-icon svg { width: 21px; }
  .flow-arrow { font-size: 14px; }
}

@media (max-height: 820px) and (min-width: 1181px) {
  .recognition-layout { padding-top: 108px; }
  .upload-stage { height: 570px; }
  .upload-stage__inner { padding-top: 118px; }
  .parameters-card { margin-top: 40px; }
}

@media (max-width: 1180px) {
  .recognition-page { overflow: auto; }
  .recognition-layout { width: calc(100% - 48px); padding-block: 120px 55px; grid-template-columns: 1fr; }
  .upload-stage { height: 590px; }
  .parameters-card { width: min(100%, 560px); margin: 0 auto; }
}

@media (max-width: 760px) {
  .recognition-page { margin-top: -68px; background-position: 72% center; }
  .recognition-page__veil { background: rgba(0,0,0,.5); }
  .recognition-layout { width: calc(100% - 30px); padding-top: 92px; gap: 18px; }
  .upload-stage { height: 475px; }
  .upload-stage__inner { padding: 113px 22px 0; }
  .upload-stage h1 { font-size: 28px; }
  .upload-stage p { font-size: 14px; line-height: 1.7; }
  .parameters-card { height: auto; min-height: 515px; }
  .parameters-card__body { padding-inline: 18px; }
  .category-options { height: auto; grid-template-columns: repeat(2, 1fr); }
  .category-options button { height: 55px; }
  .recognize-button { gap: 70px; }
  .result-flow { gap: 8px; }
  .result-flow > div { flex-direction: column; gap: 5px; }
  .flow-arrow { font-size: 15px; }
}

@media (prefers-reduced-motion: reduce) {
  .recognition-page *, .recognition-page *::before, .recognition-page *::after { animation: none !important; transition: none !important; }
}
</style>
