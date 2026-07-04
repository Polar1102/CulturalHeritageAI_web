<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import porcelainVase from '../../assets/images/porcelain-vase.png'
import porcelainBackdrop from '../../assets/images/recognition-porcelain-bg.png'
import { useRecognitionSession } from '../../stores/recognitionSession'

const router = useRouter()
const { currentTask, updateRecognitionTask } = useRecognitionSession()
const progress = ref(4)
let progressTimer
let finishTimer

const analysisConfig = {
  auto: [
    { title: '图像接收', description: '读取上传照片并建立识读任务' },
    { title: '品类判断', description: '判断瓷器、刺绣或脸谱品类' },
    { title: '细粒度识别', description: '调用对应品类的层级识读路径' },
    { title: '置信度计算', description: '计算候选结果与匹配概率' },
    { title: '知识关联', description: '连接知识卡片与知识图谱' },
  ],
  porcelain: [
    { title: '朝代', description: '分析器物的时代风格特征' },
    { title: '窑口', description: '比对胎釉、发色与烧造特征' },
    { title: '釉色', description: '识别釉面与彩绘呈色' },
    { title: '器型', description: '分析器身比例与结构轮廓' },
    { title: '纹样', description: '提取主题纹饰与组织方式' },
  ],
  embroidery: [
    { title: '绣种', description: '判断地域绣种与整体风格' },
    { title: '针法', description: '识别针脚结构与施绣方法' },
    { title: '题材', description: '分析人物、花鸟或吉祥纹样' },
    { title: '构图', description: '判断画面组织与空间关系' },
  ],
  mask: [
    { title: '谱式', description: '识别整脸、三块瓦脸等谱式' },
    { title: '主色', description: '提取脸谱主色与性格象征' },
    { title: '人物角色', description: '匹配典型人物与舞台形象' },
  ],
}

const category = computed(() => currentTask.value?.category || 'auto')
const steps = computed(() => analysisConfig[category.value] || analysisConfig.auto)
const taskImage = computed(() => currentTask.value?.imageData || porcelainVase)
const currentStep = computed(() =>
  Math.min(steps.value.length - 1, Math.floor(progress.value / (100 / steps.value.length))),
)
const title = computed(
  () =>
    ({
      auto: '综合识读分析中',
      porcelain: '瓷器识读分析中',
      embroidery: '刺绣识读分析中',
      mask: '脸谱识读分析中',
    })[category.value],
)

onMounted(() => {
  if (!currentTask.value?.imageData) {
    router.replace('/ai-generate')
    return
  }
  progressTimer = window.setInterval(() => {
    progress.value = Math.min(96, progress.value + 2)
  }, 85)
  finishTimer = window.setTimeout(() => {
    window.clearInterval(progressTimer)
    progress.value = 100
    const resultCategory = category.value === 'auto' ? 'porcelain' : category.value
    updateRecognitionTask({ resultCategory, analyzedAt: new Date().toISOString() })
    window.setTimeout(
      () => router.replace({ name: 'recognition-result', query: { category: resultCategory } }),
      420,
    )
  }, 4100)
})

onBeforeUnmount(() => {
  window.clearInterval(progressTimer)
  window.clearTimeout(finishTimer)
})
</script>

<template>
  <main class="analysis-page" :style="{ '--backdrop': `url(${porcelainBackdrop})` }">
    <div class="analysis-shell">
      <button class="back-upload" type="button" @click="router.push('/ai-generate')">
        ‹ 返回上传页
      </button>
      <section class="analysis-layout">
        <div class="scan-stage">
          <div class="scan-label"><span>图像分析中</span><small>AI VISUAL ANALYSIS</small></div>
          <div class="scan-frame">
            <i class="corner corner-tl"></i><i class="corner corner-tr"></i
            ><i class="corner corner-bl"></i><i class="corner corner-br"></i>
            <img :src="taskImage" alt="正在分析的文物照片" />
            <div class="scan-line"></div>
            <div class="scan-orbit"></div>
          </div>
          <dl>
            <div>
              <dt>识读任务</dt>
              <dd>{{ currentTask?.id }}</dd>
            </div>
            <div>
              <dt>预期品类</dt>
              <dd>
                {{
                  { auto: '自动判断', porcelain: '瓷器', embroidery: '刺绣', mask: '脸谱' }[
                    category
                  ]
                }}
              </dd>
            </div>
          </dl>
        </div>

        <aside class="progress-card" :class="`progress-card--${steps.length}`">
          <header>
            <h1>{{ title }} <span></span></h1>
            <p>识读进度会在模型与后端接口接入后替换为实时状态</p>
          </header>
          <div class="progress-bar">
            <i><b :style="{ width: `${progress}%` }"></b></i><strong>{{ progress }}%</strong>
          </div>
          <ol :style="{ '--step-count': steps.length }">
            <li
              v-for="(step, index) in steps"
              :key="step.title"
              :class="{
                complete: index < currentStep || progress === 100,
                active: index === currentStep && progress < 100,
              }"
            >
              <span>{{ index < currentStep || progress === 100 ? '✓' : index + 1 }}</span>
              <div>
                <h2>{{ step.title }}</h2>
                <p>{{ step.description }}</p>
              </div>
            </li>
          </ol>
          <footer>
            <span class="spinner"></span>
            <div>
              <strong>{{
                progress === 100
                  ? '分析完成，正在生成结果'
                  : `正在进行：${steps[currentStep]?.title}`
              }}</strong
              ><small>当前为前端流程预览，后续将接入真实模型进度</small>
            </div>
          </footer>
        </aside>
      </section>
    </div>
  </main>
</template>

<style scoped>
.analysis-page {
  position: relative;
  min-height: calc(100vh - 1px);
  margin-top: -78px;
  overflow: hidden;
  color: #ddd4c7;
  background: #060707;
}
.analysis-page::before {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(90deg, rgba(0, 0, 0, 0.96) 0, rgba(0, 0, 0, 0.65) 63%, rgba(0, 0, 0, 0.25)),
    var(--backdrop);
  background-repeat: no-repeat;
  background-size: cover;
  background-position: center;
  filter: brightness(0.55);
  content: '';
}
.analysis-shell {
  position: relative;
  z-index: 1;
  width: min(calc(100% - 96px), 1540px);
  margin: auto;
  padding: 106px 0 42px;
}
.back-upload {
  height: 34px;
  color: #d4c5b0;
  background: transparent;
  border: 0;
  cursor: pointer;
}
.back-upload:hover {
  color: #e0b979;
}
.analysis-layout {
  height: 760px;
  display: grid;
  grid-template-columns: minmax(520px, 1.15fr) minmax(460px, 0.85fr);
  gap: 42px;
  align-items: center;
}
.scan-stage {
  position: relative;
  height: 700px;
  background-image:
    linear-gradient(rgba(188, 145, 79, 0.04) 1px, transparent 1px),
    linear-gradient(90deg, rgba(188, 145, 79, 0.04) 1px, transparent 1px);
  background-size: 32px 32px;
}
.scan-label {
  position: absolute;
  top: 105px;
  left: 10px;
  z-index: 2;
  display: grid;
  gap: 5px;
}
.scan-label span {
  color: #d9b171;
  font-size: 16px;
}
.scan-label small {
  color: rgba(221, 211, 197, 0.38);
  font-size: 9px;
  letter-spacing: 1.5px;
}
.scan-frame {
  position: absolute;
  inset: 58px 35px 54px 170px;
  display: grid;
  place-items: center;
}
.scan-frame::before {
  position: absolute;
  inset: 0;
  border: 1px solid rgba(206, 163, 99, 0.16);
  content: '';
}
.scan-frame img {
  width: 100%;
  height: 100%;
  object-fit: contain;
  filter: brightness(0.88) saturate(0.9) drop-shadow(0 18px 30px rgba(0, 0, 0, 0.55));
}
.corner {
  position: absolute;
  z-index: 2;
  width: 88px;
  height: 88px;
  border-color: #deb875;
  border-style: solid;
}
.corner-tl {
  top: 0;
  left: 0;
  border-width: 2px 0 0 2px;
}
.corner-tr {
  top: 0;
  right: 0;
  border-width: 2px 2px 0 0;
}
.corner-bl {
  bottom: 0;
  left: 0;
  border-width: 0 0 2px 2px;
}
.corner-br {
  right: 0;
  bottom: 0;
  border-width: 0 2px 2px 0;
}
.scan-line {
  position: absolute;
  right: 6%;
  left: 6%;
  top: 8%;
  height: 2px;
  background: linear-gradient(90deg, transparent, #e5bd7d, transparent);
  box-shadow: 0 0 18px rgba(229, 189, 125, 0.7);
  animation: scan 2.1s ease-in-out infinite;
}
.scan-orbit {
  position: absolute;
  left: 8%;
  right: 8%;
  top: 50%;
  height: 95px;
  border: 1px solid rgba(211, 167, 100, 0.45);
  border-radius: 50%;
  transform: perspective(300px) rotateX(68deg);
  animation: orbit 5s linear infinite;
}
@keyframes scan {
  50% {
    top: 88%;
  }
}
@keyframes orbit {
  to {
    transform: perspective(300px) rotateX(68deg) rotateZ(360deg);
  }
}
.scan-stage dl {
  position: absolute;
  left: 10px;
  bottom: 105px;
  margin: 0;
  display: grid;
  gap: 18px;
}
.scan-stage dl div {
  display: grid;
  gap: 4px;
}
.scan-stage dt {
  color: rgba(224, 215, 203, 0.42);
  font-size: 10px;
}
.scan-stage dd {
  margin: 0;
  color: #caa466;
  font-size: 11px;
}
.progress-card {
  min-height: 590px;
  padding: 34px 38px;
  display: flex;
  flex-direction: column;
  background: linear-gradient(145deg, rgba(28, 29, 27, 0.96), rgba(13, 14, 14, 0.97));
  border: 1px solid rgba(210, 169, 104, 0.42);
  border-radius: 13px;
  box-shadow: 0 25px 70px rgba(0, 0, 0, 0.4);
}
.progress-card--3 {
  min-height: 455px;
}
.progress-card--4 {
  min-height: 520px;
}
.progress-card--5 {
  min-height: 590px;
}
.progress-card header h1 {
  margin: 0;
  color: #dfb878;
  font-size: 25px;
  font-weight: 500;
}
.progress-card header h1 span {
  width: 15px;
  height: 15px;
  margin-left: 6px;
  display: inline-block;
  border: 2px solid rgba(215, 175, 111, 0.35);
  border-top-color: #d7af70;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}
.progress-card header p {
  margin: 9px 0 20px;
  color: rgba(225, 217, 206, 0.5);
  font-size: 11px;
}
.progress-bar {
  display: grid;
  grid-template-columns: 1fr 55px;
  align-items: center;
  gap: 15px;
}
.progress-bar > i {
  height: 8px;
  overflow: hidden;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 5px;
}
.progress-bar b {
  height: 100%;
  display: block;
  background: linear-gradient(90deg, #c59b62, #e4c796);
  border-radius: 5px;
  transition: width 0.16s linear;
}
.progress-bar strong {
  color: #e4c18a;
  font-family: Georgia, serif;
  font-size: 19px;
  font-weight: 400;
}
.progress-card ol {
  margin: 24px 0;
  padding: 0;
  display: grid;
  grid-template-rows: repeat(var(--step-count), minmax(68px, 1fr));
  list-style: none;
}
.progress-card li {
  position: relative;
  display: grid;
  grid-template-columns: 48px 1fr;
  align-items: center;
  opacity: 0.42;
}
.progress-card li::after {
  position: absolute;
  top: 50%;
  bottom: -50%;
  left: 19px;
  border-left: 1px dashed rgba(211, 169, 105, 0.36);
  content: '';
}
.progress-card li:last-child::after {
  display: none;
}
.progress-card li > span {
  width: 36px;
  height: 36px;
  z-index: 1;
  display: grid;
  place-items: center;
  color: #88837b;
  background: #191a19;
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 50%;
  font-size: 12px;
}
.progress-card li h2 {
  margin: 0;
  color: #d8cec0;
  font-size: 15px;
  font-weight: 500;
}
.progress-card li p {
  margin: 5px 0 0;
  color: rgba(225, 217, 207, 0.47);
  font-size: 10px;
}
.progress-card li.complete,
.progress-card li.active {
  opacity: 1;
}
.progress-card li.complete > span {
  color: #1c150e;
  background: #d9b679;
  border-color: #d9b679;
}
.progress-card li.active > span {
  color: #e1b87a;
  border-color: #d6aa68;
  box-shadow: 0 0 0 5px rgba(209, 166, 99, 0.08);
}
.progress-card li.active h2 {
  color: #e1b87b;
}
.progress-card footer {
  min-height: 68px;
  padding-top: 18px;
  display: flex;
  align-items: center;
  gap: 14px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}
.spinner {
  width: 28px;
  height: 28px;
  border: 4px solid rgba(210, 169, 105, 0.18);
  border-top-color: #d8ad6c;
  border-radius: 50%;
  animation: spin 0.9s linear infinite;
}
.progress-card footer div {
  display: grid;
  gap: 5px;
}
.progress-card footer strong {
  color: #d9c8ae;
  font-size: 12px;
}
.progress-card footer small {
  color: rgba(224, 216, 204, 0.4);
  font-size: 9px;
}
@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
@media (max-width: 1050px) {
  .analysis-page {
    overflow: auto;
  }
  .analysis-shell {
    width: calc(100% - 40px);
    padding-top: 95px;
  }
  .analysis-layout {
    height: auto;
    grid-template-columns: 1fr;
    padding-bottom: 50px;
  }
  .scan-stage {
    height: 650px;
  }
  .progress-card {
    min-height: 560px;
  }
}
@media (max-width: 620px) {
  .analysis-page {
    margin-top: -68px;
  }
  .analysis-shell {
    width: calc(100% - 24px);
    padding-top: 82px;
  }
  .analysis-layout {
    gap: 18px;
  }
  .scan-stage {
    height: 500px;
  }
  .scan-frame {
    inset: 45px 12px 50px 80px;
  }
  .scan-label {
    top: 70px;
  }
  .scan-stage dl {
    bottom: 70px;
  }
  .progress-card {
    min-height: 520px;
    padding: 25px 20px;
  }
  .progress-card li {
    grid-template-columns: 42px 1fr;
  }
  .progress-card ol {
    grid-template-rows: repeat(var(--step-count), minmax(62px, 1fr));
  }
}
@media (prefers-reduced-motion: reduce) {
  .analysis-page * {
    animation: none !important;
    transition: none !important;
  }
}
</style>
